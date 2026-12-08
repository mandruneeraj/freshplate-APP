# FreshPlate bot on Twilio's WhatsApp sandbox (no Meta developer account)

Use this if Meta's developer sign-up is blocked. Same bot, same replies; only the WhatsApp provider changes.
The sandbox is for testing and demos: each phone has to join it, and the join expires after 72 hours
of inactivity (just send the join code again).

1. **Twilio account.** Sign up at https://www.twilio.com/try-twilio (free trial). Verify your email and a phone
   number. If the text code does not arrive, choose the voice call option.
2. **Open the sandbox.** Console > Messaging > Try it out > *Send a WhatsApp message*.
   It shows the sandbox number (normally +1 415 523 8886) and a join code such as `join apple-tiger`.
3. **Join from your phone.** In WhatsApp send that exact join text to the sandbox number. You get a confirmation.
4. **Get your keys.** Console home shows *Account SID* and *Auth Token*.
5. **Run the bot.**
   ```
   pip install -r requirements.txt
   set TWILIO_ACCOUNT_SID=...   set TWILIO_AUTH_TOKEN=...   set GEMINI_API_KEY=...   (PowerShell: $env:NAME="...")
   python app.py
   ngrok http 8000        (in a second window; it prints an https address)
   ```
6. **Point Twilio at the bot.** Sandbox settings > *When a message comes in*:
   `https://YOUR-ADDRESS/twilio`, method **POST**. Save.
   (Optional: set `PUBLIC_URL` to the same address so the bot checks Twilio's signature.)
7. **Try it.** In the sandbox chat send "hi", then a meal photo, then "250 g".
8. **In the Android app.** Share / Print > *WhatsApp bot*, enter the sandbox number digits (14155238886).
   The app opens the chat; remember your phone must have joined the sandbox first.

Notes: trial accounts add a "Sent from your Twilio trial account" prefix to messages and can only message
numbers that joined the sandbox. Photos are sent to Google Gemini for analysis. Estimates only.
