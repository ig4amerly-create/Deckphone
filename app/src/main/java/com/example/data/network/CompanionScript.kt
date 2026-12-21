package com.example.data.network

enum class TerminalPlatform(
    val id: String,
    val label: String,
    val requirementNote: String,
    val filename: String,
    val saveHint: String,
    val setupCmd: String?,
    val runCmd: String
) {
    POWERSHELL(
        id = "powershell",
        label = "PowerShell",
        requirementNote = "Windows 10/11 · Sin instalar nada (nativo)",
        filename = "deckpc_windows.ps1",
        saveHint = "Guarda el script como deckpc_windows.ps1 y ejecuta en esa carpeta:",
        setupCmd = null,
        runCmd = "powershell -NoProfile -ExecutionPolicy Bypass -File .\\deckpc_windows.ps1"
    ),
    NODE(
        id = "node",
        label = "Node.js",
        requirementNote = "Windows / macOS / Linux · Sin npm ni Python",
        filename = "deckpc_server.js",
        saveHint = "Guarda el script como deckpc_server.js y ejecuta en esa carpeta:",
        setupCmd = null,
        runCmd = "node deckpc_server.js"
    ),
    UNIX_SH(
        id = "unix",
        label = "Bash (Mac/Linux)",
        requirementNote = "Terminal nativa · socat o nc + osascript / xdotool",
        filename = "deckpc_unix.sh",
        saveHint = "Guarda el script como deckpc_unix.sh y ejecuta en esa carpeta:",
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
# Guardar como: deckpc_windows.ps1
# Ejecutar: powershell -NoProfile -ExecutionPolicy Bypass -File .\deckpc_windows.ps1
${'$'}Port = 8765
${'$'}Token = ""  # Opcional: define un PIN igual al de la app

Add-Type -TypeDefinition @'
using System;
using System.Threading;
using System.Runtime.InteropServices;
public class DeckKey {
    [DllImport("user32.dll")]
    public static extern void keybd_event(byte bVk, byte bScan, uint dwFlags, UIntPtr dwExtraInfo);
    [DllImport("user32.dll")]
    public static extern bool LockWorkStation();
    const uint EXT = 0x0001;
    const uint KEYUP = 0x0002;
    static bool IsExt(byte vk) {
        return (vk >= 0x21 && vk <= 0x28) || vk == 0x2C || vk == 0x2D || vk == 0x2E ||
               vk == 0x5B || vk == 0x5C || (vk >= 0xAD && vk <= 0xB3);
    }
    public static void Tap(byte vk) {
        uint f = IsExt(vk) ? EXT : 0;
        keybd_event(vk, 0, f, UIntPtr.Zero);
        Thread.Sleep(25);
        keybd_event(vk, 0, f | KEYUP, UIntPtr.Zero);
    }
    public static void Combo(byte[] mods, byte key) {
        foreach (byte m in mods) {
            keybd_event(m, 0, IsExt(m) ? EXT : 0, UIntPtr.Zero);
            Thread.Sleep(15);
        }
        uint kf = IsExt(key) ? EXT : 0;
        keybd_event(key, 0, kf, UIntPtr.Zero);
        Thread.Sleep(35);
        keybd_event(key, 0, kf | KEYUP, UIntPtr.Zero);
        for (int i = mods.Length - 1; i >= 0; i--) {
            Thread.Sleep(15);
            keybd_event(mods[i], 0, (IsExt(mods[i]) ? EXT : 0) | KEYUP, UIntPtr.Zero);
        }
    }
}
'@

${'$'}State = @{ isPlaying = ${'$'}false; volume = 50; isMuted = ${'$'}false; title = ""; artist = "" }
${'$'}VkMap = @{
    "ctrl" = 0x11; "control" = 0x11; "alt" = 0x12; "shift" = 0x10; "win" = 0x5B; "cmd" = 0x5B; "meta" = 0x5B
    "space" = 0x20; "enter" = 0x0D; "tab" = 0x09; "esc" = 0x1B; "escape" = 0x1B
    "backspace" = 0x08; "delete" = 0x2E; "del" = 0x2E; "printscreen" = 0x2C; "prtsc" = 0x2C
    "left" = 0x25; "up" = 0x26; "right" = 0x27; "down" = 0x28
    "home" = 0x24; "end" = 0x23; "pgup" = 0x21; "pgdn" = 0x22
    "f1" = 0x70; "f2" = 0x71; "f3" = 0x72; "f4" = 0x73
    "f5" = 0x74; "f6" = 0x75; "f7" = 0x76; "f8" = 0x77
    "f9" = 0x78; "f10" = 0x79; "f11" = 0x7A; "f12" = 0x7B
}

function Get-Vk([string]${'$'}name) {
    if ([string]::IsNullOrWhiteSpace(${'$'}name)) { return 0 }
    ${'$'}k = ${'$'}name.Trim().ToLower()
    if (${'$'}VkMap.ContainsKey(${'$'}k)) { return [byte]${'$'}VkMap[${'$'}k] }
    if (${'$'}k.Length -eq 1) {
        ${'$'}c = [int][char]${'$'}k.ToUpper()
        if ((${'$'}c -ge 0x30 -and ${'$'}c -le 0x39) -or (${'$'}c -ge 0x41 -and ${'$'}c -le 0x5A)) { return [byte]${'$'}c }
    }
    return 0
}

function Get-LocalLanIp {
    try {
        ${'$'}s = [System.Net.Sockets.Socket]::new(
            [System.Net.Sockets.AddressFamily]::InterNetwork,
            [System.Net.Sockets.SocketType]::Dgram,
            [System.Net.Sockets.ProtocolType]::Udp
        )
        ${'$'}s.Connect("8.8.8.8", 80)
        ${'$'}ip = ${'$'}s.LocalEndPoint.Address.ToString()
        ${'$'}s.Close()
        if (${'$'}ip -and ${'$'}ip -ne "0.0.0.0") { return ${'$'}ip }
    } catch { }
    ${'$'}fallback = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object { ${'$'}_.IPAddress -notlike "127.*" -and ${'$'}_.IPAddress -notlike "169.254.*" } |
        Select-Object -First 1 -ExpandProperty IPAddress
    if (${'$'}fallback) { return ${'$'}fallback }
    return "127.0.0.1"
}

function Read-HttpRequest([System.Net.Sockets.NetworkStream]${'$'}stream) {
    ${'$'}ms = [System.IO.MemoryStream]::new()
    ${'$'}buf = New-Object byte[] 4096
    ${'$'}headerEnd = -1
    while (${'$'}headerEnd -lt 0) {
        ${'$'}n = ${'$'}stream.Read(${'$'}buf, 0, ${'$'}buf.Length)
        if (${'$'}n -le 0) { return ${'$'}null }
        ${'$'}ms.Write(${'$'}buf, 0, ${'$'}n)
        ${'$'}all = ${'$'}ms.ToArray()
        for (${'$'}i = 0; ${'$'}i -le ${'$'}all.Length - 4; ${'$'}i++) {
            if (${'$'}all[${'$'}i] -eq 13 -and ${'$'}all[${'$'}i+1] -eq 10 -and ${'$'}all[${'$'}i+2] -eq 13 -and ${'$'}all[${'$'}i+3] -eq 10) {
                ${'$'}headerEnd = ${'$'}i
                break
            }
        }
        if (${'$'}ms.Length -gt 65536) { return ${'$'}null }
    }
    ${'$'}all = ${'$'}ms.ToArray()
    ${'$'}headerText = [System.Text.Encoding]::ASCII.GetString(${'$'}all, 0, ${'$'}headerEnd)
    ${'$'}lines = ${'$'}headerText -split "`r`n"
    if (${'$'}lines.Length -eq 0) { return ${'$'}null }
    ${'$'}parts = ${'$'}lines[0].Split(" ")
    if (${'$'}parts.Length -lt 2) { return ${'$'}null }
    ${'$'}contentLen = 0
    ${'$'}reqToken = ""
    for (${'$'}i = 1; ${'$'}i -lt ${'$'}lines.Length; ${'$'}i++) {
        if (${'$'}lines[${'$'}i] -match "^(?i)Content-Length:\s*(\d+)") { ${'$'}contentLen = [int]${'$'}Matches[1] }
        if (${'$'}lines[${'$'}i] -match "^(?i)X-Deck-Token:\s*(.+)") { ${'$'}reqToken = ${'$'}Matches[1].Trim() }
    }
    ${'$'}bodyStart = ${'$'}headerEnd + 4
    ${'$'}bodyMs = [System.IO.MemoryStream]::new()
    ${'$'}already = ${'$'}all.Length - ${'$'}bodyStart
    if (${'$'}already -gt 0) { ${'$'}bodyMs.Write(${'$'}all, ${'$'}bodyStart, ${'$'}already) }
    while (${'$'}bodyMs.Length -lt ${'$'}contentLen) {
        ${'$'}rem = [Math]::Min(${'$'}buf.Length, ${'$'}contentLen - [int]${'$'}bodyMs.Length)
        ${'$'}n = ${'$'}stream.Read(${'$'}buf, 0, ${'$'}rem)
        if (${'$'}n -le 0) { break }
        ${'$'}bodyMs.Write(${'$'}buf, 0, ${'$'}n)
    }
    ${'$'}bodyText = if (${'$'}contentLen -gt 0) { [System.Text.Encoding]::UTF8.GetString(${'$'}bodyMs.ToArray(), 0, [Math]::Min(${'$'}contentLen, [int]${'$'}bodyMs.Length)) } else { "" }
    return @{ Method = ${'$'}parts[0]; Path = ${'$'}parts[1]; Token = ${'$'}reqToken; Body = ${'$'}bodyText }
}

function Invoke-DeckMedia([string]${'$'}action) {
    switch (${'$'}action) {
        "play_pause" { [DeckKey]::Tap(0xB3); ${'$'}State.isPlaying = -not ${'$'}State.isPlaying }
        "next"       { [DeckKey]::Tap(0xB0) }
        "prev"       { [DeckKey]::Tap(0xB1) }
        "stop"       { [DeckKey]::Tap(0xB2); ${'$'}State.isPlaying = ${'$'}false }
        "mute"       { [DeckKey]::Tap(0xAD); ${'$'}State.isMuted = -not ${'$'}State.isMuted }
        "vol_up"     { [DeckKey]::Tap(0xAF); ${'$'}State.volume = [Math]::Min(100, ${'$'}State.volume + 2); ${'$'}State.isMuted = ${'$'}false }
        "vol_down"   { [DeckKey]::Tap(0xAE); ${'$'}State.volume = [Math]::Max(0, ${'$'}State.volume - 2) }
    }
}

${'$'}LocalIp = Get-LocalLanIp
${'$'}Listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Any, ${'$'}Port)
${'$'}Listener.Start()
Write-Host "DeckPC listo en http://${'$'}{LocalIp}:${'$'}{Port} (Ctrl+C para salir)" -ForegroundColor Cyan

while (${'$'}true) {
    ${'$'}Client = ${'$'}Listener.AcceptTcpClient()
    ${'$'}Client.ReceiveTimeout = 5000
    ${'$'}Client.SendTimeout = 5000
    try {
        ${'$'}Stream = ${'$'}Client.GetStream()
        ${'$'}Req = Read-HttpRequest ${'$'}Stream
        if (-not ${'$'}Req) { continue }
        ${'$'}Method = ${'$'}Req.Method; ${'$'}Path = ${'$'}Req.Path.Split("?")[0]

        if (${'$'}Token -and ${'$'}Req.Token -ne ${'$'}Token) {
            ${'$'}RespJson = '{"error":"unauthorized"}'; ${'$'}Code = "401 Unauthorized"
        } elseif (${'$'}Method -eq "GET" -and ${'$'}Path -eq "/api/status") {
            ${'$'}RespJson = @{ os = "Windows"; version = "1.1"; media = ${'$'}State } | ConvertTo-Json -Compress
            ${'$'}Code = "200 OK"
        } elseif (${'$'}Method -eq "POST" -and ${'$'}Path -eq "/api/media") {
            ${'$'}Data = ${'$'}Req.Body | ConvertFrom-Json
            ${'$'}act = [string]${'$'}Data.action
            Write-Host "<- media: ${'$'}act" -ForegroundColor DarkGray
            Invoke-DeckMedia ${'$'}act
            ${'$'}RespJson = @{ ok = ${'$'}true; media = ${'$'}State } | ConvertTo-Json -Compress
            ${'$'}Code = "200 OK"
        } elseif (${'$'}Method -eq "POST" -and ${'$'}Path -eq "/api/volume") {
            ${'$'}Data = ${'$'}Req.Body | ConvertFrom-Json
            ${'$'}Target = [Math]::Max(0, [Math]::Min(100, [int]${'$'}Data.level))
            Write-Host "<- volume: ${'$'}Target%" -ForegroundColor DarkGray
            ${'$'}Diff = ${'$'}Target - ${'$'}State.volume
            ${'$'}Steps = [int][Math]::Floor([Math]::Abs(${'$'}Diff) / 2)
            ${'$'}Vk = if (${'$'}Diff -gt 0) { 0xAF } else { 0xAE }
            for (${'$'}i = 0; ${'$'}i -lt ${'$'}Steps; ${'$'}i++) { [DeckKey]::Tap(${'$'}Vk) }
            ${'$'}State.volume = ${'$'}Target; ${'$'}State.isMuted = (${'$'}Target -eq 0)
            ${'$'}RespJson = @{ ok = ${'$'}true; media = ${'$'}State } | ConvertTo-Json -Compress
            ${'$'}Code = "200 OK"
        } elseif (${'$'}Method -eq "POST" -and ${'$'}Path -eq "/api/shortcut") {
            ${'$'}Data = ${'$'}Req.Body | ConvertFrom-Json
            ${'$'}ModNames = @(${'$'}Data.modifiers | ForEach-Object { ([string]${'$'}_).ToLower() })
            ${'$'}KeyName = ([string]${'$'}Data.key).ToLower()
            Write-Host "<- shortcut: ${'$'}((${'$'}ModNames + ${'$'}KeyName) -join '+')" -ForegroundColor DarkGray
            if (${'$'}ModNames.Count -eq 1 -and ${'$'}ModNames[0] -eq "win" -and ${'$'}KeyName -eq "l") {
                [void][DeckKey]::LockWorkStation()
            } else {
                ${'$'}Mods = [byte[]]@(${'$'}ModNames | ForEach-Object { Get-Vk ${'$'}_ } | Where-Object { ${'$'}_ -ne 0 })
                ${'$'}Key = Get-Vk ${'$'}KeyName
                if (${'$'}Key -ne 0) { [DeckKey]::Combo(${'$'}Mods, ${'$'}Key) }
            }
            ${'$'}RespJson = '{"ok":true}'; ${'$'}Code = "200 OK"
        } else {
            ${'$'}RespJson = '{"error":"not_found"}'; ${'$'}Code = "404 Not Found"
        }

        ${'$'}Bytes = [System.Text.Encoding]::UTF8.GetBytes(${'$'}RespJson)
        ${'$'}Header = "HTTP/1.1 ${'$'}Code`r`nContent-Type: application/json`r`nContent-Length: ${'$'}(${'$'}Bytes.Length)`r`nConnection: close`r`n`r`n"
        ${'$'}HeaderBytes = [System.Text.Encoding]::ASCII.GetBytes(${'$'}Header)
        ${'$'}Stream.Write(${'$'}HeaderBytes, 0, ${'$'}HeaderBytes.Length)
        ${'$'}Stream.Write(${'$'}Bytes, 0, ${'$'}Bytes.Length)
    } catch {
        Write-Host "[Error] ${'$'}(${'$'}_.Exception.Message)" -ForegroundColor Red
    } finally {
        ${'$'}Client.Close()
    }
}
""".trimIndent()

    val nodeSource: String = """
#!/usr/bin/env node
// DeckPC Server en Node.js (Windows / macOS / Linux · sin npm ni Python)
// Guardar como: deckpc_server.js  |  Ejecutar: node deckpc_server.js
const http = require("http");
const os = require("os");
const { execFile, spawn } = require("child_process");

const PORT = 8765;
const TOKEN = ""; // Opcional: define un PIN igual al de la app
const state = { isPlaying: false, volume: 50, isMuted: false, title: "", artist: "" };

const WIN_VK = {
  ctrl: 0x11, control: 0x11, alt: 0x12, shift: 0x10, win: 0x5b, cmd: 0x5b,
  space: 0x20, enter: 0x0d, tab: 0x09, esc: 0x1b, backspace: 0x08,
  delete: 0x2e, del: 0x2e, printscreen: 0x2c, prtsc: 0x2c,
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

// Worker persistente en Windows: compila user32.dll una sola vez (respuesta instantanea)
let winPs = null;
if (process.platform === "win32") {
  winPs = spawn("powershell", ["-NoProfile", "-Command", "-"], { stdio: ["pipe", "ignore", "pipe"] });
  winPs.stderr.on("data", (d) => console.error("[PS]", d.toString().trim()));
  winPs.stdin.write(
    `Add-Type -MemberDefinition '[DllImport("user32.dll")]public static extern void keybd_event(byte b,byte s,uint f,UIntPtr e);[DllImport("user32.dll")]public static extern bool LockWorkStation();' -Name K -Namespace D\n`
  );
}

function isWinExt(vk) {
  return (vk >= 0x21 && vk <= 0x28) || vk === 0x2c || vk === 0x2d || vk === 0x2e ||
         vk === 0x5b || vk === 0x5c || (vk >= 0xad && vk <= 0xb3);
}
function winVk(name) {
  const k = String(name || "").toLowerCase();
  if (WIN_VK[k]) return WIN_VK[k];
  if (/^[a-z0-9]${'$'}/.test(k)) return k.toUpperCase().charCodeAt(0);
  return 0;
}
function winTap(vk, repeat = 1) {
  if (!vk || !winPs) return;
  const f = isWinExt(vk) ? 1 : 0;
  let cmd = "";
  for (let i = 0; i < repeat; i++) {
    cmd += `[D.K]::keybd_event(${'$'}{vk},0,${'$'}{f},[UIntPtr]::Zero);Start-Sleep -Milliseconds 20;[D.K]::keybd_event(${'$'}{vk},0,${'$'}{f | 2},[UIntPtr]::Zero);`;
  }
  winPs.stdin.write(cmd + "\n");
}
function winCombo(mods, key) {
  if (!winPs) return;
  if (mods.length === 1 && mods[0] === "win" && key === "l") {
    winPs.stdin.write("[void][D.K]::LockWorkStation()\n");
    return;
  }
  const k = winVk(key);
  if (!k) return;
  const mv = mods.map(winVk).filter(Boolean);
  const down = mv.map((m) => `[D.K]::keybd_event(${'$'}{m},0,${'$'}{isWinExt(m) ? 1 : 0},[UIntPtr]::Zero);Start-Sleep -Milliseconds 15;`).join("");
  const kf = isWinExt(k) ? 1 : 0;
  const up = mv.slice().reverse().map((m) => `;Start-Sleep -Milliseconds 15;[D.K]::keybd_event(${'$'}{m},0,${'$'}{(isWinExt(m) ? 1 : 0) | 2},[UIntPtr]::Zero)`).join("");
  winPs.stdin.write(`${'$'}{down}[D.K]::keybd_event(${'$'}{k},0,${'$'}{kf},[UIntPtr]::Zero);Start-Sleep -Milliseconds 30;[D.K]::keybd_event(${'$'}{k},0,${'$'}{kf | 2},[UIntPtr]::Zero)${'$'}{up}\n`);
}

function macMedia(cmd) {
  const script = `if application "Spotify" is running then\ntell application "Spotify" to ${'$'}{cmd}\nelse\ntell application "Music" to ${'$'}{cmd}\nend if`;
  execFile("osascript", ["-e", script], (err) => {
    if (err) console.error("[macOS media]", err.message);
  });
}

function handleMedia(action) {
  console.log("<- media:", action);
  const p = process.platform;
  if (action === "play_pause") state.isPlaying = !state.isPlaying;
  if (action === "stop") state.isPlaying = false;
  if (action === "mute") state.isMuted = !state.isMuted;
  if (action === "vol_up") { state.volume = Math.min(100, state.volume + 5); state.isMuted = false; }
  if (action === "vol_down") state.volume = Math.max(0, state.volume - 5);

  if (p === "win32") {
    const map = { play_pause: 0xb3, next: 0xb0, prev: 0xb1, stop: 0xb2, mute: 0xad, vol_up: 0xaf, vol_down: 0xae };
    winTap(map[action], action === "vol_up" || action === "vol_down" ? 2 : 1);
  } else if (p === "darwin") {
    if (action === "play_pause") macMedia("playpause");
    else if (action === "next") macMedia("next track");
    else if (action === "prev") macMedia("previous track");
    else if (action === "stop") macMedia("pause");
    else if (action === "mute") execFile("osascript", ["-e", `set volume output muted ${'$'}{state.isMuted}`]);
    else if (action === "vol_up" || action === "vol_down") execFile("osascript", ["-e", `set volume output volume ${'$'}{state.volume}`]);
  } else {
    const pMap = { play_pause: "play-pause", next: "next", prev: "previous", stop: "stop" };
    const xMap = { play_pause: "XF86AudioPlay", next: "XF86AudioNext", prev: "XF86AudioPrev", stop: "XF86AudioStop", mute: "XF86AudioMute", vol_up: "XF86AudioRaiseVolume", vol_down: "XF86AudioLowerVolume" };
    if (pMap[action]) {
      execFile("playerctl", [pMap[action]], (err) => {
        if (err && xMap[action]) execFile("xdotool", ["key", xMap[action]]);
      });
    } else if (xMap[action]) {
      execFile("xdotool", ["key", xMap[action]]);
    }
  }
}

function handleVolume(rawLevel) {
  const target = Math.max(0, Math.min(100, Math.round(Number(rawLevel ?? state.volume))));
  console.log("<- volume:", target + "%");
  const diff = target - state.volume;
  state.volume = target;
  state.isMuted = target === 0;

  if (process.platform === "win32") {
    const steps = Math.floor(Math.abs(diff) / 2);
    if (steps > 0) winTap(diff > 0 ? 0xaf : 0xae, steps);
  } else if (process.platform === "darwin") {
    execFile("osascript", ["-e", `set volume output volume ${'$'}{target}`]);
  } else {
    execFile("pactl", ["set-sink-volume", "@DEFAULT_SINK@", `${'$'}{target}%`], (err) => {
      if (err) execFile("amixer", ["sset", "Master", `${'$'}{target}%`]);
    });
  }
}

function handleShortcut(mods = [], key = "") {
  const k = String(key || "").toLowerCase();
  const cleanMods = mods.map((m) => String(m || "").toLowerCase());
  console.log("<- shortcut:", [...cleanMods, k].join("+"));
  if (!k) return;

  if (process.platform === "win32") {
    winCombo(cleanMods, k);
  } else if (process.platform === "darwin") {
    const mMap = { ctrl: "control down", alt: "option down", shift: "shift down", win: "command down" };
    const usingList = cleanMods.map((m) => mMap[m]).filter(Boolean);
    const using = usingList.length ? ` using {${'$'}{usingList.join(", ")}}` : "";
    const script = MAC_KEYCODE[k]
      ? `tell application "System Events" to key code ${'$'}{MAC_KEYCODE[k]}${'$'}{using}`
      : /^[a-z0-9]${'$'}/.test(k)
        ? `tell application "System Events" to keystroke "${'$'}{k}"${'$'}{using}`
        : "";
    if (script) execFile("osascript", ["-e", script], (err) => { if (err) console.error("[macOS shortcut]", err.message); });
  } else {
    const seq = cleanMods.map((m) => LINUX_KEY[m]).filter(Boolean);
    const lk = LINUX_KEY[k] || (/^([a-z0-9]|f([1-9]|1[0-2]))${'$'}/.test(k) ? k : "");
    if (lk) execFile("xdotool", ["key", [...seq, lk].join("+")], (err) => { if (err) console.error("[Linux xdotool]", err.message); });
  }
}

function localIp() {
  for (const list of Object.values(os.networkInterfaces())) {
    for (const net of list || []) {
      if ((net.family === "IPv4" || net.family === 4) && !net.internal) return net.address;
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
  const path = (req.url || "/").split("?")[0];
  if (req.method === "GET" && path === "/api/status") {
    return send(res, 200, { os: os.type(), version: "1.1", media: state });
  }
  let raw = "";
  req.on("data", (chunk) => { raw += chunk; });
  req.on("end", () => {
    let data = {};
    try { data = JSON.parse(raw || "{}"); } catch (_) {}
    if (req.method === "POST" && path === "/api/media") {
      handleMedia(data.action);
      return send(res, 200, { ok: true, media: state });
    }
    if (req.method === "POST" && path === "/api/volume") {
      handleVolume(data.level);
      return send(res, 200, { ok: true, media: state });
    }
    if (req.method === "POST" && path === "/api/shortcut") {
      handleShortcut(Array.isArray(data.modifiers) ? data.modifiers : [], data.key);
      return send(res, 200, { ok: true });
    }
    send(res, 404, { error: "not_found" });
  });
}).listen(PORT, "0.0.0.0", () => {
  console.log(`DeckPC listo en http://${'$'}{localIp()}:${'$'}{PORT} (Ctrl+C para salir)`);
});
""".trimIndent()

    val unixShellSource: String = """
#!/usr/bin/env bash
# DeckPC Server para macOS / Linux (Bash nativo · sin Python)
# Uso: chmod +x deckpc_unix.sh && ./deckpc_unix.sh
PORT=8765
TOKEN="" # Opcional: define un PIN igual al de la app
OS_NAME="$(uname -s)"
STATE_FILE="/tmp/deckpc_state_deck"
[ -f "${'$'}STATE_FILE" ] || printf 'false 50 false\n' > "${'$'}STATE_FILE"

read_state() { read -r IS_PLAYING VOLUME IS_MUTED < "${'$'}STATE_FILE" || { IS_PLAYING=false; VOLUME=50; IS_MUTED=false; }; }
write_state() { printf '%s %s %s\n' "${'$'}IS_PLAYING" "${'$'}VOLUME" "${'$'}IS_MUTED" > "${'$'}STATE_FILE"; }

local_ip() {
  if [ "${'$'}OS_NAME" = "Darwin" ]; then
    ipconfig getifaddr en0 2>/dev/null || ipconfig getifaddr en1 2>/dev/null || echo "127.0.0.1"
  else
    hostname -I 2>/dev/null | awk '{print ${'$'}1}' || echo "127.0.0.1"
  fi
}

mac_media() {
  osascript -e "if application \"Spotify\" is running then" -e "tell application \"Spotify\" to ${'$'}1" -e "else" -e "tell application \"Music\" to ${'$'}1" -e "end if" >/dev/null 2>&1 || true
}

do_media() {
  local action="${'$'}1"
  read_state
  case "${'$'}action" in
    play_pause) [ "${'$'}IS_PLAYING" = "true" ] && IS_PLAYING=false || IS_PLAYING=true ;;
    stop) IS_PLAYING=false ;;
    mute) [ "${'$'}IS_MUTED" = "true" ] && IS_MUTED=false || IS_MUTED=true ;;
    vol_up) VOLUME=$(( VOLUME + 5 )); [ "${'$'}VOLUME" -gt 100 ] && VOLUME=100; IS_MUTED=false ;;
    vol_down) VOLUME=$(( VOLUME - 5 )); [ "${'$'}VOLUME" -lt 0 ] && VOLUME=0 ;;
  esac
  write_state
  echo "<- media: ${'$'}action" >&2
  if [ "${'$'}OS_NAME" = "Darwin" ]; then
    case "${'$'}action" in
      play_pause) mac_media "playpause" ;;
      next) mac_media "next track" ;;
      prev) mac_media "previous track" ;;
      stop) mac_media "pause" ;;
      mute) osascript -e "set volume output muted ${'$'}IS_MUTED" >/dev/null 2>&1 || true ;;
      vol_up|vol_down) osascript -e "set volume output volume ${'$'}VOLUME" >/dev/null 2>&1 || true ;;
    esac
  else
    case "${'$'}action" in
      play_pause) playerctl play-pause 2>/dev/null || xdotool key XF86AudioPlay 2>/dev/null || true ;;
      next) playerctl next 2>/dev/null || xdotool key XF86AudioNext 2>/dev/null || true ;;
      prev) playerctl previous 2>/dev/null || xdotool key XF86AudioPrev 2>/dev/null || true ;;
      stop) playerctl stop 2>/dev/null || xdotool key XF86AudioStop 2>/dev/null || true ;;
      mute) xdotool key XF86AudioMute 2>/dev/null || pactl set-sink-mute @DEFAULT_SINK@ toggle 2>/dev/null || true ;;
      vol_up) pactl set-sink-volume @DEFAULT_SINK@ +5% 2>/dev/null || xdotool key XF86AudioRaiseVolume 2>/dev/null || true ;;
      vol_down) pactl set-sink-volume @DEFAULT_SINK@ -5% 2>/dev/null || xdotool key XF86AudioLowerVolume 2>/dev/null || true ;;
    esac
  fi
}

