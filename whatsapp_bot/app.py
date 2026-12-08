"""FreshPlate AI - WhatsApp bot (WhatsApp Business Cloud API webhook).

A user sends a meal photo (or a food name) to the bot's WhatsApp number and gets
calories, macros, a portion estimate and a health score back. Replying "250 g"
re-calculates the last result for that portion.

The nutrition logic mirrors the Android app (same Gemini prompt and score rules).
"""
import hashlib
import hmac
import json
import os
import re
import concurrent.futures
import threading
import time

import socket

import requests
import urllib3.util.connection as _urllib3_conn
from flask import Flask, request, abort

# Some home networks have a broken IPv6 route that makes Google calls hang: use IPv4 only.
_urllib3_conn.allowed_gai_family = lambda: socket.AF_INET

GRAPH = "https://graph.facebook.com/v21.0"
GEMINI = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
MODELS = ["gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-flash-lite-latest", "gemini-3.7-flash", "gemini-flash-latest"]
PHOTO_MODELS = ["gemini-3.5-flash", "gemini-3.7-flash", "gemini-flash-latest", "gemini-3.5-flash-lite"]

VERIFY_TOKEN = os.environ.get("VERIFY_TOKEN", "")
WA_TOKEN = os.environ.get("WHATSAPP_TOKEN", "")
PHONE_ID = os.environ.get("PHONE_NUMBER_ID", "")
GEMINI_KEY = os.environ.get("GEMINI_API_KEY", "").strip().strip('"').strip("'").strip()
TWILIO_SID = os.environ.get("TWILIO_ACCOUNT_SID", "")
TWILIO_TOKEN = os.environ.get("TWILIO_AUTH_TOKEN", "")
TWILIO_FROM = os.environ.get("TWILIO_WHATSAPP_FROM", "whatsapp:+14155238886")  # Twilio sandbox number
PUBLIC_URL = os.environ.get("PUBLIC_URL", "")  # e.g. https://abc.ngrok-free.app  (only for Twilio signature check)
APP_SECRET = os.environ.get("APP_SECRET", "")  # optional: verifies that calls really come from Meta

SCHEMA = (
    'Reply with ONLY JSON: {"visible_items": [short strings, only for photos], "is_food": true/false, '
    '"name": "specific dish name", "calories": per 100 g, "protein": g per 100 g, "carbs": g per 100 g, '
    '"sugar": g per 100 g, "fat": g per 100 g, "saturated_fat": g per 100 g, "fiber": g per 100 g, '
    '"sodium_mg": per 100 g, "potassium_mg": per 100 g, "vegetarian": "yes"|"no"|"unknown", '
    '"serving_grams": estimated weight in grams of the WHOLE portion shown or typical, '
    '"serving_note": "short reason for the portion estimate", "ingredients": [short strings], "allergens": [..], '
    '"confidence": "low"|"medium"|"high", "alternatives": [up to 3 other possible dish names], '
    '"verdict": "one short sentence on how healthy it is", '
    '"object_name": "", "object_category": "", "object_description": "", "object_facts": []}'
)

IMAGE_PROMPT = (
    "You are an expert food and object recognition assistant. Look carefully at the photo. "
    "If it shows food or a drink, identify the SPECIFIC dish (a roast chicken with vegetables is not a hamburger) "
    "and estimate the nutrition of the WHOLE portion visible. First list every distinct food item you can see in "
    "visible_items (with a rough size), then base the name, serving_grams and all nutrition on those items; for a mixed "
    "plate the nutrition is the SUM of all items, and cooking oil, sauces and rice count. "
    "Estimate serving_grams from visible size cues: plate or bowl size (a dinner plate is ~26 cm), cutlery, hands, "
    "packaging, thickness and plate coverage. Never cap the number; give an honest estimate. "
    "Set confidence to low if the photo is blurry, dark or the food is partly hidden. "
    "If it is NOT food, set is_food to false and fill object_*. "
    + SCHEMA
)

DISCLAIMER = "_Estimates only, not medical advice._"
HELP = (
    "*FreshPlate AI* \U0001F957\n"
    "Send me a *photo of your meal* or type a food name and I will give calories, nutrients, a health score and details.\n"
    "Then tell me *how much you are having* (_350 g_, _1 kg_, _2 plates_, _half a bowl_) and I will recalculate.\n"
    "You can also just talk to me: ask about the food, healthier swaps, recipes, or whether it suits your goal."
)

