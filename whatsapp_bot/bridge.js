// Links a real WhatsApp account to the FreshPlate bot (app.py must be running on BOT_URL).
// Scan the QR code once (WhatsApp > Linked devices > Link a device). After that, anyone who
// messages this WhatsApp number gets a reply from the bot: send a meal photo, a food name, or "250 g".
const { Client, LocalAuth } = require('whatsapp-web.js');
const qrcode = require('qrcode-terminal');

const BOT_URL = process.env.BOT_URL || 'http://127.0.0.1:8000';
// Your own "message yourself" chat id (new WhatsApp 'lid' format). Taken from the [msg] log line: chat=... ; set env SELF_LID to change.
const SELF_LIDS = (process.env.SELF_LID || '115290461483115@lid').split(',').map((x) => x.trim());
const REPLY_TO_SELF_ONLY = process.env.SELF_ONLY === '1'; // 1 = only answer messages you send to yourself

// Use a browser already installed on this PC (Chrome or Edge) so nothing has to be downloaded.
const fs = require('fs');
function findBrowser() {
  // Prefer puppeteer's own Chrome (a separate copy). Launching your everyday Chrome can hand over to the already-open
  // Chrome and fail with "browser is already running". Set USE_SYSTEM_CHROME=1 to skip this.
  if (process.env.USE_SYSTEM_CHROME !== '1') {
    try {
      const own = require('puppeteer').executablePath();
      if (own && fs.existsSync(own)) return own;
    } catch (e) { /* not installed: fall back to the browsers below */ }
  }
  const c = [
    process.env.PUPPETEER_EXECUTABLE_PATH,
    'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
    (process.env.LOCALAPPDATA || '') + '\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
    '/usr/bin/google-chrome', '/usr/bin/chromium', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
  ];
  return c.find((p) => p && fs.existsSync(p));
}
const browserPath = findBrowser();
console.log(browserPath ? 'Using browser: ' + browserPath : 'No installed Chrome/Edge found; using puppeteer download.');

// A crashed Chrome leaves lock files behind, which puppeteer reports as "browser is already running". Remove them.
try {
  const path = require('path');
  for (const dir of ['.wa_session/session', '.session/session']) {
    for (const f of ['lockfile', 'SingletonLock', 'SingletonCookie', 'SingletonSocket', 'DevToolsActivePort']) {
      try { fs.rmSync(path.join(__dirname, dir, f), { force: true }); } catch (e) { /* ignore */ }
      try { fs.rmSync(path.join(process.cwd(), dir, f), { force: true }); } catch (e) { /* ignore */ }
    }
  }
} catch (e) { /* ignore */ }

const client = new Client({
  authStrategy: new LocalAuth({ dataPath: './.wa_session' }),
  authTimeoutMs: 180000,          // WhatsApp Web can take a while to load the first time
  qrMaxRetries: 10,
  puppeteer: { headless: true, executablePath: browserPath, dumpio: process.env.FP_DEBUG === '1', args: ['--no-sandbox', '--disable-setuid-sandbox'] },
});

client.on('qr', (qr) => {
  console.log('\nScan this QR code with WhatsApp on the phone: Settings > Linked devices > Link a device\n');
  qrcode.generate(qr, { small: true });
});
client.on('authenticated', () => console.log('Authenticated.'));
client.on('disconnected', (reason) => {
  console.error('\nWhatsApp disconnected: ' + reason);
  console.error('If this says LOGOUT, the link was removed (from the phone or by WhatsApp). Close this window, delete the .wa_session folder, and start again to scan a new QR code.');
});
process.on('unhandledRejection', (e) => {
  console.error('\n[warning] ' + (e && e.message ? e.message : e));
  if (String(e && e.message).includes('EBUSY')) {
    console.error('Windows could not delete a locked file. Close this window, make sure no leftover Chrome is running, delete the .wa_session folder, and start again.');
  }
});
client.on('auth_failure', (m) => console.error('Auth failure:', m));
client.on('ready', () => console.log('FreshPlate WhatsApp bridge is READY. Send a meal photo or a food name to this number.'));

async function askBot(uid, text, media) {
  const fd = new FormData();
  fd.append('uid', uid);
  if (media) {
    const buf = Buffer.from(media.data, 'base64');
    fd.append('image', new Blob([buf], { type: media.mimetype }), 'meal.jpg');
  } else {
    fd.append('text', text);
  }
  const res = await fetch(BOT_URL + '/demo/send', { method: 'POST', body: fd });
  if (!res.ok) throw new Error('Bot server answered HTTP ' + res.status);
  return (await res.json()).replies || [];
}

client.on('message_create', async (msg) => {
  try {
    const chat = await msg.getChat();
    const me = client.info && client.info.wid ? client.info.wid._serialized : '';
    const meUser = client.info && client.info.wid ? client.info.wid.user : '';
    console.log('[msg]', JSON.stringify({ from: msg.from, to: msg.to, fromMe: msg.fromMe, chat: chat.id._serialized,
      group: chat.isGroup, hasMedia: msg.hasMedia, type: msg.type, body: (msg.body || '').slice(0, 30) }));
    if (chat.isGroup || msg.from === 'status@broadcast') return;
    // "Message yourself" chat: the chat id is my own number (or my own linked id), or from == to.
    let contactIsMe = false;
    try { const ct = await chat.getContact(); contactIsMe = !!ct.isMe; } catch (e) { /* ignore */ }
    const isSelfChat = msg.fromMe && (SELF_LIDS.includes(chat.id._serialized) || contactIsMe || msg.to === msg.from || chat.id._serialized === me ||
                       (chat.id.user && chat.id.user === meUser) || msg.to === me);
    console.log('[self-chat?]', isSelfChat);
    if (msg.fromMe && !isSelfChat) return;                           // ignore my own messages to other people
    if (REPLY_TO_SELF_ONLY && !isSelfChat) return;
    if (msg.fromMe && msg.body && msg.body.startsWith('​')) return; // our own replies carry an invisible mark
    const uid = (chat.id.user || chat.id._serialized).replace(/\D/g, '');
    let replies;
    if (msg.hasMedia) {
      const media = await msg.downloadMedia();
      if (!media || !media.mimetype.startsWith('image/')) { await chat.sendMessage('​Please send a photo or type a food name.'); return; }
      await chat.sendStateTyping();
      replies = await askBot(uid, '', media);
    } else if (msg.body && msg.body.trim()) {
      await chat.sendStateTyping();
      replies = await askBot(uid, msg.body, null);
    } else return;
    for (const r of replies) await chat.sendMessage('​' + r);   // zero-width mark = our reply
  } catch (e) {
    console.error('Error:', e.message);
  }
});

client.initialize().catch((e) => {
  console.error('\nThe bridge could not start: ' + e.message);
  console.error('Checks: 1) can you open https://web.whatsapp.com in Chrome?  2) run: npm ls whatsapp-web.js  3) run: npm install whatsapp-web.js@latest');
  process.exit(1);
});
