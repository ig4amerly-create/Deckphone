package com.example.data.network

enum class TerminalPlatform(
    val id: String,
    val label: String,
    val requirementNote: String,
    val filename: String,
    val setupCmd: String?,
    val runCmd: String
) {
    POWERSHELL(
        id = "powershell",
        label = "PowerShell",
        requirementNote = "Windows 10/11 · Sin instalar nada",
        filename = "deckpc_windows.ps1",
        setupCmd = null,
        runCmd = "powershell -ExecutionPolicy Bypass -File deckpc_windows.ps1"
    ),
    NODE(
        id = "node",
        label = "Node.js",
        requirementNote = "Windows / macOS / Linux · Sin npm",
        filename = "deckpc_server.js",
        setupCmd = null,
        runCmd = "node deckpc_server.js"
    ),
    UNIX_SH(
        id = "unix",
        label = "Bash (Mac/Linux)",
        requirementNote = "Terminal nativa · nc / osascript / xdotool",
        filename = "deckpc_unix.sh",
        setupCmd = "chmod +x deckpc_unix.sh",
        runCmd = "./deckpc_unix.sh"
    )
}

object CompanionScript {
    fun sourceFor(platform: TerminalPlatform): String = when (platform) {
        TerminalPlatform.POWERSHELL -> powerShellSource
        TerminalPlatform.NODE -> nodeSource
        TerminalPlatform.UNIX_SH -> unixShellSource
    }