app = Flask(__name__)
last_result = {}  # wa_id -> (per-100g dict, grams)
turns = {}        # wa_id -> [(role, text), ...] recent conversation, used for follow-up questions


# --------------------------------------------------------------------------- nutrition logic (same rules as the app)
def score_of(cal, sat, sugar, sodium, fiber, protein):
    s = 70
    if cal > 350: s -= 12
    if sat > 5: s -= 15
    if sugar > 15: s -= 15
    elif sugar > 8: s -= 6
    if sodium > 600: s -= 15
    elif sodium > 300: s -= 6
    if fiber >= 3: s += 12
    if protein >= 10: s += 8
    if cal < 80: s += 8
    return max(5, min(98, s))


def grade_of(score):
    return "Excellent" if score >= 70 else "Good" if score >= 45 else "Poor"


def num(d, k, default=0.0):
    try:
        return float(d.get(k, default) or 0)
    except (TypeError, ValueError):
        return default


def format_food(j, grams=None):
    """Builds the WhatsApp message for one food from the model's per-100g JSON."""
    g = grams if grams else max(5.0, min(1000000.0, num(j, "serving_grams", 100.0)))
    f = g / 100.0
    cal, pro, carb, sug, fat, sat, fib, sod, pot = (num(j, k) for k in
        ("calories", "protein", "carbs", "sugar", "fat", "saturated_fat", "fiber", "sodium_mg", "potassium_mg"))
    score = score_of(cal, sat, sug, sod, fib, pro)
    veg = {"yes": "Vegetarian", "no": "Contains meat/fish"}.get(str(j.get("vegetarian", "")).lower(), "Veg status unknown")
    conf = str(j.get("confidence", "")).lower()
    head = f"*{str(j.get('name', 'Food')).strip().title()}*  ({veg})"
    if conf in ("low", "medium", "high"):
        head += f"\nConfidence: {conf}"
    lines = [
        head,
        f"Portion: *{round(g)} g*" + (f" - {j['serving_note']}" if j.get("serving_note") and not grams else ""),
        "",
        f"Calories: *{round(cal * f)} kcal*",
        f"Protein: {pro * f:.1f} g",
        f"Carbs: {carb * f:.1f} g  (sugars {sug * f:.1f} g)",
        f"Fat: {fat * f:.1f} g  (saturated {sat * f:.1f} g)",
        f"Fibre: {fib * f:.1f} g",
        f"Sodium: {round(sod * f)} mg" + (f"   Potassium: {round(pot * f)} mg" if pot else ""),
        "",
        f"Health score: *{score}/100* ({grade_of(score)})",
    ]
    if j.get("verdict"):
        lines.append(str(j["verdict"]))
    ing = [str(x) for x in (j.get("ingredients") or [])][:10]
    if ing:
        lines += ["", "Ingredients: " + ", ".join(ing)]
    al = j.get("allergens") or []
    if al:
        lines.append("Allergens: " + ", ".join(str(a) for a in al))
    alt = [str(x) for x in (j.get("alternatives") or []) if str(x).strip()][:3]
    if alt:
        lines.append("Could also be: " + ", ".join(alt))
    lines += ["", "*How much are you having?* Reply with a weight (_350 g_, _1 kg_) or a size (_2 plates_, _half a bowl_), "
              "or ask me anything about this food.", DISCLAIMER]
    return "\n".join(lines)


def format_thing(j):
    facts = [f"- {x}" for x in (j.get("object_facts") or [])][:3]
    return "\n".join([
        f"*{str(j.get('object_name', 'Object')).strip().title()}*  ({j.get('object_category') or 'Object'})",
        str(j.get("object_description", "")),
        *facts,
        "",
        "That does not look like food, so there is no nutrition to show. Send a meal photo any time.",
    ])


# --------------------------------------------------------------------------- Gemini
class GeminiError(Exception):
    def __init__(self, msg, retryable=True):
        super().__init__(msg)
        self.retryable = retryable


def _error_text(r):
    try:
        return str(r.json()["error"]["message"])[:140]
    except Exception:
        return r.text[:140]