do_shortcut() {
  local body="${'$'}1"
  local key="$(printf '%s' "${'$'}body" | sed -n 's/.*"key"[[:space:]]*:[[:space:]]*"\([a-zA-Z0-9]*\)".*/\1/p' | tr '[:upper:]' '[:lower:]')"
  local mods_raw="$(printf '%s' "${'$'}body" | sed -n 's/.*"modifiers"[[:space:]]*:[[:space:]]*\[\([^]]*\)\].*/\1/p')"
  [ -z "${'$'}key" ] && return
  echo "<- shortcut: ${'$'}mods_raw + ${'$'}key" >&2

  if [ "${'$'}OS_NAME" = "Darwin" ]; then
    local using=""
    echo "${'$'}mods_raw" | grep -qi '"ctrl"' && using="${'$'}{using}control down, "
    echo "${'$'}mods_raw" | grep -qi '"alt"' && using="${'$'}{using}option down, "
    echo "${'$'}mods_raw" | grep -qi '"shift"' && using="${'$'}{using}shift down, "
    echo "${'$'}mods_raw" | grep -qi '"win"' && using="${'$'}{using}command down, "
    using="${'$'}{using%, }"
    local using_clause=""
    [ -n "${'$'}using" ] && using_clause=" using {${'$'}using}"
    local kc=""
    case "${'$'}key" in
      space) kc=49 ;; enter) kc=36 ;; tab) kc=48 ;; esc) kc=53 ;; backspace) kc=51 ;; delete) kc=117 ;;
      left) kc=123 ;; right) kc=124 ;; down) kc=125 ;; up) kc=126 ;; home) kc=115 ;; end) kc=119 ;;
      f1) kc=122 ;; f2) kc=120 ;; f3) kc=99 ;; f4) kc=118 ;; f5) kc=96 ;; f6) kc=97 ;;
      f7) kc=98 ;; f8) kc=100 ;; f9) kc=101 ;; f10) kc=109 ;; f11) kc=103 ;; f12) kc=111 ;;
    esac
    if [ -n "${'$'}kc" ]; then
      osascript -e "tell application \"System Events\" to key code ${'$'}kc${'$'}using_clause" >/dev/null 2>&1 || true
    elif printf '%s' "${'$'}key" | grep -Eq '^[a-z0-9]${'$'}'; then
      osascript -e "tell application \"System Events\" to keystroke \"${'$'}key\"${'$'}using_clause" >/dev/null 2>&1 || true
    fi
  else
    local combo=""
    echo "${'$'}mods_raw" | grep -qi '"ctrl"' && combo="${'$'}{combo}ctrl+"
    echo "${'$'}mods_raw" | grep -qi '"alt"' && combo="${'$'}{combo}alt+"
    echo "${'$'}mods_raw" | grep -qi '"shift"' && combo="${'$'}{combo}shift+"
    echo "${'$'}mods_raw" | grep -qi '"win"' && combo="${'$'}{combo}super+"
    local lk="${'$'}key"
    case "${'$'}key" in
      enter) lk="Return" ;; tab) lk="Tab" ;; esc) lk="Escape" ;; backspace) lk="BackSpace" ;;
      delete) lk="Delete" ;; printscreen) lk="Print" ;; left) lk="Left" ;; right) lk="Right" ;;
      up) lk="Up" ;; down) lk="Down" ;; home) lk="Home" ;; end) lk="End" ;;
    esac
    xdotool key "${'$'}{combo}${'$'}{lk}" >/dev/null 2>&1 || true
  fi
}

