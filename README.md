# FreshPlate AI

Android app (Kotlin, Jetpack Compose) for food and nutrition assessment. Part of Group 4's health assessment assistant project (individual part: Neeraj Mandru, ARU).

**What the app does**
- Runs Llama 3.2 1B Instruct on the phone with ExecuTorch (4-bit 8da4w, XNNPACK, ARM64) for offline chat
- Scans barcodes and QR codes (ML Kit) and looks products up in Open Food Facts; non-food products show product information only, never nutrition values
- Identifies food from photos, text search (built-in food table, USDA FoodData Central, Open Food Facts), food comparison, PDF reports
- Every result says how it was found (barcode, QR code, photo or search)
- Sign-in with e-mail, Google, Microsoft (MSAL) and GitHub through Firebase

## Setup
1. Open the project in Android Studio and let Gradle sync.
2. Copy `app/google-services.json.example` to `app/google-services.json` and fill in your own Firebase values (download the file from your Firebase project, package `com.example.freshplate`).
3. In `app/src/main/java/com/example/freshplate/Account.kt`, put your own keys in the `ApiKeys` object (USDA key, optional Gemini key). Do not commit them.
4. Export the model and put these files in `app/src/main/assets/` (they are not in this repository because of size and licence):
   - `llama3_1B_kv_sdpa_xnn_qe_4_64_1024_embedding_4bit.pte` (about 822 MB, exported with ExecuTorch from Llama 3.2 1B Instruct)
   - `tokenizer.model`
   - `llama_main` (arm64 runner built with NDK r29), only needed for the benchmark
5. Run on an ARM64 Android phone (minSdk 24) with at least 2 GB of free storage.

## Notes
- Microsoft sign-in needs your own Azure app registration; edit `app/src/main/res/raw/msal_config.json` and the manifest redirect.
- Nutrition values are estimates, not medical advice.
- See `WEEKLY_LOG.md` for the weekly progress log.

## WhatsApp assistant (`whatsapp_bot/`)
The assistant uses the same food logic as the app (identifies food from text or a photo, looks up or estimates nutrition, remembers the conversation per phone number).

- `app.py` (Python, Flask): the bot. It has a browser demo, an official WhatsApp Cloud API webhook (`/webhook`) and a Twilio sandbox route (`/twilio`).
- `bridge.js` (Node.js, whatsapp-web.js): unofficial bridge that links a WhatsApp Web session to the bot.

**Run it**
1. `cd whatsapp_bot`, then `pip install -r requirements.txt` and `npm install`.
2. Copy `.env.example` to `.env` and add your own values (real keys are not in this repository). A Gemini key is optional; without it the bot uses its built-in food table.
3. Start the bot with `python app.py` and the bridge with `npm start` (or edit and double-click `start_freshplate.bat`). Scan the QR code once under WhatsApp > Linked devices.
4. For the official route, create a Meta app with WhatsApp, put the token and phone number ID in `.env`, and set `https://<your-public-url>/webhook` as the webhook.

**Status:** the bridge works end to end (see the report, Section 3.3). The official Meta route was tested with Meta's test number, but messages were not delivered and Meta returned error 131031 (business account locked); production use needs business verification.