def _call_model(model, body):
    """One model call. Raises GeminiError with the real HTTP status and Google's message."""
    hdr = {"x-goog-api-key": GEMINI_KEY}
    try:
        r = requests.post(GEMINI.format(model=model), json=body, timeout=25, headers=hdr)
        if r.status_code == 400 and "thinking" in r.text.lower():
            b2 = dict(body)
            b2["generationConfig"] = {k: v for k, v in body["generationConfig"].items() if k != "thinkingConfig"}
            r = requests.post(GEMINI.format(model=model), json=b2, timeout=25, headers=hdr)
    except requests.RequestException as e:
        raise GeminiError(f"{model}: {type(e).__name__}", True)
    if r.status_code != 200:
        msg = _error_text(r)
        key_problem = r.status_code in (401, 403) or (r.status_code == 400 and "api key" in msg.lower())
        retry = (not key_problem) and r.status_code in (400, 404, 408, 429, 500, 502, 503, 504)
        raise GeminiError(f"{model}: HTTP {r.status_code} {msg}", retry)
    try:
        text = r.json()["candidates"][0]["content"]["parts"][0]["text"]
        text = re.sub(r"^```(?:json)?|```$", "", text.strip()).strip()
        return json.loads(text)
    except (KeyError, IndexError, ValueError, TypeError):
        raise GeminiError(f"{model}: unreadable answer", True)


def gemini_json(parts, photo=False):
    """Races the model chain (next model starts after 5 s) and returns the first good JSON answer."""
    if not GEMINI_KEY:
        raise RuntimeError("GEMINI_API_KEY is not set on the server.")
    body = {
        "contents": [{"parts": parts}],
        "generationConfig": {"responseMimeType": "application/json", "temperature": 0.1,
                              "thinkingConfig": {"thinkingBudget": 0}},
    }
    models = PHOTO_MODELS if photo else MODELS
    ex = concurrent.futures.ThreadPoolExecutor(max_workers=len(models))
    futs, launched, last = {}, 0, "unknown"
    deadline = time.time() + 50

    def start():
        nonlocal launched
        m = models[launched]
        launched += 1
        futs[ex.submit(_call_model, m, body)] = m

    try:
        start()
        while futs:
            wait = 5 if launched < len(models) else max(0.1, deadline - time.time())
            done, _ = concurrent.futures.wait(list(futs), timeout=wait, return_when=concurrent.futures.FIRST_COMPLETED)
            if not done:
                if launched < len(models):
                    start()
                    continue
                break
            for f in done:
                futs.pop(f)
                try:
                    return f.result()
                except GeminiError as e:
                    last = str(e)
                    if not e.retryable:
                        raise RuntimeError("Gemini refused the request (" + last + ")")
            if not futs and launched < len(models):
                start()
            if time.time() > deadline:
                break
        raise RuntimeError("The AI service is busy or unreachable (" + last + "). Please try again in a minute.")
    finally:
        ex.shutdown(wait=False, cancel_futures=True)


# --------------------------------------------------------------------------- WhatsApp Cloud API
def wa_send(to, text):
    if not (WA_TOKEN and PHONE_ID):
        print("[no WhatsApp credentials] would send to", to, ":", text[:80])
        return
    r = requests.post(f"{GRAPH}/{PHONE_ID}/messages", timeout=15,
                      headers={"Authorization": f"Bearer {WA_TOKEN}"},
                      json={"messaging_product": "whatsapp", "to": to, "type": "text",
                            "text": {"body": text[:4000], "preview_url": False}})
    if r.status_code >= 300:
        print("WhatsApp send failed:", r.status_code, r.text[:300])


def wa_download_image(media_id):
    """Two steps: ask Graph API for the media URL, then download it with the same token."""
    h = {"Authorization": f"Bearer {WA_TOKEN}"}
    meta = requests.get(f"{GRAPH}/{media_id}", headers=h, timeout=15)
    meta.raise_for_status()
    img = requests.get(meta.json()["url"], headers=h, timeout=30)
    img.raise_for_status()
    return img.content, meta.json().get("mime_type", "image/jpeg")


# --------------------------------------------------------------------------- message handlers
WEIGHT_RE = re.compile(r"(?:about|around|approximately|roughly)?\s*(\d+(?:\.\d+)?)\s*(kg|grams?|gms?|gm|g|oz|lbs?)?")
UNIT_G = {"kg": 1000.0, "oz": 28.35, "lb": 453.6, "lbs": 453.6}


def remember(wa_id, role, text):
    t = turns.setdefault(wa_id, [])
    t.append((role, text[:300]))
    del t[:-10]