    val powerShellSource: String = """
# DeckPC Server para Windows PowerShell (sin Python ni instalaciones)
# Ejecutar: powershell -ExecutionPolicy Bypass -File deckpc_windows.ps1
${'$'}Port = 8765
${'$'}Token = ""  # Opcional: define un PIN igual al de la app

Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
public class DeckKey {
    [DllImport("user32.dll")]
    public static extern void keybd_event(byte bVk, byte bScan, uint dwFlags, UIntPtr dwExtraInfo);
    public const uint KEYUP = 0x0002;
    public static void Tap(byte vk) {
        keybd_event(vk, 0, 0, UIntPtr.Zero);
        keybd_event(vk, 0, KEYUP, UIntPtr.Zero);
    }
    public static void Combo(byte[] mods, byte key) {
        foreach (byte m in mods) keybd_event(m, 0, 0, UIntPtr.Zero);
        keybd_event(key, 0, 0, UIntPtr.Zero);
        keybd_event(key, 0, KEYUP, UIntPtr.Zero);
        for (int i = mods.Length - 1; i >= 0; i--) keybd_event(mods[i], 0, KEYUP, UIntPtr.Zero);
    }
}
'@

${'$'}State = @{ isPlaying = ${'$'}false; volume = 50; isMuted = ${'$'}false; title = ""; artist = "" }
${'$'}VkMap = @{
    "ctrl" = 0x11; "alt" = 0x12; "shift" = 0x10; "win" = 0x5B
    "space" = 0x20; "enter" = 0x0D; "tab" = 0x09; "esc" = 0x1B
    "backspace" = 0x08; "delete" = 0x2E; "printscreen" = 0x2C
    "left" = 0x25; "up" = 0x26; "right" = 0x27; "down" = 0x28
    "home" = 0x24; "end" = 0x23
    "f1" = 0x70; "f2" = 0x71; "f3" = 0x72; "f4" = 0x73
    "f5" = 0x74; "f6" = 0x75; "f7" = 0x76; "f8" = 0x77
    "f9" = 0x78; "f10" = 0x79; "f11" = 0x7A; "f12" = 0x7B
}

function Get-Vk([string]${'$'}name) {
    ${'$'}k = ${'$'}name.ToLower()
    if (${'$'}VkMap.ContainsKey(${'$'}k)) { return [byte]${'$'}VkMap[${'$'}k] }
    if (${'$'}k.Length -eq 1) {
        ${'$'}c = [int][char]${'$'}k.ToUpper()
        if ((${'$'}c -ge 0x30 -and ${'$'}c -le 0x39) -or (${'$'}c -ge 0x41 -and ${'$'}c -le 0x5A)) { return [byte]${'$'}c }
    }
    return 0
}

function Invoke-DeckMedia([string]${'$'}action) {
    switch (${'$'}action) {
        "play_pause" { [DeckKey]::Tap(0xB3); ${'$'}State.isPlaying = -not ${'$'}State.isPlaying }
        "next"       { [DeckKey]::Tap(0xB0) }
        "prev"       { [DeckKey]::Tap(0xB1) }
        "stop"       { [DeckKey]::Tap(0xB2); ${'$'}State.isPlaying = ${'$'}false }
        "mute"       { [DeckKey]::Tap(0xAD); ${'$'}State.isMuted = -not ${'$'}State.isMuted }
        "vol_up"     { [DeckKey]::Tap(0xAF); ${'$'}State.volume = [Math]::Min(100, ${'$'}State.volume + 2) }
        "vol_down"   { [DeckKey]::Tap(0xAE); ${'$'}State.volume = [Math]::Max(0, ${'$'}State.volume - 2) }
    }
}

${'$'}LocalIp = (Get-NetIPAddress -AddressFamily IPv4 -InterfaceAlias "*Wi-Fi*","*Ethernet*" -ErrorAction SilentlyContinue |
    Where-Object { ${'$'}_.IPAddress -notlike "169.254.*" } | Select-Object -First 1 -ExpandProperty IPAddress)
if (-not ${'$'}LocalIp) { ${'$'}LocalIp = "127.0.0.1" }

${'$'}Listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Any, ${'$'}Port)
${'$'}Listener.Start()
Write-Host "DeckPC listo en http://${'$'}{LocalIp}:${'$'}{Port} (Ctrl+C para salir)" -ForegroundColor Cyan

while (${'$'}true) {
    ${'$'}Client = ${'$'}Listener.AcceptTcpClient()
    try {
        ${'$'}Stream = ${'$'}Client.GetStream()
        ${'$'}Reader = [System.IO.StreamReader]::new(${'$'}Stream, [System.Text.Encoding]::UTF8, ${'$'}false, 4096, ${'$'}true)
        ${'$'}ReqLine = ${'$'}Reader.ReadLine()
        if (-not ${'$'}ReqLine) { continue }
        ${'$'}Parts = ${'$'}ReqLine.Split(" ")
        ${'$'}Method = ${'$'}Parts[0]; ${'$'}Path = ${'$'}Parts[1]
        ${'$'}ContentLen = 0; ${'$'}ReqToken = ""
        while ((${'$'}Line = ${'$'}Reader.ReadLine()) -ne "" -and ${'$'}null -ne ${'$'}Line) {
            if (${'$'}Line -match "^(?i)Content-Length:\s*(\d+)") { ${'$'}ContentLen = [int]${'$'}Matches[1] }
            if (${'$'}Line -match "^(?i)X-Deck-Token:\s*(.+)") { ${'$'}ReqToken = ${'$'}Matches[1].Trim() }
        }
        ${'$'}Body = ""
        if (${'$'}ContentLen -gt 0) {
            ${'$'}Buf = New-Object char[] ${'$'}ContentLen
            [void]${'$'}Reader.ReadBlock(${'$'}Buf, 0, ${'$'}ContentLen)
            ${'$'}Body = -join ${'$'}Buf
        }

        if (${'$'}Token -and ${'$'}ReqToken -ne ${'$'}Token) {
            ${'$'}RespJson = '{"error":"unauthorized"}'; ${'$'}Code = "401 Unauthorized"
        } elseif (${'$'}Method -eq "GET" -and ${'$'}Path -eq "/api/status") {
            ${'$'}RespJson = @{ os = "Windows"; version = "1.0"; media = ${'$'}State } | ConvertTo-Json -Compress
            ${'$'}Code = "200 OK"
        } elseif (${'$'}Method -eq "POST" -and ${'$'}Path -eq "/api/media") {
            ${'$'}Data = ${'$'}Body | ConvertFrom-Json
            Invoke-DeckMedia ([string]${'$'}Data.action)
            ${'$'}RespJson = @{ ok = ${'$'}true; media = ${'$'}State } | ConvertTo-Json -Compress
            ${'$'}Code = "200 OK"
        } elseif (${'$'}Method -eq "POST" -and ${'$'}Path -eq "/api/volume") {
            ${'$'}Data = ${'$'}Body | ConvertFrom-Json
            ${'$'}Target = [Math]::Max(0, [Math]::Min(100, [int]${'$'}Data.level))
            ${'$'}Diff = ${'$'}Target - ${'$'}State.volume
            ${'$'}Steps = [int][Math]::Abs(${'$'}Diff / 2)
            ${'$'}Vk = if (${'$'}Diff -gt 0) { 0xAF } else { 0xAE }
            for (${'$'}i = 0; ${'$'}i -lt ${'$'}Steps; ${'$'}i++) { [DeckKey]::Tap(${'$'}Vk) }
            ${'$'}State.volume = ${'$'}Target; ${'$'}State.isMuted = (${'$'}Target -eq 0)
            ${'$'}RespJson = @{ ok = ${'$'}true; media = ${'$'}State } | ConvertTo-Json -Compress
            ${'$'}Code = "200 OK"
        } elseif (${'$'}Method -eq "POST" -and ${'$'}Path -eq "/api/shortcut") {
            ${'$'}Data = ${'$'}Body | ConvertFrom-Json
            ${'$'}Mods = @()
            foreach (${'$'}m in ${'$'}Data.modifiers) { ${'$'}mv = Get-Vk ([string]${'$'}m); if (${'$'}mv -ne 0) { ${'$'}Mods += ${'$'}mv } }
            ${'$'}Key = Get-Vk ([string]${'$'}Data.key)
            if (${'$'}Key -ne 0) { [DeckKey]::Combo([byte[]]${'$'}Mods, ${'$'}Key) }
            ${'$'}RespJson = '{"ok":true}'; ${'$'}Code = "200 OK"
        } else {
            ${'$'}RespJson = '{"error":"not_found"}'; ${'$'}Code = "404 Not Found"
        }

        ${'$'}Bytes = [System.Text.Encoding]::UTF8.GetBytes(${'$'}RespJson)
        ${'$'}Header = "HTTP/1.1 ${'$'}Code`r`nContent-Type: application/json`r`nContent-Length: ${'$'}(${'$'}Bytes.Length)`r`nConnection: close`r`n`r`n"
        ${'$'}HeaderBytes = [System.Text.Encoding]::UTF8.GetBytes(${'$'}Header)
        ${'$'}Stream.Write(${'$'}HeaderBytes, 0, ${'$'}HeaderBytes.Length)
        ${'$'}Stream.Write(${'$'}Bytes, 0, ${'$'}Bytes.Length)
    } catch { } finally { ${'$'}Client.Close() }
}
""".trimIndent()

