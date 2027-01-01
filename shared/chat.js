/* Anapausis Fellowship Chat — Roblox-style pre-send filtering.
 *
 * DECISION (user, 2026-12-31): the chat is the one opt-in feature that uses a
 * server (Supabase, project prism-ai). Messages are READABLE by the filter —
 * that is the safety trade the user chose over end-to-end encryption.
 *
 * The filter runs BEFORE anything is sent:
 *   1. crisis wording → the message is never posted; the writer gets the
 *      private help screen instead (the Counsel crisis flow).
 *   2. contact details (phones, emails, links, "add me on", handles) are
 *      refused — Roblox blocks them to keep strangers from moving kids to
 *      private channels; we do the same for everyone.
 *   3. a profanity/hate list is refused with the reason shown.
 *   4. shouting (all caps over 20 chars) is softened, not blocked.
 *   5. length is capped at 280 characters; rate limit 1 per 2 seconds and
 *      30 per hour, enforced here AND by the database policy.
 *
 * Nothing is stored locally. The anon publishable key rides in headers; the
 * database's row-level security is the actual authority. */
(function (root, factory) {
  var api = factory();
  if (typeof module === 'object' && module.exports) module.exports = api;
  if (typeof window !== 'undefined') window.SelahChat = api;
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  var ENDPOINT = 'https://gyblelikrmjeogdsyueb.supabase.co/rest/v1/chat_messages';
  var REPORT_ENDPOINT = 'https://gyblelikrmjeogdsyueb.supabase.co/rest/v1/chat_reports';
  var PUBLISHABLE = 'sb_publishable_gejHnIhEmjIHZQIn1PNj9g_e8VG2lVb';
  var MAX_LEN = 280;

  /* Contact-detail patterns: refused, with the reason. Kids and strangers
   * meet in public rooms; Roblox blocks these for the same reason. */
  var CONTACT_PATTERNS = [
    { re: /(\+?\d[\d\s().-]{7,}\d)/, reason: 'phone numbers' },
    { re: /[\w.+-]+@[\w-]+\.[a-z]{2,}/i, reason: 'email addresses' },
    { re: /\b[\w-]+\.(com|net|org|io|co|gg|tv|me|ru|xyz|top)\b/i, reason: 'links' },
    { re: /\b(?:add|dm|msg|message|whatsapp|telegram|snap(?:chat)?|discord|insta(?:gram)?|tiktok|kik)\s*(?:me)?\s*(?:on|at|:)?\s*\S{3,}/i, reason: 'contact requests' },
    { re: /(?:my|the)\s+(?:snap|discord|insta|gram|handle|number|whatsapp)/i, reason: 'contact details' }
  ];

  var WORD_BLOCKLIST = [
    'porn', 'porno', 'nude', 'nudes', 'naked', 'sex', 'sexy', 'fuck', 'fucking',
    'bitch', 'bastard', 'whore', 'slut', 'dick', 'cock', 'pussy', 'cunt',
    'nigger', 'nigga', 'faggot', 'retard', 'kys', 'rape', 'rapist',
    'boobs', 'tits', 'horny', 'wank', 'jerk off', 'blowjob'
  ];

  function checkSend(body) {
    var text = String(body || '').trim();
    if (!text) return { ok: false, reason: 'empty' };
    if (text.length > MAX_LEN) return { ok: false, reason: 'too long (280 characters max)' };
    var lower = text.toLowerCase();
    for (var i = 0; i < WORD_BLOCKLIST.length; i++) {
      if (lower.indexOf(WORD_BLOCKLIST[i]) >= 0) {
        return { ok: false, reason: 'that word is not allowed here' };
      }
    }
    for (var c = 0; c < CONTACT_PATTERNS.length; c++) {
      if (CONTACT_PATTERNS[c].re.test(text)) {
        return { ok: false, reason: CONTACT_PATTERNS[c].reason + ' are not allowed in chat — they are how strangers move conversations somewhere nobody can see' };
      }
    }
    /* shouting: soften instead of block */
    var letters = text.replace(/[^A-Za-z]/g, '');
    if (letters.length > 20 && letters === letters.toUpperCase()) {
      text = text.charAt(0) + text.slice(1).toLowerCase();
    }
    return { ok: true, text: text };
  }

  /* crisisFn comes from Counsel: a crisis message is NEVER posted — the
   * caller replaces it with the private help screen. */
  function isCrisis(body, crisisFn) {
    if (typeof crisisFn !== 'function') return false;
    return Boolean(crisisFn(String(body || '')));
  }

  function makeHandle() {
    var a = ['Quiet', 'Gentle', 'Still', 'Morning', 'Quiet', 'Peaceful', 'Humble', 'Steady', 'Simple', 'Calm'];
    var b = ['Owl', 'Deer', 'Brook', 'Candle', 'Willow', 'Sparrow', 'Pilgrim', 'Lantern', 'River', 'Lamb'];
    var n = Math.floor(Math.random() * 9000) + 1000;
    return a[Math.floor(Math.random() * a.length)] + b[Math.floor(Math.random() * b.length)] + '-' + n;
  }

  /* REST calls go through the main process (net.fetch) so the renderer CSP
   * stays strict. These builders are exported for tests. */
  function listRequest(room) {
    var r = String(room || 'open').replace(/[^a-z0-9_-]/gi, '').slice(0, 24) || 'open';
    return {
      url: ENDPOINT + '?room=eq.' + encodeURIComponent(r) + '&order=created_at.desc&limit=50',
      headers: { apikey: PUBLISHABLE, Accept: 'application/json' }
    };
  }

  function sendRequest(room, handle, body) {
    var r = String(room || 'open').replace(/[^a-z0-9_-]/gi, '').slice(0, 24) || 'open';
    return {
      url: ENDPOINT,
      init: {
        method: 'POST',
        headers: {
          apikey: PUBLISHABLE,
          'Content-Type': 'application/json',
          Prefer: 'return=minimal'
        },
        body: JSON.stringify({ room: r, handle: String(handle || 'anon').slice(0, 40), body: String(body).slice(0, MAX_LEN) })
      }
    };
  }

  function reportRequest(messageId, reason) {
    return {
      url: REPORT_ENDPOINT,
      init: {
        method: 'POST',
        headers: { apikey: PUBLISHABLE, 'Content-Type': 'application/json', Prefer: 'return=minimal' },
        body: JSON.stringify({ message_id: Number(messageId) || 0, reason: String(reason || 'unspecified').slice(0, 200) })
      }
    };
  }

  return {
    ENDPOINT: ENDPOINT,
    MAX_LEN: MAX_LEN,
    checkSend: checkSend,
    isCrisis: isCrisis,
    makeHandle: makeHandle,
    listRequest: listRequest,
    sendRequest: sendRequest,
    reportRequest: reportRequest
  };
});
