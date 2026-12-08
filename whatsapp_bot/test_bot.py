"""Offline test: no Meta or Google account needed. Run:  python test_bot.py"""
import os, json, time
os.environ.update(VERIFY_TOKEN="secret", GEMINI_API_KEY="x", WHATSAPP_TOKEN="t", PHONE_NUMBER_ID="1")
import app as bot

sent = []
bot.wa_send = lambda to, text: sent.append((to, text))
FOOD = {"is_food": True, "name": "roast chicken with vegetables", "calories": 160, "protein": 18, "carbs": 6,
        "sugar": 3, "fat": 7, "saturated_fat": 2, "fiber": 2, "sodium_mg": 300, "vegetarian": "no",
        "serving_grams": 420, "serving_note": "about 1 dinner plate", "allergens": []}
THING = {"is_food": False, "object_name": "laptop", "object_category": "Electronics",
         "object_description": "A portable computer.", "object_facts": ["Has a keyboard", "Battery powered"]}
bot.gemini_json = lambda parts: FOOD if "Give nutrition" in parts[-1]["text"] or True else THING
bot.wa_download_image = lambda mid: (b"\xff\xd8fake", "image/jpeg")
c = bot.app.test_client()

# 1 webhook verification
assert c.get("/webhook?hub.mode=subscribe&hub.verify_token=secret&hub.challenge=123").data == b"123"
assert c.get("/webhook?hub.mode=subscribe&hub.verify_token=wrong&hub.challenge=123").status_code == 403

def payload(msg):
    return {"entry": [{"changes": [{"value": {"messages": [msg]}}]}]}

# 2 image message
r = c.post("/webhook", json=payload({"from": "4477", "type": "image", "image": {"id": "m1"}}))
assert r.status_code == 200; time.sleep(0.5)
out = sent[-1][1]; print(out)
assert "420 g" in out and "Health score" in out and "kcal" in out

# 3 portion follow-up: 840 g must double the calories (160*8.4=1344)
c.post("/webhook", json=payload({"from": "4477", "type": "text", "text": {"body": "840 g"}})); time.sleep(0.5)
assert "1344 kcal" in sent[-1][1], sent[-1][1]

# 4 text lookup and help
c.post("/webhook", json=payload({"from": "4477", "type": "text", "text": {"body": "paneer tikka"}})); time.sleep(0.5)
assert "kcal" in sent[-1][1]
c.post("/webhook", json=payload({"from": "4477", "type": "text", "text": {"body": "hi"}})); time.sleep(0.5)
assert "FreshPlate AI" in sent[-1][1]

# 5 non-food object
bot.gemini_json = lambda parts: THING
c.post("/webhook", json=payload({"from": "4477", "type": "image", "image": {"id": "m2"}})); time.sleep(0.5)
assert "does not look like food" in sent[-1][1]

# 6 error is reported to the user, not swallowed
def boom(parts): raise RuntimeError("The AI service is busy")
bot.gemini_json = boom
c.post("/webhook", json=payload({"from": "4477", "type": "image", "image": {"id": "m3"}})); time.sleep(0.5)
assert "something went wrong" in sent[-1][1]

# 7 signature check
bot.APP_SECRET = "s3"
assert c.post("/webhook", json=payload({"from": "1", "type": "text", "text": {"body": "hi"}})).status_code == 403
import hmac, hashlib
body = json.dumps(payload({"from": "1", "type": "text", "text": {"body": "hi"}})).encode()
sig = "sha256=" + hmac.new(b"s3", body, hashlib.sha256).hexdigest()
assert c.post("/webhook", data=body, headers={"X-Hub-Signature-256": sig, "Content-Type": "application/json"}).status_code == 200

# 8 Twilio sandbox: text, image, signature
bot.APP_SECRET = ""
bot.gemini_json = lambda parts: FOOD
tsent = []
bot.twilio_send = lambda to, text: tsent.append((to, text))
bot.twilio_fetch = lambda url: (b"\xff\xd8fake", "image/jpeg")
r = c.post("/twilio", data={"From": "whatsapp:+447000000000", "Body": "hi", "NumMedia": "0"}); time.sleep(0.5)
assert r.status_code == 200 and b"Response" in r.data and "FreshPlate AI" in tsent[-1][1]
c.post("/twilio", data={"From": "whatsapp:+447000000000", "Body": "", "NumMedia": "1",
       "MediaUrl0": "https://api.twilio.com/x", "MediaContentType0": "image/jpeg"}); time.sleep(0.5)
assert "Health score" in tsent[-1][1] and tsent[-1][0] == "whatsapp:+447000000000"
bot.TWILIO_TOKEN, bot.PUBLIC_URL = "tok", "https://example.com"
assert c.post("/twilio", data={"From": "whatsapp:+44", "Body": "hi", "NumMedia": "0"}).status_code == 403
form = {"From": "whatsapp:+44", "Body": "hi", "NumMedia": "0"}
import base64
sig = base64.b64encode(hmac.new(b"tok", ("https://example.com/twilio" + "".join(k + form[k] for k in sorted(form))).encode(), hashlib.sha1).digest()).decode()
assert c.post("/twilio", data=form, headers={"X-Twilio-Signature": sig}).status_code == 200
print("\nALL TESTS PASSED")