    val nodeSource: String = """
#!/usr/bin/env node
// DeckPC Server en Node.js (Windows / macOS / Linux · sin npm ni Python)
// Ejecutar: node deckpc_server.js
const http = require("http");
const os = require("os");
const { execFile } = require("child_process");

const PORT = 8765;
const TOKEN = ""; // Opcional: define un PIN igual al de la app
const state = { isPlaying: false, volume: 50, isMuted: false, title: "", artist: "" };

const WIN_VK = {
  ctrl: 0x11, alt: 0x12, shift: 0x10, win: 0x5b,
  space: 0x20, enter: 0x0d, tab: 0x09, esc: 0x1b,
  backspace: 0x08, delete: 0x2e, printscreen: 0x2c,
  left: 0x25, up: 0x26, right: 0x27, down: 0x28, home: 0x24, end: 0x23,
  f1: 0x70, f2: 0x71, f3: 0x72, f4: 0x73, f5: 0x74, f6: 0x75,
  f7: 0x76, f8: 0x77, f9: 0x78, f10: 0x79, f11: 0x7a, f12: 0x7b,
};

const MAC_KEYCODE = {
  space: 49, enter: 36, tab: 48, esc: 53, backspace: 51, delete: 117,
  left: 123, right: 124, down: 125, up: 126, home: 115, end: 119,
  f1: 122, f2: 120, f3: 99, f4: 118, f5: 96, f6: 97,
  f7: 98, f8: 100, f9: 101, f10: 109, f11: 103, f12: 111,
};

const LINUX_KEY = {
  ctrl: "ctrl", alt: "alt", shift: "shift", win: "super",
  space: "space", enter: "Return", tab: "Tab", esc: "Escape",
  backspace: "BackSpace", delete: "Delete", printscreen: "Print",
  left: "Left", right: "Right", up: "Up", down: "Down", home: "Home", end: "End",
};

function winVk(name) {
  const k = String(name || "").toLowerCase();
  if (WIN_VK[k]) return WIN_VK[k];
  if (/^[a-z0-9]${'$'}/.test(k)) return k.toUpperCase().charCodeAt(0);
  return 0;
}

function runWinTap(vk) {
  if (!vk) return;
  const ps = `Add-Type -MemberDefinition '[DllImport("user32.dll")]public static extern void keybd_event(byte b,byte s,uint f,UIntPtr e);' -Name K -Namespace D; [D.K]::keybd_event(${'$'}{vk},0,0,[UIntPtr]::Zero); [D.K]::keybd_event(${'$'}{vk},0,2,[UIntPtr]::Zero)`;
  execFile("powershell", ["-NoProfile", "-Command", ps]);
}

function runWinCombo(mods, key) {
  const k = winVk(key);
  if (!k) return;
  const mv = mods.map(winVk).filter(Boolean);
  const down = mv.map((m) => `[D.K]::keybd_event(${'$'}{m},0,0,[UIntPtr]::Zero)`).join(";");
  const up = mv.slice().reverse().map((m) => `[D.K]::keybd_event(${'$'}{m},0,2,[UIntPtr]::Zero)`).join(";");
  const ps = `Add-Type -MemberDefinition '[DllImport("user32.dll")]public static extern void keybd_event(byte b,byte s,uint f,UIntPtr e);' -Name K -Namespace D; ${'$'}{down};[D.K]::keybd_event(${'$'}{k},0,0,[UIntPtr]::Zero);[D.K]::keybd_event(${'$'}{k},0,2,[UIntPtr]::Zero);${'$'}{up}`;
  execFile("powershell", ["-NoProfile", "-Command", ps]);
}

function handleMedia(action) {
  const p = process.platform;
  if (action === "play_pause") state.isPlaying = !state.isPlaying;
  if (action === "stop") state.isPlaying = false;
  if (action === "mute") state.isMuted = !state.isMuted;
  if (action === "vol_up") state.volume = Math.min(100, state.volume + 5);
  if (action === "vol_down") state.volume = Math.max(0, state.volume - 5);

  if (p === "win32") {
    const map = { play_pause: 0xb3, next: 0xb0, prev: 0xb1, stop: 0xb2, mute: 0xad, vol_up: 0xaf, vol_down: 0xae };
    runWinTap(map[action]);
  } else if (p === "darwin") {
    const cmds = {
      play_pause: 'tell application "System Events" to key code 16',
      next: 'tell application "System Events" to key code 17',
      prev: 'tell application "System Events" to key code 18',
      mute: `set volume output muted ${'$'}{state.isMuted}`,
      vol_up: `set volume output volume ${'$'}{state.volume}`,
      vol_down: `set volume output volume ${'$'}{state.volume}`,
    };
    if (cmds[action]) execFile("osascript", ["-e", cmds[action]]);
  } else {
    const xMap = { play_pause: "XF86AudioPlay", next: "XF86AudioNext", prev: "XF86AudioPrev", stop: "XF86AudioStop", mute: "XF86AudioMute", vol_up: "XF86AudioRaiseVolume", vol_down: "XF86AudioLowerVolume" };
    if (xMap[action]) execFile("xdotool", ["key", xMap[action]]);
  }
}

function handleShortcut(mods = [], key = "") {
  const k = String(key || "").toLowerCase();
  if (!k) return;
  const p = process.platform;
  if (p === "win32") {
    runWinCombo(mods, k);
  } else if (p === "darwin") {
    const mMap = { ctrl: "control down", alt: "option down", shift: "shift down", win: "command down" };
    const usingList = mods.map((m) => mMap[m]).filter(Boolean);
    const using = usingList.length ? ` using {${'$'}{usingList.join(", ")}}` : "";
    const script = MAC_KEYCODE[k]
      ? `tell application "System Events" to key code ${'$'}{MAC_KEYCODE[k]}${'$'}{using}`
      : /^[a-z0-9]${'$'}/.test(k)
        ? `tell application "System Events" to keystroke "${'$'}{k}"${'$'}{using}`
        : "";
    if (script) execFile("osascript", ["-e", script]);
  } else {
    const seq = mods.map((m) => LINUX_KEY[m]).filter(Boolean);
    const lk = LINUX_KEY[k] || (/^([a-z0-9]|f([1-9]|1[0-2]))${'$'}/.test(k) ? k : "");
    if (lk) execFile("xdotool", ["key", [...seq, lk].join("+")]);
  }
}

function localIp() {
  for (const list of Object.values(os.networkInterfaces())) {
    for (const net of list || []) {
      if (net.family === "IPv4" && !net.internal) return net.address;
    }
  }
  return "127.0.0.1";
}

function send(res, code, data) {
  const body = Buffer.from(JSON.stringify(data));
  res.writeHead(code, { "Content-Type": "application/json", "Content-Length": body.length });
  res.end(body);
}

http.createServer((req, res) => {
  if (TOKEN && (req.headers["x-deck-token"] || "") !== TOKEN) return send(res, 401, { error: "unauthorized" });
  if (req.method === "GET" && req.url === "/api/status") {
    return send(res, 200, { os: os.type(), version: "1.0", media: state });
  }
  let raw = "";
  req.on("data", (chunk) => { raw += chunk; });
  req.on("end", () => {
    let data = {};
    try { data = JSON.parse(raw || "{}"); } catch (_) {}
    if (req.method === "POST" && req.url === "/api/media") {
      handleMedia(data.action);
      return send(res, 200, { ok: true, media: state });
    }
    if (req.method === "POST" && req.url === "/api/volume") {
      const level = Math.max(0, Math.min(100, Number(data.level ?? state.volume)));
      state.volume = level; state.isMuted = level === 0;
      if (process.platform === "darwin") execFile("osascript", ["-e", `set volume output volume ${'$'}{level}`]);
      else if (process.platform === "linux") execFile("pactl", ["set-sink-volume", "@DEFAULT_SINK@", `${'$'}{level}%`]);
      else handleMedia(level === 0 ? "mute" : "vol_up");
      return send(res, 200, { ok: true, media: state });
    }
    if (req.method === "POST" && req.url === "/api/shortcut") {
      handleShortcut(Array.isArray(data.modifiers) ? data.modifiers : [], data.key);
      return send(res, 200, { ok: true });
    }
    send(res, 404, { error: "not_found" });
  });
}).listen(PORT, "0.0.0.0", () => {
  console.log(`DeckPC listo en http://${'$'}{localIp()}:${'$'}{PORT}`);
});
""".trimIndent()

