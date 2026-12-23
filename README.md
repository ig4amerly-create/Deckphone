## How to connect your phone to PC DeckPC works within your local **Wi-Fi network** (no cloud or Python).
You just need to run one of the scripts included in the app from a terminal on your computer. 

### 1. Connect both devices to the same network 
Make sure your phone and computer are connected to the **same Wi-Fi/router** 
(avoid guest networks isolating devices). 

### 2. Copy the script to PC 1. 
Open **DeckPC** on your phone and go to the **Connect** tab.
2. Under **Server for any terminal**, choose your option: - **PowerShell** (`deckpc_windows.ps1`) — Windows 10/11,
   without installing anything. - **Node.js** (`deckpc_server.js`) — Windows,
   MacOS or Linux (without `npm`).- **Bash (Mac/Linux)** (`deckpc_unix.sh`) — Native terminal.
   3. Press **Copy Script** or **Share** to send it to your PC and save it with that name in a folder
      (for example, `Desk` or `Documents`).

## 3. Start the server from the terminal 
Open a terminal in the folder where you saved the file and
  run the command according to your option:**Windows (PowerShell):** ```powershell powershell 
  -NoProfile -ExecutionPolicy Bypass -File .\deckpc_windows.ps1

  Windows / macOS / Linux (Node.js):
  Bash
    node deckpc_server.js

  macOS / Linux (Bash):
  Bash
  chmod +x deckpc_unix.sh
  ./deckpc_unix.sh

### 4. Link the PC in the app
  In DeckPC → Connect, tap Add PC.
  Enter a name for the computer (e.g. Desktop PC).
  Enter the IP displayed by the terminal (e.g. 192.168.1.42) and port 8765.
  (Optional) If you defined a TOKEN within the script, type the same value in the token field.
  Save and tap Test Connection to check latency.
