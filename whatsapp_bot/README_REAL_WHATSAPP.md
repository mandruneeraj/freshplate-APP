# Real WhatsApp with no Meta/Twilio account

This links an actual WhatsApp account to the FreshPlate bot. Anyone who messages that number gets
replies from the bot (meal photo, food name, or "250 g").

**Use a spare number or WhatsApp Business app if you can.** This uses an unofficial method
(WhatsApp Web linking), which WhatsApp does not officially support; for a short demo the risk is low,
but do not use it on a number you cannot afford to lose.

1. Install Node.js 18+ from https://nodejs.org (LTS).
2. Keep the bot running in one window: `python app.py` (with GEMINI_API_KEY set).
3. In a second window:
   ```
   cd whatsapp_bridge
   npm install
   npm start
   ```
   The first install downloads a browser (~170 MB).
4. A QR code appears. On the phone: WhatsApp > Settings > Linked devices > Link a device > scan it.
5. When it says READY, ask a friend to message that number, or open "Message yourself" and send a meal photo.
   (Set `SELF_ONLY=1` to answer only your own self-chat.)
Sessions are saved in `.session`, so you only scan once.