def handle_image(wa_id, media_id, send=None, fetch=None):
    import base64
    send = send or wa_send
    fetch = fetch or wa_download_image
    send(wa_id, "Looking at your photo... \U0001F50D")
    data, mime = fetch(media_id)
    parts = [{"inline_data": {"mime_type": mime, "data": base64.b64encode(data).decode()}},
             {"text": IMAGE_PROMPT}]
    j = gemini_json(parts, photo=True)
    if not j.get("is_food", True):
        send(wa_id, format_thing(j))
        return
    g = max(5.0, min(1000000.0, num(j, "serving_grams", 100.0)))
    last_result[wa_id] = (j, g)
    remember(wa_id, "user", "[sent a photo]")
    remember(wa_id, "bot", f"Identified {j.get('name')} about {round(g)} g")
    send(wa_id, format_food(j))


def lookup_food(wa_id, name, send):
    send(wa_id, f"Looking up *{name[:60]}*...")
    prompt = ("Give detailed nutrition for this food or dish: \"" + name[:100] + "\" for a typical single serving. "
              "Set is_food false only if it is clearly not edible. " + SCHEMA)
    j = gemini_json([{"text": prompt}])
    if not j.get("is_food", True):
        send(wa_id, "I could not find that as a food. Try another name or send a photo.")
        return
    g = max(5.0, min(1000000.0, num(j, "serving_grams", 100.0)))
    last_result[wa_id] = (j, g)
    remember(wa_id, "user", name)
    remember(wa_id, "bot", f"Showed {j.get('name')} for a typical {round(g)} g serving")
    send(wa_id, format_food(j))


def recalc(wa_id, grams, send):
    j, _ = last_result[wa_id]
    grams = max(1.0, min(1000000.0, float(grams)))
    last_result[wa_id] = (j, grams)
    remember(wa_id, "user", f"portion {round(grams)} g")
    send(wa_id, format_food(j, grams))


def converse(wa_id, t, send):
    """Free conversation: one model call decides whether it is a new food, a portion, or a question."""
    cur = last_result.get(wa_id)
    ctx = ""
    if cur:
        j, g = cur
        keys = ("calories", "protein", "carbs", "sugar", "fat", "saturated_fat", "fiber", "sodium_mg", "potassium_mg")
        ctx = ("Current food: " + str(j.get("name")) + ". Nutrition per 100 g: " +
               json.dumps({k: j.get(k) for k in keys}) + f". Current portion: {round(g)} g. ")
    hist = "\n".join(f"{r}: {x}" for r, x in turns.get(wa_id, [])[-8:])
    prompt = (
        "You are FreshPlate AI, a friendly nutrition assistant chatting on WhatsApp. " + ctx +
        "\nRecent conversation:\n" + hist + "\nUser message: \"" + t[:500] + "\"\n"
        "Decide what the user wants and reply with ONLY JSON: "
        '{"action": "new_food"|"portion"|"answer", "food": string, "grams": number, "answer": string}. '
        "new_food: the user names a different food, dish or drink to look up (put its name in food). "
        "portion: the user says how much they ate or will eat of the current food (for example '2 plates', 'half of it', "
        "'a small bowl', '3 pieces'); put the TOTAL grams for the current food in grams, estimated from typical sizes "
        "(multiply the current portion if needed). "
        "answer: anything else (questions about the food, calories, protein, diets, swaps, recipes, whether it suits a goal). "
        "Write a clear, specific, helpful answer in answer using WhatsApp formatting (*bold*, short lines, at most 150 words), "
        "use the nutrition data above when relevant, and end with one short follow-up question."
    )
    j = gemini_json([{"text": prompt}])
    action = str(j.get("action", "")).lower()
    if action == "portion" and cur and num(j, "grams") > 0:
        recalc(wa_id, num(j, "grams"), send)
        return
    if action == "answer" and str(j.get("answer", "")).strip():
        ans = str(j["answer"]).strip()
        remember(wa_id, "user", t)
        remember(wa_id, "bot", ans)
        send(wa_id, ans[:3500])
        return
    lookup_food(wa_id, str(j.get("food") or t).strip(), send)


def handle_text(wa_id, text, send=None):
    send = send or wa_send
    t = text.strip()
    m = WEIGHT_RE.fullmatch(t.lower())
    if m and wa_id in last_result:
        unit = (m.group(2) or "g").lower()
        grams = float(m.group(1)) * UNIT_G.get(unit, 1.0)
        recalc(wa_id, grams, send)
        return
    if t.lower() in ("hi", "hello", "hey", "help", "start", "menu", "?"):
        send(wa_id, HELP)
        return
    if wa_id in last_result or len(t.split()) > 6:
        converse(wa_id, t, send)
    else:
        lookup_food(wa_id, t, send)


