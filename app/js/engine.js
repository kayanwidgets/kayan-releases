/* محرّك الحفظ والمراجعة — تخزين محلي + جدولة تكرار متباعد
   كل بطاقة = آية واحدة. المستويات 0..6 والفاصل الزمني بالأيام. */
window.Engine = (function () {
  const KEY = 'qm.v1';
  const DAY = 86400000;
  const MIN10 = 600000;
  const IVL = [0, 1, 3, 7, 14, 30, 60]; // أيام لكل مستوى
  const GRADE = { again: 0, hard: 1, good: 2 };

  function todayKey(d) {
    const t = d ? new Date(d) : new Date();
    return t.getFullYear() + '-' + String(t.getMonth() + 1).padStart(2, '0') + '-' + String(t.getDate()).padStart(2, '0');
  }

  function blank() {
    return {
      v: 1,
      cards: {},
      days: {},
      settings: { dailyNew: 5, goalMin: 20, reciter: 'husary', theme: 'dark', name: '',
        dnd: { enabled: false, from: '22:30', to: '06:30' } }
    };
  }

  let state = null;

  function load() {
    if (state) return state;
    try {
      const raw = localStorage.getItem(KEY);
      state = raw ? JSON.parse(raw) : blank();
    } catch (e) {
      state = blank();
    }
    if (!state.cards) state.cards = {};
    if (!state.days) state.days = {};
    if (!state.settings) state.settings = blank().settings;
    if (!state.settings.dnd) state.settings.dnd = blank().settings.dnd;
    if (!state.settings.reciter || !(window.AUDIO && AUDIO.reciters[state.settings.reciter]))
      state.settings.reciter = (window.AUDIO && AUDIO.default) || 'husary';
    if (typeof state.settings.name !== 'string') state.settings.name = '';
    seed();
    return state;
  }

  function save() {
    try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) {}
  }

  /* كل آية في بيانات المصحف تبدأ بطاقة جديدة إن لم تكن موجودة */
  function seed() {
    const verses = window.QURAN_BAQARAH || [];
    const now = Date.now();
    verses.forEach(v => {
      const k = '2:' + v.n;
      if (!state.cards[k]) {
        state.cards[k] = { s: 2, a: +v.n, lv: 0, due: now, reps: 0, lapses: 0, last: 0 };
      }
    });
  }

  function cards() { load(); return state.cards; }

  /* بذور بطاقات سورة كاملة عند فتحها (مش كل المصحف مرة واحدة) */
  function seedSurah(s, ayahs) {
    load();
    let added = 0;
    (ayahs || []).forEach(a => {
      const k = s + ':' + a.n;
      if (!state.cards[k]) {
        state.cards[k] = { s: s, a: +a.n, g: a.g, lv: 0, due: Date.now(), reps: 0, lapses: 0, last: 0 };
        added++;
      }
    });
    if (added) save();
    return added;
  }

  function dueList(now) {
    const t = now || Date.now();
    return Object.keys(cards())
      .map(k => cards()[k])
      .filter(c => c.due <= t)
      .sort((a, b) => a.due - b.due);
  }

  /* تدرّج: أعد = رجوع مستوى، صعب = نصف الفاصل، جيد = مستوى أعلى */
  function grade(key, g) {
    load();
    const c = state.cards[key];
    if (!c) return null;
    const now = Date.now();
    const dk = todayKey();
    const day = state.days[dk] || (state.days[dk] = { new: 0, rev: 0, sec: 0 });
    c.reps++;
    c.last = now;
    if (g === 'again') {
      c.lapses++;
      c.lv = Math.max(0, c.lv - 1);
      c.due = now + MIN10;
      day.rev++;
    } else if (g === 'hard') {
      c.due = now + Math.max(1, IVL[c.lv]) * 0.5 * DAY;
      day.rev++;
    } else {
      if (c.reps === 1) day.new++;
      c.lv = Math.min(6, c.lv + 1);
      c.due = now + IVL[c.lv] * DAY;
      day.rev++;
    }
    save();
    return c;
  }

  function today() {
    load();
    return state.days[todayKey()] || { new: 0, rev: 0, sec: 0 };
  }

  function streak() {
    load();
    let n = 0;
    for (let i = 0; i < 400; i++) {
      const d = state.days[todayKey(Date.now() - i * DAY)];
      if (d && (d.new + d.rev) > 0) n++;
      else if (i > 0) break;
    }
    return n;
  }

  function masteredPct() {
    const list = Object.values(cards());
    if (!list.length) return 0;
    const m = list.filter(c => c.lv >= 4).length;
    return Math.round((m / list.length) * 100);
  }

  function minutes() {
    load();
    let sec = 0;
    Object.values(state.days).forEach(d => { sec += d.sec || 0; });
    return Math.round(sec / 60);
  }

  function sessions() {
    load();
    let n = 0;
    Object.values(state.days).forEach(d => { if ((d.new + d.rev) > 0) n++; });
    return n;
  }

  function addSeconds(s) {
    load();
    const dk = todayKey();
    const day = state.days[dk] || (state.days[dk] = { new: 0, rev: 0, sec: 0 });
    day.sec += s;
    save();
  }

  function settings() { load(); return state.settings; }
  function setSetting(k, v) { load(); state.settings[k] = v; save(); }

  /* القيم اللي الشاشات بتحطها؛ في وضع العرض الثابت تفضل أرقام الموك */
  function live() {
    load();
    const t = today();
    const goal = state.settings.dailyNew || 5;
    const pct = Math.min(100, Math.round(((t.new + t.rev) / Math.max(1, goal)) * 100));
    return {
      home: { pct, wird: (t.new + t.rev) + ' آية اليوم' },
      stats: { pct: masteredPct(), total: minutes() + ' دقيقة' },
      achievement: { sessions: sessions(), minutes: minutes(), days: streak() },
      review: { due: dueList().length }
    };
  }


  /* ── تصدير واستيراد تقدم الحفظ ── */
  function exportJSON() {
    load();
    return JSON.stringify({
      app: 'quran-memorize', v: 1,
      exportedAt: new Date().toISOString(),
      state: { cards: state.cards, days: state.days, settings: state.settings }
    });
  }

  function importJSON(txt) {
    let d;
    try { d = JSON.parse(txt); } catch (e) { return { ok: false, err: 'الملف مش JSON صالح' }; }
    const s = d && d.state ? d.state : d;
    if (!s || typeof s !== 'object' || !s.cards || typeof s.cards !== 'object')
      return { ok: false, err: 'الملف مش نسخة تقدم من التطبيق' };
    const keys = Object.keys(s.cards);
    if (!keys.length) return { ok: false, err: 'الملف مفيهوش أي بطاقة' };
    const bad = keys.filter(k => !/^\d{1,3}:\d{1,3}$/.test(k));
    if (bad.length) return { ok: false, err: 'فيه ' + bad.length + ' بطاقة بصيغة غير معروفة' };
    load();
    let added = 0, updated = 0;
    keys.forEach(k => {
      const inc = s.cards[k], cur = state.cards[k];
      if (!cur) { state.cards[k] = inc; added++; }
      else if ((inc.last || 0) > (cur.last || 0)) { state.cards[k] = inc; updated++; }
    });
    if (s.days) Object.keys(s.days).forEach(dk => { if (!state.days[dk]) state.days[dk] = s.days[dk]; });
    if (s.settings) state.settings = Object.assign(state.settings, s.settings);
    save();
    return { ok: true, added: added, updated: updated, total: Object.keys(state.cards).length };
  }

  function reset() { state = blank(); seed(); save(); }

  return {
    load, save, cards, seedSurah, dueList, grade, today, streak, masteredPct,
    minutes, sessions, addSeconds, settings, setSetting, live, reset, todayKey,
    exportJSON, importJSON
  };
})();
