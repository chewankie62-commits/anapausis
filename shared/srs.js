/* Verse memorization — spaced repetition (SM-2 lite).
 * A verse starts at interval 1 day; each correct recall doubles through
 * 1 → 3 → 7 → 16 → 35 → 70; a miss resets to 1. All state stays on device. */
(function (root, factory) {
  var api = factory();
  if (typeof module === 'object' && module.exports) module.exports = api;
  if (typeof window !== 'undefined') window.SelahSRS = api;
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  var INTERVALS = [1, 3, 7, 16, 35, 70];

  function todayKey(date) {
    var d = date || new Date();
    return [d.getFullYear(), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')].join('-');
  }

  function emptySchedule() { return { box: 0, due: todayKey(), streak: 0, lapses: 0 }; }

  /* state: { verseRef: { box, due, streak, lapses } } — mutated copy returned */
  function review(state, verseRef, remembered, date) {
    var s = state[verseRef] || emptySchedule();
    var days = INTERVALS[Math.min(s.box, INTERVALS.length - 1)];
    if (remembered) {
      s.box = Math.min(s.box + 1, INTERVALS.length);
      s.streak += 1;
      days = INTERVALS[Math.min(s.box, INTERVALS.length - 1) - 1] || 1;
    } else {
      if (s.box > 0) s.lapses += 1;
      s.box = 0;
      s.streak = 0;
      days = 1;
    }
    var due = new Date((date || new Date()).getTime() + days * 86400000);
    s.due = todayKey(due);
    var next = Object.assign({}, state);
    next[verseRef] = s;
    return next;
  }

  function dueToday(state, date) {
    var today = todayKey(date);
    return Object.keys(state || {}).filter(function (ref) {
      return !state[ref].due || state[ref].due <= today;
    });
  }

  function masteryOf(state, verseRef) {
    var s = (state || {})[verseRef];
    if (!s) return 0;
    return Math.min(100, Math.round(100 * (s.box) / INTERVALS.length));
  }

  return {
    INTERVALS: INTERVALS,
    todayKey: todayKey,
    emptySchedule: emptySchedule,
    review: review,
    dueToday: dueToday,
    masteryOf: masteryOf
  };
});