handle_request() {
  local method path _ cl=0 req_token=""
  read -r method path _ || return
  path="${'$'}{path%${'$'}'\r'}"
  path="${'$'}{path%%\?*}"
  while IFS= read -r line; do
    line="${'$'}{line%${'$'}'\r'}"
    [ -z "${'$'}line" ] && break
    case "${'$'}line" in
      [Cc]ontent-[Ll]ength:*) cl="${'$'}(printf '%s' "${'$'}{line#*:}" | tr -d '[:space:]')" ;;
      [Xx]-[Dd]eck-[Tt]oken:*) req_token="${'$'}(printf '%s' "${'$'}{line#*:}" | sed 's/^[[:space:]]*//')" ;;
    esac
  done
  local body=""
  if [ "${'$'}cl" -gt 0 ] 2>/dev/null; then
    body="$(dd bs=1 count="${'$'}cl" 2>/dev/null)"
  fi

  read_state
  local code="200 OK" resp=""
  if [ -n "${'$'}TOKEN" ] && [ "${'$'}req_token" != "${'$'}TOKEN" ]; then
    code="401 Unauthorized"; resp='{"error":"unauthorized"}'
  elif [ "${'$'}method" = "GET" ] && [ "${'$'}path" = "/api/status" ]; then
    resp="{\"os\":\"${'$'}OS_NAME\",\"version\":\"1.1\",\"media\":{\"isPlaying\":${'$'}IS_PLAYING,\"volume\":${'$'}VOLUME,\"isMuted\":${'$'}IS_MUTED}}"
  elif [ "${'$'}method" = "POST" ] && [ "${'$'}path" = "/api/media" ]; then
    local act="$(printf '%s' "${'$'}body" | sed -n 's/.*"action"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
    do_media "${'$'}act"
    read_state
    resp="{\"ok\":true,\"media\":{\"isPlaying\":${'$'}IS_PLAYING,\"volume\":${'$'}VOLUME,\"isMuted\":${'$'}IS_MUTED}}"
  elif [ "${'$'}method" = "POST" ] && [ "${'$'}path" = "/api/volume" ]; then
    local lvl="$(printf '%s' "${'$'}body" | sed -n 's/.*"level"[[:space:]]*:[[:space:]]*\([0-9]*\).*/\1/p')"
    if [ -n "${'$'}lvl" ]; then
      VOLUME="${'$'}lvl"; [ "${'$'}VOLUME" -eq 0 ] && IS_MUTED=true || IS_MUTED=false; write_state
      echo "<- volume: ${'$'}{VOLUME}%" >&2
      if [ "${'$'}OS_NAME" = "Darwin" ]; then
        osascript -e "set volume output volume ${'$'}VOLUME" >/dev/null 2>&1 || true
      else
        pactl set-sink-volume @DEFAULT_SINK@ "${'$'}{VOLUME}%" 2>/dev/null || amixer sset Master "${'$'}{VOLUME}%" >/dev/null 2>&1 || true
      fi
    fi
    resp="{\"ok\":true,\"media\":{\"isPlaying\":${'$'}IS_PLAYING,\"volume\":${'$'}VOLUME,\"isMuted\":${'$'}IS_MUTED}}"
  elif [ "${'$'}method" = "POST" ] && [ "${'$'}path" = "/api/shortcut" ]; then
    do_shortcut "${'$'}body"
    resp='{"ok":true}'
  else
    code="404 Not Found"; resp='{"error":"not_found"}'
  fi
  local len="$(LC_ALL=C printf '%s' "${'$'}resp" | wc -c | tr -d '[:space:]')"
  printf 'HTTP/1.1 %s\r\nContent-Type: application/json\r\nContent-Length: %s\r\nConnection: close\r\n\r\n%s' "${'$'}code" "${'$'}len" "${'$'}resp"
}