def process_message(msg, send=None, fetch=None):
    send = send or wa_send
    wa_id = msg.get("from", "")
    try:
        kind = msg.get("type")
        if kind == "image":
            handle_image(wa_id, msg["image"]["id"], send, fetch)
        elif kind == "text":
            handle_text(wa_id, msg["text"]["body"], send)
        else:
            send(wa_id, HELP)
    except Exception as e:  # never leave the user without an answer
        print("error:", repr(e))
        send(wa_id, "Sorry, something went wrong: " + str(e)[:200])


# --------------------------------------------------------------------------- Twilio WhatsApp sandbox (no Meta developer account needed)
def twilio_send(to, text):
    """`to` looks like whatsapp:+447123456789"""
    if not (TWILIO_SID and TWILIO_TOKEN):
        print("[no Twilio credentials] would send to", to, ":", text[:80])
        return
    r = requests.post(f"https://api.twilio.com/2010-04-01/Accounts/{TWILIO_SID}/Messages.json",
                      auth=(TWILIO_SID, TWILIO_TOKEN), timeout=15,
                      data={"From": TWILIO_FROM, "To": to, "Body": text[:1500]})
    if r.status_code >= 300:
        print("Twilio send failed:", r.status_code, r.text[:300])


def twilio_fetch(url):
    r = requests.get(url, auth=(TWILIO_SID, TWILIO_TOKEN), timeout=30)
    r.raise_for_status()
    return r.content, r.headers.get("Content-Type", "image/jpeg").split(";")[0]


def twilio_signature_ok(url, form, header):
    """Twilio signs: URL + each POST field (sorted by name) as name+value, HMAC-SHA1 with the auth token, base64."""
    import base64
    if not TWILIO_TOKEN or not PUBLIC_URL:
        return True  # check is optional
    data = url + "".join(k + form[k] for k in sorted(form))
    want = base64.b64encode(hmac.new(TWILIO_TOKEN.encode(), data.encode(), hashlib.sha1).digest()).decode()
    return hmac.compare_digest(want, header or "")


# --------------------------------------------------------------------------- web endpoints
@app.get("/")
def index():
    return "FreshPlate WhatsApp bot is running."


@app.get("/webhook")
def verify():
    if request.args.get("hub.mode") == "subscribe" and VERIFY_TOKEN and \
            request.args.get("hub.verify_token") == VERIFY_TOKEN:
        return request.args.get("hub.challenge", ""), 200
    abort(403)


def signature_ok(raw, header):
    if not APP_SECRET:
        return True
    want = "sha256=" + hmac.new(APP_SECRET.encode(), raw, hashlib.sha256).hexdigest()
    return hmac.compare_digest(want, header or "")


@app.post("/webhook")
def incoming():
    raw = request.get_data()
    if not signature_ok(raw, request.headers.get("X-Hub-Signature-256")):
        abort(403)
    data = request.get_json(silent=True) or {}
    for entry in data.get("entry", []):
        for change in entry.get("changes", []):
            for msg in change.get("value", {}).get("messages", []) or []:
                # Answer Meta immediately (it retries slow webhooks); do the AI work in a thread.
                threading.Thread(target=process_message, args=(msg,), daemon=True).start()
    return "ok", 200


@app.post("/twilio")
def twilio_incoming():
    form = request.form.to_dict()
    url = (PUBLIC_URL.rstrip("/") + "/twilio") if PUBLIC_URL else request.url
    if not twilio_signature_ok(url, form, request.headers.get("X-Twilio-Signature")):
        abort(403)
    sender = form.get("From", "")
    if int(form.get("NumMedia", "0") or 0) > 0 and form.get("MediaContentType0", "").startswith("image/"):
        msg = {"from": sender, "type": "image", "image": {"id": form.get("MediaUrl0", "")}}
    else:
        msg = {"from": sender, "type": "text", "text": {"body": form.get("Body", "")}}
    threading.Thread(target=process_message, args=(msg, twilio_send, twilio_fetch), daemon=True).start()
    return "<Response></Response>", 200, {"Content-Type": "text/xml"}  # empty TwiML: we reply through the REST API