    val unixShellSource: String = """
#!/usr/bin/env bash
# DeckPC Server para macOS / Linux (Bash nativo · sin Python)
# Uso: chmod +x deckpc_unix.sh && ./deckpc_unix.sh
PORT=8765
IS_PLAYING=false
VOLUME=50
IS_MUTED=false
OS_NAME="$(uname -s)"

local_ip() {
  if [ "${'$'}OS_NAME" = "Darwin" ]; then
    ipconfig getifaddr en0 2>/dev/null || echo "127.0.0.1"
  else
    hostname -I 2>/dev/null | awk '{print ${'$'}1}' || echo "127.0.0.1"
  fi
}

do_media() {
  local action="${'$'}1"
  case "${'$'}action" in
    play_pause) IS_PLAYING="${'$'}([ "${'$'}IS_PLAYING" = true ] && echo false || echo true)" ;;
    stop) IS_PLAYING=false ;;
    mute) IS_MUTED="${'$'}([ "${'$'}IS_MUTED" = true ] && echo false || echo true)" ;;
    vol_up) VOLUME=$(( VOLUME + 5 )); [ "${'$'}VOLUME" -gt 100 ] && VOLUME=100 ;;
    vol_down) VOLUME=$(( VOLUME - 5 )); [ "${'$'}VOLUME" -lt 0 ] && VOLUME=0 ;;
  esac
  if [ "${'$'}OS_NAME" = "Darwin" ]; then
    case "${'$'}action" in
      play_pause) osascript -e 'tell application "Music" to playpause' 2>/dev/null || true ;;
      next) osascript -e 'tell application "Music" to next track' 2>/dev/null || true ;;
      prev) osascript -e 'tell application "Music" to previous track' 2>/dev/null || true ;;
      mute) osascript -e "set volume output muted ${'$'}IS_MUTED" 2>/dev/null || true ;;
      vol_up|vol_down) osascript -e "set volume output volume ${'$'}VOLUME" 2>/dev/null || true ;;
    esac
  else
    case "${'$'}action" in
      play_pause) xdotool key XF86AudioPlay 2>/dev/null || true ;;
      next) xdotool key XF86AudioNext 2>/dev/null || true ;;
      prev) xdotool key XF86AudioPrev 2>/dev/null || true ;;
      stop) xdotool key XF86AudioStop 2>/dev/null || true ;;
      mute) xdotool key XF86AudioMute 2>/dev/null || true ;;
      vol_up) xdotool key XF86AudioRaiseVolume 2>/dev/null || true ;;
      vol_down) xdotool key XF86AudioLowerVolume 2>/dev/null || true ;;
    esac
  fi
}

echo "DeckPC listo en http://$(local_ip):${'$'}PORT (${'$'}OS_NAME · Ctrl+C para salir)"
FIFO="/tmp/deckpc_fifo_${'$'}${'$'}"
rm -f "${'$'}FIFO"; mkfifo "${'$'}FIFO"
trap 'rm -f "${'$'}FIFO"; exit 0' INT TERM

while true; do
  {
    read -r method path _ || continue
    cl=0
    while read -r line; do
      line="${'$'}{line%${'$'}'\r'}"
      [ -z "${'$'}line" ] && break
      case "${'$'}line" in
        [Cc]ontent-[Ll]ength:*) cl="${'$'}{line#*: }" ;;
      esac
    done
    body=""
    [ "${'$'}cl" -gt 0 ] 2>/dev/null && body="$(dd bs=1 count="${'$'}cl" 2>/dev/null)"

    if [ "${'$'}method" = "GET" ] && [ "${'$'}path" = "/api/status" ]; then
      resp="{\"os\":\"${'$'}OS_NAME\",\"version\":\"1.0\",\"media\":{\"isPlaying\":${'$'}IS_PLAYING,\"volume\":${'$'}VOLUME,\"isMuted\":${'$'}IS_MUTED}}"
    elif [ "${'$'}method" = "POST" ] && [ "${'$'}path" = "/api/media" ]; then
      act="$(printf '%s' "${'$'}body" | sed -n 's/.*"action"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
      do_media "${'$'}act"
      resp="{\"ok\":true,\"media\":{\"isPlaying\":${'$'}IS_PLAYING,\"volume\":${'$'}VOLUME,\"isMuted\":${'$'}IS_MUTED}}"
    elif [ "${'$'}method" = "POST" ] && [ "${'$'}path" = "/api/volume" ]; then
      lvl="$(printf '%s' "${'$'}body" | sed -n 's/.*"level"[[:space:]]*:[[:space:]]*\([0-9]*\).*/\1/p')"
      [ -n "${'$'}lvl" ] && VOLUME="${'$'}lvl"
      [ "${'$'}OS_NAME" = "Darwin" ] && osascript -e "set volume output volume ${'$'}VOLUME" 2>/dev/null || pactl set-sink-volume @DEFAULT_SINK@ "${'$'}{VOLUME}%" 2>/dev/null || true
      resp="{\"ok\":true,\"media\":{\"isPlaying\":${'$'}IS_PLAYING,\"volume\":${'$'}VOLUME,\"isMuted\":${'$'}IS_MUTED}}"
    elif [ "${'$'}method" = "POST" ] && [ "${'$'}path" = "/api/shortcut" ]; then
      key="$(printf '%s' "${'$'}body" | sed -n 's/.*"key"[[:space:]]*:[[:space:]]*"\([a-zA-Z0-9]*\)".*/\1/p')"
      if [ "${'$'}OS_NAME" = "Darwin" ] && [ -n "${'$'}key" ]; then
        osascript -e "tell application \"System Events\" to keystroke \"${'$'}key\"" 2>/dev/null || true
      elif [ -n "${'$'}key" ]; then
        xdotool key "${'$'}key" 2>/dev/null || true
      fi
      resp="{\"ok\":true}"
    else
      resp="{\"error\":\"not_found\"}"
    fi
    printf "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: %d\r\nConnection: close\r\n\r\n%s" "${'$'}{#resp}" "${'$'}resp"
  } < "${'$'}FIFO" | if [ "${'$'}OS_NAME" = "Darwin" ]; then nc -l "${'$'}PORT" > "${'$'}FIFO"; else nc -l -p "${'$'}PORT" -q 1 > "${'$'}FIFO"; fi
done
""".trimIndent()
}