if [ "${'$'}1" = "--handle" ]; then
  handle_request
  exit 0
fi

echo "DeckPC listo en http://$(local_ip):${'$'}PORT (${'$'}OS_NAME · Ctrl+C para salir)"
if command -v socat >/dev/null 2>&1; then
  SCRIPT_PATH="$(cd "$(dirname "${'$'}0")" && pwd)/$(basename "${'$'}0")"
  exec socat TCP-LISTEN:${'$'}PORT,reuseaddr,fork EXEC:"bash \"${'$'}SCRIPT_PATH\" --handle"
fi

FIFO="/tmp/deckpc_fifo_${'$'}${'$'}"
trap 'rm -f "${'$'}FIFO" "${'$'}STATE_FILE"; exit 0' INT TERM
rm -f "${'$'}FIFO"; mkfifo "${'$'}FIFO"

NC_ARGS="-l -p ${'$'}PORT"
if [ "${'$'}OS_NAME" = "Darwin" ] || nc -h 2>&1 | grep -q 'usage: nc'; then
  NC_ARGS="-l ${'$'}PORT"
elif nc -h 2>&1 | grep -q -- ' -q '; then
  NC_ARGS="-l -p ${'$'}PORT -q 1"
fi

while true; do
  handle_request < "${'$'}FIFO" | nc ${'$'}NC_ARGS > "${'$'}FIFO"
done
""".trimIndent()
}
