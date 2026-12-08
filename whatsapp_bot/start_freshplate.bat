@echo off
REM Starts the FreshPlate WhatsApp bot and the bridge.
REM Put your own Gemini key in the next line (optional; the bot works with its built-in food table without it).
set GEMINI_API_KEY=PASTE_YOUR_KEY_HERE
REM SELF_ONLY=1 -> the bot answers only your own "Message yourself" chat.
set SELF_ONLY=0

cd /d "%~dp0"
start "FreshPlate bot" cmd /k "python app.py"
timeout /t 6 /nobreak >nul
start "FreshPlate WhatsApp bridge" cmd /k "npm start"