# --------------------------------------------------------------------------- browser demo (WhatsApp-style chat page)
DEMO_HTML = """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>FreshPlate bot demo</title><style>
body{margin:0;font-family:system-ui,sans-serif;background:#d9d4cc;display:flex;justify-content:center}
#app{width:100%;max-width:520px;height:100vh;display:flex;flex-direction:column;background:#efeae2}
header{background:#075e54;color:#fff;padding:12px 16px;font-weight:600}
header small{display:block;font-weight:400;opacity:.8;font-size:12px}
#log{flex:1;overflow:auto;padding:12px;display:flex;flex-direction:column;gap:8px}
.m{max-width:85%;padding:8px 10px;border-radius:8px;white-space:pre-wrap;line-height:1.35;font-size:14.5px;box-shadow:0 1px 1px #0002}
.me{align-self:flex-end;background:#d9fdd3}.bot{align-self:flex-start;background:#fff}
.m img{max-width:220px;border-radius:6px;display:block}
form{display:flex;gap:8px;padding:8px;background:#f0f2f5;align-items:center}
input[type=text]{flex:1;padding:10px 12px;border:0;border-radius:20px;font-size:15px}
button,label{background:#075e54;color:#fff;border:0;border-radius:50%;width:42px;height:42px;display:flex;align-items:center;justify-content:center;cursor:pointer;font-size:18px}
</style></head><body><div id="app"><header>FreshPlate AI bot<small>Browser demo of the WhatsApp bot (same server code). Estimates only, not medical advice.</small></header>
<div id="log"></div>
<form id="f"><label title="Send a photo">&#128247;<input id="file" type="file" accept="image/*" hidden></label>
<input id="t" type="text" placeholder="Type a food, 'hi', or a weight like 250 g" autocomplete="off"><button>&#10148;</button></form></div>
<script>
const log=document.getElementById('log'),t=document.getElementById('t'),file=document.getElementById('file');
const uid=(localStorage.fp_uid=localStorage.fp_uid||Math.random().toString(36).slice(2));
function esc(x){return x.replace(/&/g,'&amp;').replace(/</g,'&lt;')}
function add(cls,html){const d=document.createElement('div');d.className='m '+cls;d.innerHTML=html;log.appendChild(d);log.scrollTop=log.scrollHeight;return d}
function fmt(x){return esc(x).replace(/\\*([^*\\n]+)\\*/g,'<b>$1</b>').replace(/_([^_\\n]+)_/g,'<i>$1</i>')}
async function send(fd,mine){add('me',mine);const w=add('bot','...');
 try{const r=await fetch('/demo/send',{method:'POST',body:fd});const j=await r.json();w.remove();(j.replies||['(no reply)']).forEach(x=>add('bot',fmt(x)))}
 catch(e){w.textContent='Could not reach the bot: '+e}}
document.getElementById('f').onsubmit=e=>{e.preventDefault();const v=t.value.trim();if(!v)return;t.value='';
 const fd=new FormData();fd.append('uid',uid);fd.append('text',v);send(fd,esc(v))};
file.onchange=()=>{const f=file.files[0];if(!f)return;const fd=new FormData();fd.append('uid',uid);fd.append('image',f);
 send(fd,'<img src="'+URL.createObjectURL(f)+'">');file.value=''};
add('bot','Hi! Send a meal photo (camera button) or type a food name. After a result you can reply with a weight like <b>250 g</b>.');
</script></body></html>"""


@app.get("/demo")
def demo_page():
    return DEMO_HTML


@app.post("/demo/send")
def demo_send():
    from flask import jsonify
    uid = "demo-" + re.sub(r"[^a-zA-Z0-9]", "", request.form.get("uid", "x"))[:20]
    replies = []

    def collect(_to, text):
        replies.append(text)

    try:
        f = request.files.get("image")
        if f:
            data = f.read()
            mime = f.mimetype or "image/jpeg"
            handle_image(uid, "demo", send=collect, fetch=lambda _id: (data, mime))
        else:
            handle_text(uid, request.form.get("text", ""), send=collect)
    except Exception as e:  # keep the demo alive and show the reason
        replies.append("Sorry, something went wrong: " + str(e)[:200])
    return jsonify(replies=replies)


def _key_report():
    k = GEMINI_KEY
    if not k:
        return "GEMINI_API_KEY: NOT SET"
    shape = "looks OK" if (k.startswith("AIza") and 35 <= len(k) <= 45) else "does NOT look like a Google key (should start with AIza and be about 39 characters)"
    return f"GEMINI_API_KEY: {k[:4]}...{k[-2:]} ({len(k)} characters) - {shape}"


if __name__ == "__main__":
    print(_key_report())
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", "8000")))
