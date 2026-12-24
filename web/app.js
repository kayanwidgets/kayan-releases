'use strict';
/* الأحاديث الصحيحة — نسخة الويب (PWA) بشكل تطبيق الأندرويد.
   كل المحتوى محلي: لا شبكة بعد أول تحميل. */

const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.prototype.slice.call(r.querySelectorAll(s));
const view = $('#view');

const state = {
  data: {},            // bukhari | muslim -> {list, byId, kitabs}
  sharh: {},           // bukhari | muslim -> {id: {k,s,r}}
  favs: JSON.parse(localStorage.getItem('favs') || '[]'),
  theme: new URLSearchParams(location.search).get('theme') || localStorage.getItem('theme') || 'light',
  tasbih: JSON.parse(localStorage.getItem('tasbih') || '{"count":0,"target":33,"total":0}'),
  query: '',
  filter: 'all',
};

// what the commentary covers, when it is not the matn itself
function sharhNote(s) {
  if (!s) return '';
  if (s.sc === 'isnad') return SCOPE_NOTE.isnad;
  if (s.k === 'abridged') return SCOPE_NOTE.abridged;
  if (s.k === 'bab') return SCOPE_NOTE.bab;
  return '';
}

const SCOPE_NOTE = {
  isnad: 'هذا الكلام للنووي على إسناد الحديث ورجاله، لا على لفظ متنه.',
  bab: 'شرح النووي على الباب الذي ورد فيه هذا الحديث.',
  abridged: 'شرح النووي على الحديث الذي تختصره هذه الرواية.'
};

const AR = '٠١٢٣٤٥٦٧٨٩';
/* إصدار الويب — يتغيّر مع كل دفعة تصل للموقع */
const WEB_VERSION = '٠٫٧٫١٣';
const ar = n => String(n).replace(/[0-9]/g, d => AR[+d]);
const esc = s => String(s == null ? '' : s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));

function norm(s) {
  return (s || '')
    .replace(/[\u064B-\u065F\u0670\u0640]/g, '')
    .replace(/[أإآٱ]/g, 'ا').replace(/ة/g, 'ه').replace(/[ىئ]/g, 'ي').replace(/ؤ/g, 'و')
    .replace(/[٠-٩]/g, d => String(d.charCodeAt(0) - 0x660))
    .replace(/\s+/g, ' ')
    .trim();
}

const coll = id => (id.startsWith('bukhari') ? 'صحيح البخاري' : 'صحيح مسلم');
const numLabel = h => (h.n == null ? 'بلا رقم مطبوع' : 'رقم الحديث ' + ar(h.n));
const MARK = ['i3_scroll', 'i3_bookmark', 'i3_misbaha', 'i3_lantern'];
function markFor(id) {
  let h = 0;
  for (let i = 0; i < id.length; i++) h = (h * 31 + id.charCodeAt(i)) | 0;
  return MARK[Math.abs(h) % MARK.length];
}

async function loadBook(c) {
  if (state.data[c]) return state.data[c];
  const [rows, sharh] = await Promise.all([
    fetch(`data/${c}.json`).then(r => r.json()),
    fetch(`data/sharh_${c}.json`).then(r => r.json()),
  ]);
  const byId = new Map(), kitabs = new Map();
  for (const h of rows) {
    if (typeof h.nr === 'string' && h.nr.trim().startsWith('[')) {
      try { h.nr = JSON.parse(h.nr).map(x => x.name).filter(Boolean).join(' ← '); }
      catch { h.nr = ''; }
    }
    h.q = norm(h.t + ' ' + (h.nr || '') + ' ' + (h.n || ''));
    byId.set(h.i, h);
    if (!kitabs.has(h.k)) kitabs.set(h.k, { n: h.k, t: h.kt, items: [] });
    kitabs.get(h.k).items.push(h);
  }
  state.data[c] = { list: rows, byId, kitabs: [...kitabs.values()] };
  state.sharh[c] = sharh;
  return state.data[c];
}

function toast(msg) {
  const t = $('#toast'); t.textContent = msg; t.hidden = false;
  clearTimeout(toast._t); toast._t = setTimeout(() => { t.hidden = true; }, 1800);
}

function applyTheme() {
  const sysDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  const t = state.theme === 'dark' ? 'dark' : state.theme === 'light' ? 'light' : (sysDark ? 'dark' : 'light');
  document.documentElement.dataset.theme = t;
}
function setTheme(t) { state.theme = t; localStorage.setItem('theme', t); applyTheme(); }

function saveFavs() { localStorage.setItem('favs', JSON.stringify(state.favs)); }

/* شريط علوي مثل Bars.top */
function topbar(title, opts) {
  const o = opts || {};
  const back = o.back === false ? '<span class="back"></span>'
    : `<button class="back" data-back aria-label="رجوع"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg></button>`;
  return `<div class="appbar">${back}<h1>${esc(title)}</h1><span class="sp"></span><div class="acts">${o.acts || ''}</div></div>`;
}
function wireBack() {
  $$('[data-back]').forEach(b => b.onclick = () => {
    if (history.length > 1) history.back(); else location.hash = '#/home';
  });
}

/* ---------------------------------------------------------------- الرئيسية */
async function home() {
  const b = await loadBook('bukhari');
  const m = await loadBook('muslim');
  const all = b.list.concat(m.list);
  const now = new Date();
  const epochDay = Math.floor(Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) / 86400000);
  const total = all.length;
  const start = ((epochDay * 7919) % total + total) % total;
  let shown = [];
  try { shown = JSON.parse(localStorage.getItem('dailyShown') || '[]'); } catch (e) { shown = []; }
  if (!Array.isArray(shown)) shown = [];
  let h = null;
  for (let k = 0; k < 200 && !h; k++) { const c = all[(start + k) % total]; if (shown.indexOf(c.i) < 0) h = c; }
  for (let k = 0; k < 200 && !h; k++) { const c = all[k]; if (shown.indexOf(c.i) < 0) h = c; }
  if (!h) { shown = []; h = all[start]; }
  shown.push(h.i);
  try { localStorage.setItem('dailyShown', JSON.stringify(shown.slice(-3000))); } catch (e) { }
  const excerpt = h.t.length > 220 ? h.t.slice(0, 220).trim() + '…' : h.t;

  view.innerHTML = `
    <div class="hero">
      <img class="hero-art" src="icons/header.webp" alt="">
      <h1>هدي النبي ﷺ</h1>
      <div class="sub">من صحيح البخاري وصحيح مسلم</div>
      <span class="rule"></span>
      <div class="searchpill" id="go-search"><span class="hint">بحث</span><span class="mag"></span></div>
    </div>
    <div class="page">
      <div class="daily" id="daily">
        <img src="icons/i3_book_open.png" alt="">
        <div class="col">
          <div class="lbl">حديث اليوم</div>
          <div class="txt">${esc(excerpt)}</div>
          <div class="meta">${coll(h.i)} · ${numLabel(h)}</div>
        </div>
      </div>
      <div class="rowcard tasbih" id="go-wird">
        <img src="icons/i3_calendar_clock.png" alt="">
        <div class="col"><div class="n">وردك من السنة</div><div class="s">خمسة أحاديث في دقيقتين</div></div>
      </div>
      <div class="section">المكتبة</div>
      <div class="tiles">
        <div class="tile" id="t-bukhari">
          <img src="icons/i3_quran_book.png" alt="">
          <div class="n">صحيح البخاري</div>
          <div class="s">${ar(b.list.length)} حديث</div>
        </div>
        <div class="tile" id="t-muslim">
          <img src="icons/i3_quill.png" alt="">
          <div class="n">صحيح مسلم</div>
          <div class="s">${ar(m.list.length)} حديث</div>
        </div>
      </div>
      <div class="rowcard" id="go-topics">
        <img src="icons/i3_scroll.png" alt="">
        <div class="col"><div class="n">الموضوعات</div><div class="s">تصفح بالأبواب اللي عنوانها فيه</div></div>
      </div>
      <div class="rowcard tasbih" id="go-tasbih">
        <img src="icons/i3_misbaha.png" alt="">
        <div class="col"><div class="n">السبحة الإلكترونية</div><div class="s">سبحة عادية</div></div>
      </div>
      <div class="section">الأحاديث المحفوظة</div>
      <div id="saved"></div>
    </div>`;
  const savedBox = view.querySelector('#saved');
  const favs = state.favs.map(id => { const c = id.split(':')[0]; return state.data[c] && state.data[c].byId.get(id); }).filter(Boolean);
  if (!favs.length) {
    savedBox.innerHTML = '<div class="saved-empty"><img src="icons/i3_bookmark.png" alt="">' +
      '<div class="se-t">لسه مفيش أحاديث محفوظة</div>' +
      '<div class="se-h">افتح أي حديث واضغط «إضافة إلى المفضلة» وهتلاقيه هنا</div></div>';
    savedBox.querySelector('.saved-empty').onclick = () => location.hash = '#/fav';
  } else {
    const shown = favs.slice(0, 2);
    savedBox.innerHTML = shown.map(h => '<a class="res" href="#/hadith/' + h.i + '"><img src="icons/' + markFor(h.i) + '.png" alt="">' +
      '<div class="col"><div class="t">' + esc(openingWords(h.m || h.t, 4)) + '</div>' +
      '<div class="m">' + coll(h.i) + ' · ' + numLabel(h) + '</div></div></a>').join('') +
      '<a class="seeall" href="#/fav">عرض الكل (' + ar(favs.length) + ')</a>';
  }

  $('#go-search').onclick = () => location.hash = '#/search';
  $('#daily').onclick = () => location.hash = '#/hadith/' + h.i;
  $('#t-bukhari').onclick = () => location.hash = '#/book/bukhari';
  $('#t-muslim').onclick = () => location.hash = '#/book/muslim';
  $('#go-wird').onclick = () => location.hash = '#/wird';
  $('#go-topics').onclick = () => location.hash = '#/topics';
  $('#go-tasbih').onclick = () => location.hash = '#/tasbih';
}

/* ---------------------------------------------------------------- الكتب والأبواب */
async function book(c) {
  const d = await loadBook(c);
  view.innerHTML = topbar(c === 'bukhari' ? 'صحيح البخاري' : 'صحيح مسلم') + `
    <div class="page"><div class="list">${d.kitabs.map(k =>
      `<a class="list-item" href="#/kitab/${c}/${k.n}">
         <div class="t">${esc(k.t)}<span class="chev">‹</span></div>
         <div class="m">${ar(k.items.length)} حديثًا</div>
       </a>`).join('')}</div></div>`;
  wireBack();
}

async function kitab(c, n) {
  const d = await loadBook(c);
  const k = d.kitabs.find(x => x.n === +n);
  if (!k) { view.innerHTML = topbar('كتاب') + '<div class="empty">لم يُعثر على الكتاب</div>'; wireBack(); return; }
  const babs = [], byB = new Map();
  for (const h of k.items) {
    const key = h.b == null ? -1 : h.b;
    if (!byB.has(key)) { const e = { b: key, t: h.bt || '', items: [] }; byB.set(key, e); babs.push(e); }
    byB.get(key).items.push(h);
  }
  view.innerHTML = topbar(k.t, { back: true }) + '<div class="page"><div class="list">' + babs.map(x =>
    '<a class="list-item" href="#/bab/' + c + '/' + n + '/' + x.b + '">' +
      '<div class="t">' + esc(x.t || 'باب') + '<span class="chev">‹</span></div>' +
      '<div class="m">' + (x.t ? '' : 'بلا عنوان في المصدر · ') + ar(x.items.length) + ' حديث</div></a>').join('') + '</div></div>';
  wireBack();
}

async function bab(c, n, b) {
  const d = await loadBook(c);
  const k = d.kitabs.find(x => x.n === +n);
  if (!k) { view.innerHTML = topbar('الباب') + '<div class="empty">لم يُعثر على الباب</div>'; wireBack(); return; }
  const items = k.items.filter(h => (h.b == null ? -1 : h.b) === +b);
  const title = items.length && items[0].bt ? items[0].bt : (k.t || 'الباب');
  view.innerHTML = topbar(title, { back: true }) + '<div class="page">' + (items.length ? items.map(h =>
    '<a class="res" href="#/hadith/' + h.i + '"><img src="icons/' + markFor(h.i) + '.png" alt="">' +
    '<div class="col"><div class="t">' + esc(openingWords(h.m || h.t, 6)) + '</div>' +
    '<div class="m">' + coll(h.i) + ' · ' + numLabel(h) + (narNames(h).length ? ' · ' + esc(narNames(h)[narNames(h).length - 1]) : '') + '</div></div></a>').join('')
    : '<div class="empty">لا أحاديث في هذا الباب</div>') + '</div>';
  wireBack();
}

/* مطابقة الجذر داخل عنوان الكتاب/الباب: من أول الكلمة، بعد تطبيع norm نفسه */
function hasRoot(text, root) {
  if (!text || !root) return false;
  var at = text.indexOf(root);
  while (at >= 0) {
    if (at === 0) return true;
    var prev = text.charAt(at - 1);
    if (!/[\u0621-\u064A]/.test(prev)) return true;
    at = text.indexOf(root, at + 1);
  }
  return false;
}

/* جدول الموضوعات: نفس جدول Topics.java في الأندرويد بالحرف (٨٩ موضوعًا، لكل موضوع جذور كلماته) */
var TOPIC_TABLE = [["الطهارة","طهاره","وضوء","غسل","تيمم","حيض","خلاء"],["الصلاة","صلاه"],["الجماعة","جماعه"],["الجمعة","جمعه"],["العيدين","عيدين"],["الجنائز","جنائز"],["الزكاة","زكاه"],["الصدقة","صدقه"],["الصيام","صيام"],["رمضان","رمضان"],["الاعتكاف","اعتكاف"],["الحج","حج"],["العمرة","عمره"],["الطواف","طواف"],["الأضحية","اضحيه","ضحيه"],["النكاح","نكاح"],["الطلاق","طلاق"],["العدة","عده"],["الرضاع","رضاع"],["البيوع","بيوع","بيع"],["الربا","ربا"],["الإجارة","اجاره"],["الوقف","وقف"],["الوصية","وصيه"],["الفرائض","فرائض","ميراث"],["النذور","نذور"],["الجهاد","جهاد"],["الإمامة","امامه"],["الدعاء","دعاء"],["الذكر","ذكر"],["القرآن","قران"],["التفسير","تفسير"],["العلم","علم"],["التوحيد","توحيد"],["القدر","قدر"],["التوبة","توبه"],["الرقاق","رقاق"],["الزهد","زهد"],["الفتن","فتن"],["المناقب والفضائل","مناقب","فضائل"],["الشفاعة","شفاعه"],["الجنة","جنه"],["القيامة","قيامه"],["الملائكة","ملائكه"],["الأنبياء","انبياء"],["الرؤيا","رؤيا","رويا"],["اللباس","لباس"],["الطعام","طعام"],["الأشربة","اشربه","شراب"],["السلام","سلام"],["الاستئذان","استئذان"],["الحدود","حدود"],["القصاص","قصاص"],["الديات","ديات"],["الشهادات","شهادات"],["القضاء","قضاء"],["العتق","عتق"],["البيعة","بيعه"],["اللقطة","لقطه"],["الهبة","هبه"],["الشفعة","شفعه"],["الوكالة","وكاله"],["المزارعة","مزارعه","مساقاه"],["الأذان","اذان"],["الإقامة","اقامه"],["الوتر","وتر"],["السهو","سهو"],["قصر الصلاة","قصر"],["التطوع","تطوع"],["السفر","سفر"],["المريض","مريض"],["الشكر والرضا","شكر","رضا"],["الظلم","ظلم"],["الغضب","غضب"],["الكذب","كذب"],["الغيبة","غيبه"],["الصلة","صله"],["الوفاء","وفاء"],["الأمانة","امانه"],["الجار","جار"],["الضيف","ضيف"],["السنة","سنه"],["الفقه","فقه"],["النفقة","نفقه"],["الزينة","زينه"],["السواك","سواك"],["الصبر","صبر"],["الحياء","حياء"],["الأدب","ادب"]];

/* فهرس الموضوعات: عدد الأبواب وعدد الأحاديث اللي عنوان كتابها أو بابها فيه جذر من جذور الموضوع */
function topicIndex() {
  var books = ['bukhari', 'muslim'], out = [];
  for (var i = 0; i < TOPIC_TABLE.length; i++) {
    var row = TOPIC_TABLE[i], chapters = {}, hadiths = 0;
    for (var b = 0; b < books.length; b++) {
      var data = state.data[books[b]];
      if (!data || !data.list) continue;
      for (var j = 0; j < data.list.length; j++) {
        var h = data.list[j];
        var t = norm((h.kt || '') + ' ' + (h.bt || ''));
        var hit = false;
        for (var r = 1; r < row.length && !hit; r++) hit = hasRoot(t, row[r]);
        if (!hit) continue;
        hadiths++;
        chapters[books[b] + '|' + h.k + '|' + h.b] = 1;
      }
    }
    out.push({ name: row[0], chapters: Object.keys(chapters).length, hadiths: hadiths });
  }
  out.sort(function (a, b) { return b.hadiths - a.hadiths; });
  return out;
}

async function topics() {
  await Promise.all([loadBook('bukhari'), loadBook('muslim')]);
  const list = topicIndex();
  view.innerHTML = topbar('الموضوعات') + '<div class="page">' +
    '<div class="note">الموضوع هنا هو كلمة موجودة في عناوين الكتب والأبواب نفسها. تدوس على الموضوع تفتح الأبواب اللي عنوانها فيه، وتدوس على الباب تفتح أحاديثه. ده تصفح بالأبواب، مش بحث في نص الحديث.</div>' +
    '<div class="tgrid">' + list.map(t => '<div class="ttile" data-t="' + esc(t.name) + '">' +
      '<div class="tn">' + esc(t.name) + '</div>' +
      '<div class="ts">' + ar(t.chapters) + ' باب · ' + ar(t.hadiths) + ' حديث</div></div>').join('') +
    '</div></div>';
  wireBack();
  $$('.ttile').forEach(el => el.onclick = () => location.hash = '#/topic/' + encodeURIComponent(el.dataset.t));
}

async function topicChapters(name) {
  await Promise.all([loadBook('bukhari'), loadBook('muslim')]);
  const row = TOPIC_TABLE.find(r => r[0] === name);
  if (!row) { view.innerHTML = topbar('الموضوعات') + '<div class="empty">لا يوجد موضوع بهذا الاسم</div>'; wireBack(); return; }
  const hits = [];
  for (const c of ['bukhari', 'muslim']) {
    const seen = new Set();
    for (const h of state.data[c].list) {
      const key = c + '|' + h.k + '|' + h.b;
      if (seen.has(key)) continue;
      const t = norm((h.kt || '') + ' ' + (h.bt || ''));
      let hit = false;
      for (let r = 1; r < row.length && !hit; r++) hit = hasRoot(t, row[r]);
      if (hit) { seen.add(key); hits.push({ c: c, k: h.k, b: h.b, kt: h.kt, bt: h.bt }); }
    }
  }
  view.innerHTML = topbar(name, { back: true }) + '<div class="page">' +
    (hits.length ? '<div class="list">' + hits.map(x => '<a class="list-item" href="#/kitab/' + x.c + '/' + x.k + '">' +
      '<div class="t">' + esc(x.bt || x.kt || '') + '<span class="chev">‹</span></div>' +
      '<div class="m">' + (x.c === 'bukhari' ? 'صحيح البخاري' : 'صحيح مسلم') + ' · ' + esc(x.kt || '') + '</div></a>').join('') + '</div>'
      : '<div class="empty">لا أبواب بهذا الموضوع</div>') + '</div>';
  wireBack();
}
function searchView() {
  view.innerHTML =
    '<div class="stop">' +
    '<div class="shead">' +
      '<button class="back" data-back aria-label="رجوع"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg></button>' +
      '<h1>نتائج البحث</h1><img class="lens" src="icons/i3_search.png" alt=""></div>' +
    '<div class="sbar"><div class="sbox"><input id="q" placeholder="ابحث في نص الحديث أو الراوي أو الرقم" value="' + esc(state.query) + '"><button class="x" id="clr">✕</button></div>' +
      '<a class="stopics" href="#/topics">الموضوعات</a></div>' +
    '<div class="schips" id="filters">' +
      '<button class="chip ' + (state.filter === 'all' ? 'on' : '') + '" data-f="all">الكل</button>' +
      '<button class="chip ' + (state.filter === 'bukhari' ? 'on' : '') + '" data-f="bukhari">صحيح البخاري</button>' +
      '<button class="chip ' + (state.filter === 'muslim' ? 'on' : '') + '" data-f="muslim">صحيح مسلم</button></div>' +
    '<div class="sprompt">اكتب كلمة من الحديث، أو اسم راوٍ، أو رقم الحديث</div>' +
    '<div class="scount" id="cnt"></div></div><div class="slist" id="res"></div>';
  wireBack();
  const q = $('#q');
  $('#clr').onclick = () => { q.value = ''; state.query = ''; run(); };
  q.oninput = () => { state.query = q.value; run(); };
  $$('#filters .chip').forEach(b => b.onclick = () => {
    state.filter = b.dataset.f;
    $$('#filters .chip').forEach(x => x.classList.toggle('on', x === b));
    run();
  });
  run();

  async function run() {
    const res = $('#res'), cnt = $('#cnt');
    const nq = norm(state.query);
    if (nq.length < 2) { cnt.innerHTML = ''; res.innerHTML = '<div class="empty">اكتب حرفين على الأقل</div>'; return; }
    await Promise.all([loadBook('bukhari'), loadBook('muslim')]);
    const cols = state.filter === 'all' ? ['bukhari', 'muslim'] : [state.filter];
    const out = [];
    for (const c of cols) {
      for (const h of state.data[c].list) {
        if (h.q.includes(nq)) { out.push(h); if (out.length >= 120) break; }
      }
      if (out.length >= 120) break;
    }
    cnt.innerHTML = out.length ? '<span class="countpill">تم العثور على ' + ar(out.length) + ' حديثًا</span>' : '';
    res.innerHTML = out.length
      ? out.map(h => '<a class="res" href="#/hadith/' + h.i + '"><img src="icons/' + markFor(h.i) + '.png" alt="">' +
          '<div class="col"><div class="t">' + esc(openingWords(h.m || h.t, 4)) + '</div>' +
          '<div class="m">' + coll(h.i) + ' · ' + numLabel(h) + '</div></div></a>').join('')
      : '<div class="empty"><div class="t">لا نتائج</div>جرّب كلمة أقل أو بدون تشكيل</div>';
  }
}
var TAKHRIJ = null, EXTRAS = null;
function loadTakhrij() {
  if (!TAKHRIJ) TAKHRIJ = fetch('data/takhrij.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return TAKHRIJ;
}
var ASBAB = null;
function loadAsbab() {
  if (!ASBAB) ASBAB = fetch('data/asbab.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return ASBAB;
}
var SHARH4 = null, SHARH5 = null, NARR = null;
function loadNarr() {
  if (!NARR) NARR = fetch('data/narrations.json').then(function (r) { return r.json(); }).catch(function () { return {p:{},c:{}}; });
  return NARR;
}
function loadSharh4() {
  if (!SHARH4) SHARH4 = fetch('data/sharh4_bukhari.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return SHARH4;
}
function loadSharh5() {
  if (!SHARH5) SHARH5 = fetch('data/sharh5_muslim.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return SHARH5;
}
var SHARH3 = null;
function loadSharh3() {
  if (!SHARH3) SHARH3 = fetch('data/sharh3_bukhari.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return SHARH3;
}
var SHARH2 = null;
function loadSharh2() {
  if (!SHARH2) SHARH2 = fetch('data/sharh2_bukhari.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return SHARH2;
}
function loadExtras() {
  if (!EXTRAS) EXTRAS = fetch('data/extras.json').then(function (r) { return r.json(); }).catch(function () { return {}; });
  return EXTRAS;
}
var BOOK_AR = { bukhari:'صحيح البخاري', muslim:'صحيح مسلم', abudawud:'سنن أبي داود', tirmidhi:'جامع الترمذي',
  nasai:'سنن النسائي', ibnmajah:'سنن ابن ماجه', ahmad:'مسند أحمد', malik:'موطأ مالك', darimi:'سنن الدارمي' };
function takhrijCard(t) {
  var books = (t.b || []).map(function (b) { return '<span class="bkpill">' + esc(BOOK_AR[b] || b) + '</span>'; }).join('');
  var agreed = t.a ? '<span class="bkpill agreed">متفق عليه</span>' : '';
  return '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">التخريج</div>' +
    '<div class="bkrow">' + agreed + books + '</div>' +
    (t.n ? '<div class="meta-line" style="text-align:right;margin-top:8rem">وله ' + ar(t.n) + ' رواية مقاربة في الكتب التسعة</div>' : '') +
    '<div class="meta-line" style="text-align:right;margin-top:8rem;line-height:1.8">التخريج آلي: يربط الحديث بما وُجد من مثله أو مقاربه في الكتب التسعة، ويفوت نحو خُمس المواضع. وغياب الرابط لا يعني أن الحديث غير موجود في الكتاب.</div>' +
    '<div class="meta-line" style="text-align:right;margin-top:6rem">بيانات التخريج من مشروع البيانات المفتوحة للأحاديث، رخصة النسب ٤٫٠</div></div>';
}
function benefitsCard(x) {
  var lines = (x.b || '').split('\n').filter(function (l) { return l.trim(); });
  var body = lines.map(function (l) {
    var s = l.replace(/^[•\-\u2022]\s*/, '').trim();
    return '<div class="bline"><span class="bdot">•</span><span>' + esc(s) + '</span></div>';
  }).join('');
  return '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الفوائد</div>' +
    (x.g ? '<div class="tag">' + esc(x.g) + '</div>' : '') + body +
    (x.r ? '<div class="meta-line" style="text-align:right;margin-top:10rem;line-height:1.8">' + esc(x.r) + '</div>' : '') + '</div>';
}

/* ---------- تفاصيل الحديث (HadithDetailActivity) ---------- */
function narNames(h) {
  if (!h || !h.nr) return [];
  if (Array.isArray(h.nr)) return h.nr.map(x => x && x.name ? x.name : '').filter(Boolean);
  if (typeof h.nr === 'string' && h.nr.indexOf('[') !== 0) {
    return h.nr.split(' ← ').map(x => x.trim()).filter(Boolean);
  }
  try {
    const a = JSON.parse(h.nr);
    return Array.isArray(a) ? a.map(x => x && x.name ? x.name : '').filter(Boolean) : [];
  } catch (e) { return []; }
}
function openingWords(t, n) {
  return (t || '').trim().split(/\s+/).slice(0, n).join(' ');
}

/* the card title: the opening of the matn, marked with an ellipsis when it is cut */
function dtitle(h) {
  const whole = (h.m || h.t || '').trim();
  let o = openingWords(whole, 7);
  if (o.length < whole.length) {
    o = o.replace(/[،:؛]\s*$/, '');
    o = o + '…';
  }
  if (o.startsWith('«') && !o.endsWith('»') && !o.endsWith('…')) o = o.slice(1).trim();
  return o;
}

async function hadith(id) {
  const c = id.split(':')[0];
  const d = await loadBook(c);
  const h = d.byId.get(id);
  if (!h) { view.innerHTML = topbar('تفاصيل الحديث') + '<div class="empty">لم يُعثر على الحديث</div>'; wireBack(); return; }
  const s = state.sharh[c][id];
  const isFav = state.favs.indexOf(id) >= 0;
  const names = narNames(h);
  const companion = names.length ? names[names.length - 1] : '';
  const chain = names.length ? names.join(' ← ') : '';
  const na = v => (v == null || String(v).trim() === '') ? 'غير متوفر' : v;

  let sharhHtml;
  if (!s || s.k === 'none' || !s.s) {
    sharhHtml = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الشرح</div>' +
      '<div>غير متوفر</div>' +
      '<div class="meta-line" style="text-align:right;margin-top:6rem">' + esc(s && s.r ? s.r : 'لم يرد لهذا الحديث شرح في المصدر') + '</div></div>';
  } else {
    sharhHtml = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الشرح</div>' +
      (s.k === 'shared' ? '<div class="tag">شرح رواية أخرى لنفس المتن' + (s.r ? ' — رقم ' + s.r : '') + '</div>' : '') +
      (sharhNote(s) ? '<div class="meta-line" style="text-align:right;margin:0 0 6rem">' + sharhNote(s) + '</div>' : '') +
      '<div class="sharh">' + esc(s.s) + '</div>' +
      '<div class="meta-line" style="text-align:right;margin-top:10rem">' +
      (c === 'bukhari' ? 'فتح الباري شرح صحيح البخاري — ابن حجر العسقلاني' : 'المنهاج شرح صحيح مسلم — النووي') + '</div></div>';
  }

  view.innerHTML = topbar('تفاصيل الحديث') + '<div class="page" style="padding-bottom:200rem">' +
    '<div class="sheet gold">' +
      '<div class="art"><img src="icons/i3_book_open.png" alt=""><img src="icons/i3_quill.png" alt=""></div>' +
      '<div class="dtitle">' + esc(dtitle(h)) + '</div>' +
      '<div class="meta-line" style="margin-top:8rem">' + coll(id) + ' · ' + numLabel(h) + '</div>' +
      '<div class="goldrule"></div>' +
      '<div class="hadith-text">' + esc(h.tt || h.t) + '</div>' +
      (h.tt && h.ts ? '<div class="tsrc">النص بالتشكيل من ' + esc(h.ts) + (h.tr ? ' — ' + esc(h.tr) : '') + '</div>' : '') +
      (!h.tt && h.tm ? '<div class="mblock"><div class="mhead">المتن بالتشكيل</div>' +
         '<div class="mtext">' + esc(h.tm) + '</div>' +
         (h.ts ? '<div class="tsrc">النص بالتشكيل من ' + esc(h.ts) + (h.tr ? ' — ' + esc(h.tr) : '') + '</div>' : '') +
         '</div>' : '') +
    '</div>' +
    '<div class="info">' +
      '<div class="irow"><img src="icons/light/ic_narrator.webp" alt=""><div class="col"><div class="ik">الراوي</div><div class="iv">' + esc(na(companion)) + '</div></div></div>' +
      '<div class="irow"><img src="icons/light/ic_book.webp" alt=""><div class="col"><div class="ik">المصدر</div><div class="iv">' + coll(id) + '</div></div></div>' +
      '<div class="irow"><img src="icons/light/ic_books.webp" alt=""><div class="col"><div class="ik">الكتاب</div><div class="iv">' + esc(na(h.kt)) + '</div></div></div>' +
      '<div class="irow"><img src="icons/light/ic_books.webp" alt=""><div class="col"><div class="ik">الباب</div><div class="iv">' + esc(na(h.bt)) + '</div></div></div>' +
      (chain ? '<div class="irow"><img src="icons/light/ic_books.webp" alt=""><div class="col"><div class="ik">الإسناد</div><div class="iv isnad">' + esc(chain) + '</div></div></div>' : '') +
    '</div>' +
    sharhHtml + '<div id="sharh2"></div><div id="sharh3"></div><div id="sharh4"></div><div id="sharh5"></div><div id="narr"></div><div id="asbab"></div><div id="extra"></div></div>' +
    '<div class="fabbar"><button class="bigbtn' + (isFav ? ' ghost' : '') + '" id="fav">' + (isFav ? 'إزالة من المفضلة' : 'إضافة إلى المفضلة') + '</button>' +
    '<div class="two"><button class="bigbtn ghost" id="copy">نسخ الحديث</button><button class="bigbtn ghost" id="share">مشاركة</button></div></div>';

  wireBack();
  if (c === 'bukhari') {
    loadSharh2().then(function (m) {
      var el = document.getElementById('sharh2');
      if (!el || !m || !m[id]) return;
      el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الشرح الثاني</div>' +
        '<div class="sharh">' + esc(m[id]) + '</div>' +
        '<div class="meta-line" style="text-align:right;margin-top:10rem">عمدة القاري شرح صحيح البخاري — بدر الدين العيني</div>' +
        '<div class="tsrc">نصّ الطبعة كما ورد في المكتبة الشاملة، وترقيمها موافق للمطبوع</div></div>';
    });
  }
  if (c === 'bukhari') {
    loadSharh3().then(function (m3) {
      var el = document.getElementById('sharh3');
      if (!el || !m3 || !m3[id]) return;
      el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الشرح الثالث</div>' +
        '<div class="sharh">' + esc(m3[id]) + '</div>' +
        '<div class="meta-line" style="text-align:right;margin-top:10rem">إرشاد الساري لشرح صحيح البخاري — القسطلاني</div></div>';
    });
  }
  if (c === 'bukhari') {
    loadSharh4().then(function (m4) {
      var el = document.getElementById('sharh4');
      if (!el || !m4 || !m4[id]) return;
      el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الشرح الرابع</div>' +
        '<div class="sharh">' + esc(m4[id]) + '</div>' +
        '<div class="meta-line" style="text-align:right;margin-top:10rem">شرح صحيح البخاري — ابن بطال</div></div>';
    });
  }
  if (c === 'muslim') {
    loadSharh5().then(function (m5) {
      var el = document.getElementById('sharh5');
      if (!el || !m5 || !m5[id]) return;
      el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">الشرح الثاني</div>' +
        '<div class="sharh">' + esc(m5[id]) + '</div>' +
        '<div class="meta-line" style="text-align:right;margin-top:10rem">إكمال المعلم بفوائد مسلم — القاضي عياض</div></div>';
    });
  }
  loadNarr().then(function (nm) {
    var el = document.getElementById('narr');
    if (!el || !nm) return;
    var kids = nm.p && nm.p[id];
    var par = nm.c && nm.c[id];
    if (par) {
      el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">رواية أخرى للحديث نفسه</div>' +
        '<div class="sharh">هذه رواية أخرى للحديث رقم ' + esc(String(par[1])) + '. الشرح والفوائد والبطاقات كلها على الحديث الأم، لا على هذه الرواية.</div>' +
        '<div style="margin-top:10rem"><a class="bigbtn ghost" href="#/hadith/' + encodeURIComponent(par[0]) + '">افتح الحديث الأم رقم ' + esc(String(par[1])) + '</a></div></div>';
    } else if (kids && kids.length) {
      var rows = kids.map(function (k) {
        return '<a class="irow" style="display:flex;text-decoration:none" href="#/hadith/' + encodeURIComponent(k[0]) + '">' +
          '<div class="col"><div class="ik">رواية رقم ' + esc(String(k[1])) + '</div><div class="iv">' + esc(k[2]) + '</div></div></a>';
      }).join('');
      el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">روايات أخرى لهذا الرقم</div>' +
        '<div class="tsrc" style="margin-bottom:8rem">الشرح والفوائد على الحديث الأم، لا على هذه الروايات. عددها ' + kids.length + ' ولا تُحسب في إجمالي الأحاديث.</div>' +
        rows + '</div>';
    }
  });
  loadAsbab().then(function (a) {
    var el = document.getElementById('asbab');
    if (!el || !a || !a[id]) return;
    el.innerHTML = '<div class="sheet" style="margin-top:12rem"><div class="section" style="margin:0 0 8rem">سبب ورود الحديث</div>' +
      '<div class="sharh">' + esc(a[id]) + '</div>' +
      '<div class="meta-line" style="text-align:right;margin-top:10rem">البيان والتعريف في أسباب الحديث الشريف — ابن حمزة الحسيني</div></div>';
  });
  loadTakhrij().then(function (t) {
    var el = document.getElementById('extra');
    if (el && t[id]) el.insertAdjacentHTML('beforeend', takhrijCard(t[id]));
  });
  loadExtras().then(function (x) {
    var el = document.getElementById('extra');
    if (el && x[id]) el.insertAdjacentHTML('beforeend', benefitsCard(x[id]));
  });
  $('#copy').onclick = async () => {
    const txt = h.t + '\n\n' + coll(id) + ' · ' + numLabel(h);
    try { await navigator.clipboard.writeText(txt); toast('تم النسخ'); }
    catch (e) { toast('لم يتم النسخ'); }
  };
  $('#share').onclick = async () => {
    toast('جاري تجهيز الصورة…');
    try {
      const cv = document.createElement('canvas');
      cv.width = 1080; cv.height = 1350;
      await drawCard(cv, h, coll(id));
      const blob = await new Promise(res => cv.toBlob(res, 'image/png'));
      const file = new File([blob], 'hadith.png', { type: 'image/png' });
      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        await navigator.share({ files: [file], title: 'حديث' });
      } else {
        const a = document.createElement('a');
        a.href = URL.createObjectURL(blob); a.download = 'hadith.png'; a.click();
        toast('حُفظت الصورة');
      }
    } catch (e) { toast('تعذر إنشاء الصورة'); }
  };
  $('#fav').onclick = () => {
    const i = state.favs.indexOf(id);
    if (i >= 0) state.favs.splice(i, 1); else state.favs.push(id);
    saveFavs(); toast(i >= 0 ? 'أُزيل من المفضلة' : 'أُضيف إلى المفضلة');
    hadith(id);
  };
}

/* ---------- المفضلة (FavouritesActivity) ---------- */
async function favView() {
  if (!state.favs.length) {
    view.innerHTML = topbar('المفضلة', { back: false }) +
      '<div class="empty"><img src="icons/i3_bookmark.png" alt=""><div class="t">لا أحاديث محفوظة بعد</div>افتح أي حديث واضغط «إضافة إلى المفضلة»</div>';
    return;
  }
  await Promise.all([loadBook('bukhari'), loadBook('muslim')]);
  const items = state.favs.map(id => {
    const c = id.split(':')[0];
    return state.data[c] && state.data[c].byId.get(id);
  }).filter(Boolean);
  view.innerHTML = topbar('المفضلة', { back: false }) + '<div class="page">' + items.map(h =>
    '<a class="res" href="#/hadith/' + h.i + '"><img src="icons/' + markFor(h.i) + '.png" alt="">' +
    '<div class="col"><div class="t">' + esc(openingWords(h.m || h.t, 12)) + '</div>' +
    '<div class="m">' + coll(h.i) + ' · ' + numLabel(h) + '</div></div></a>').join('') + '</div>';
}

/* ---------- وِردك من السنة (WirdActivity) ---------- */
function isoToday() {
  const d = new Date();
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
}
function wirdState() {
  let w;
  try { w = JSON.parse(localStorage.getItem('wird2') || 'null'); } catch (e) { w = null; }
  if (!w || typeof w !== 'object') w = { day: '', read: [], days: [], best: 0 };
  if (w.day !== isoToday()) { w.day = isoToday(); w.read = []; }
  if (!Array.isArray(w.days)) w.days = [];
  return w;
}
function wirdSave(w) { localStorage.setItem('wird2', JSON.stringify(w)); }
function wirdStreak(w) {
  const days = new Set(w.days);
  const d = new Date();
  let n = 0;
  if (!days.has(isoToday())) d.setDate(d.getDate() - 1);
  for (;;) {
    const iso = d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
    if (!days.has(iso)) break;
    n++; d.setDate(d.getDate() - 1);
  }
  return n;
}
function wirdIds(all) {
  const now = new Date();
  const epochDay = Math.floor(Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) / 86400000);
  const total = all.length;
  const start = ((epochDay * 7919) % total + total) % total;
  const step = Math.max(1, Math.floor(total / 5));
  const out = [];
  for (let k = 0; k < 5; k++) {
    const h = all[(start + k * step) % total];
    if (h && !out.some(x => x.i === h.i)) out.push(h);
  }
  for (let i = 0; out.length < 5 && i < 200; i++) {
    const h = all[i];
    if (h && !out.some(x => x.i === h.i)) out.push(h);
  }
  return out;
}

async function wird() {
  await Promise.all([loadBook('bukhari'), loadBook('muslim')]);
  const all = state.data.bukhari.list.concat(state.data.muslim.list);
  const picks = wirdIds(all);
  const w = wirdState();
  const read = picks.filter(h => w.read.indexOf(h.i) >= 0).length;
  const total = picks.length;
  const left = total - read;
  const leftLine = left <= 0 ? 'كمّلت ورد النهاردة'
    : left === 1 ? 'فاضل حديث واحد وتكمّل النهاردة'
    : left === 2 ? 'فاضل حديثين وتكمّل النهاردة'
    : left === 3 ? 'فاضل تلاتة أحاديث وتكمّل النهاردة'
    : left === 4 ? 'فاضل أربعة أحاديث وتكمّل النهاردة'
    : 'فاضل خمسة أحاديث وتكمّل النهاردة';
  const streak = wirdStreak(w);
  const best = Math.max(w.best || 0, streak);
  const pct = total ? Math.round(read * 100 / total) : 0;

  view.innerHTML = topbar('وِردك من السنة', { back: true }) + '<div class="page">' +
    '<div class="wcard">' +
      '<div class="wlbl">ورد النهاردة</div>' +
      '<div class="wdate">' + new Date().toLocaleDateString('ar-EG', { weekday: 'long', day: 'numeric', month: 'long' }) + '</div>' +
      '<div class="wbig">' + (read === 0 ? 'ابدأ' : ar(read) + '<span class="wof">من ' + ar(total) + '</span>') + '</div>' +
      '<div class="wbar"><i style="width:' + pct + '%"></i></div>' +
      '<div class="whint">' + leftLine + '</div>' +
    '</div>' +
    '<div class="wstreak"><img src="icons/i3_star.png" alt=""><div class="col"><div class="wcap">التزامك</div>' +
      '<div class="wmain">' + (streak === 0 ? 'لسه مبدأتش، اقرأ أول حديث وعدّادك يبدأ' : ar(streak) + ' أيام متتالية') + '</div>' +
      '<div class="wbest">أطول سلسلة: ' + ar(best) + ' يوم</div></div></div>' +
    '<div class="section">أحاديث الورد</div>' +
    '<div class="meta-line" style="text-align:right;margin:-4rem 0 10rem">خمسة أحاديث، تتغير كل يوم</div>' +
    '<div class="wlist">' + picks.map((h, i) => {
      const isRead = w.read.indexOf(h.i) >= 0;
      const num = h.n == null ? 'بلا رقم مطبوع' : ar(h.n);
      return '<div class="wrow' + (isRead ? ' read' : '') + '" data-id="' + h.i + '">' +
        '<span class="wbadge">' + ar(i + 1) + '</span>' +
        '<div class="col"><div class="wsrc">' + coll(h.i) + ' · رقم ' + num + '</div>' +
        '<div class="wbody">' + esc((h.m || h.t).slice(0, 160)) + ((h.m || h.t).length > 160 ? '…' : '') + '</div></div>' +
        (isRead ? '<span class="wtick">✓</span>' : '') + '</div>';
    }).join('') + '</div></div>';

  wireBack();
  $$('.wrow').forEach(el => el.onclick = () => {
    const id = el.dataset.id;
    const ww = wirdState();
    if (ww.read.indexOf(id) < 0) {
      ww.read.push(id);
      if (ww.read.length >= total) {
        if (ww.days.indexOf(ww.day) < 0) ww.days.push(ww.day);
        ww.best = Math.max(ww.best || 0, wirdStreak(ww));
      }
      wirdSave(ww);
    }
    location.hash = '#/hadith/' + id;
  });
}

const DHIKR = [
  { t:'سبحان الله وبحمده', s:'صحيح البخاري · رقم الحديث ٦٤٠٥', g:'التسبيح', n:100 },
  { t:'سبحان الله العظيم، سبحان الله وبحمده', s:'صحيح البخاري · رقم الحديث ٦٤٠٦', g:'التسبيح', n:33 },
  { t:'سبحان الله وبحمده سبحان الله العظيم', s:'صحيح البخاري · رقم الحديث ٦٦٨٢', g:'التسبيح', n:33 },
  { t:'لا إله إلا الله وحده لا شريك له له الملك وله الحمد وهو على كل شيء قدير', s:'صحيح البخاري · رقم الحديث ٣٢٩٣', g:'التهليل', n:100 },
  { t:'أستغفر الله', s:'صحيح البخاري · رقم الحديث ٦٣٠٧', g:'الاستغفار', n:100 },
  { t:'اللهم صل على محمد وعلى آل محمد كما صليت على إبراهيم وعلى آل إبراهيم إنك حميد مجيد اللهم بارك على محمد وعلى آل محمد كما باركت على إبراهيم وعلى آل إبراهيم إنك حميد مجيد', s:'صحيح البخاري · رقم الحديث ٣٣٧٠', g:'الصلاة على النبي', n:10 },
  { t:'حسبي الله ونعم الوكيل', s:'صحيح البخاري · رقم الحديث ٤٥٦٤', g:'أدعية', n:33 },
  { t:'لا حول ولا قوة إلا بالله', s:'صحيح البخاري · رقم الحديث ١١٥٤', g:'أدعية', n:33 },
  { t:'سبحان الله وبحمده، سبحان الله العظيم', s:'صحيح مسلم · رقم الحديث ٢٦٩٤', g:'التسبيح', n:33 },
  { t:'الحمد لله', s:'صحيح مسلم · رقم الحديث ٢٢٣', g:'التحميد', n:33 },
  { t:'لا إله إلا الله وحده لا شريك له له الملك، وله الحمد وهو على كل شيء قدير', s:'صحيح مسلم · رقم الحديث ٢٦٩٣', g:'التهليل', n:10 },
  { t:'اللهم إني أسألك العافية', s:'صحيح مسلم · رقم الحديث ٢٧١٢', g:'أدعية', n:33 },
  { t:'سبحان الله وبحمده، عدد خلقه، ورضا نفسه، وزنة عرشه، ومداد كلماته', s:'صحيح مسلم · رقم الحديث ٢٧٢٦', g:'التسبيح', n:33 },
];
const GROUP_ORDER = ['التسبيح','التحميد','التهليل','الاستغفار','الصلاة على النبي','أدعية','أذكاري'];

function tasLoad() {
  let d = { count:0, target:33, total:0, di:0, goalShown:false, sessions:[], custom:[], sound:true };
  try {
    const raw = JSON.parse(localStorage.getItem('tasbih2') || 'null');
    if (raw && typeof raw === 'object') d = Object.assign(d, raw);
    else {
      const old = JSON.parse(localStorage.getItem('tasbih') || 'null');
      if (old && typeof old === 'object') {
        d.count = +old.count || 0; d.target = Math.max(1, +old.target || 33); d.total = +old.total || 0;
      }
    }
  } catch (e) { }
  d.target = Math.max(1, d.target || 33);
  if (!Array.isArray(d.custom)) d.custom = [];
  if (!Array.isArray(d.sessions)) d.sessions = [];
  return d;
}
function tasSave(d) { localStorage.setItem('tasbih2', JSON.stringify(d)); }
function dhikrAll(d) {
  const list = DHIKR.concat(d.custom.map(c => ({ t:c.t, s:'', g:'أذكاري', n:Math.max(1, +c.n || 33) })));
  return list.map((x, i) => Object.assign({}, x, { i }))
    .sort((a, b) => GROUP_ORDER.indexOf(a.g) - GROUP_ORDER.indexOf(b.g));
}
function curDhikr(d) {
  const all = dhikrAll(d);
  return all.find(x => x.i === d.di) || all[0];
}

/* نغمة قصيرة عند إتمام الورد — لا اهتزاز موعود على الآيفون */
let AC = null;
function beep(freqs, dur, gain) {
  try {
    const C = window.AudioContext || window.webkitAudioContext;
    if (!C) return;
    AC = AC || new C();
    if (AC.state === 'suspended') AC.resume();
    freqs.forEach((f, i) => {
      const o = AC.createOscillator(), g = AC.createGain();
      const t0 = AC.currentTime + i * (dur / freqs.length);
      o.type = 'sine'; o.frequency.value = f;
      g.gain.setValueAtTime(0, t0);
      g.gain.linearRampToValueAtTime(gain, t0 + 0.01);
      g.gain.exponentialRampToValueAtTime(0.0001, t0 + dur / freqs.length);
      o.connect(g); g.connect(AC.destination);
      o.start(t0); o.stop(t0 + dur / freqs.length + 0.02);
    });
  } catch (e) { }
}

/* حلقة الخرز: ٣٣ حبة، الدورة تُملأ ثم تبدأ من جديد، وعند الهدف تُغلق بالذهبي */
function beads(count, target) {
  const N = 33, R = 84, C = 110, r = 7, sepR = 4;
  const done = target > 0 && count === target;
  const lap = count % N;
  const filled = count <= 0 ? 0 : (done ? N : (lap === 0 ? N : lap));
  let out = '<svg viewBox="0 0 220 220" aria-hidden="true">';
  if (count >= target && target > 0) {
    out += `<circle cx="${C}" cy="${C}" r="${(R + sepR * 1.6).toFixed(1)}" fill="none" stroke="var(--gold)" stroke-opacity=".45" stroke-width="5"/>`;
  }
  for (let i = 0; i < N; i++) {
    const a = (i / N) * Math.PI * 2 - Math.PI / 2;
    const x = C + R * Math.cos(a), y = C + R * Math.sin(a);
    if (i % 11 === 10) {
      out += `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="${sepR}" fill="var(--gold)"/>`;
      continue;
    }
    const on = i < filled;
    const current = !done && i === filled - 1;
    if (current) out += `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="${(r * 1.8).toFixed(1)}" fill="var(--gold)" fill-opacity=".28"/>`;
    const fill = done ? 'var(--gold)' : (on ? 'var(--brand-light)' : 'var(--brand)');
    out += `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="${r}" fill="${fill}" stroke="rgba(0,0,0,.14)" stroke-width="1"/>`;
  }
  return out + '</svg>';
}

function ringMarkup(d) {
  const c = d.count, t = d.target;
  const cs = ar(c) === '٠' ? '' : ar(c);
  const size = cs.length <= 2 ? 54 : cs.length === 3 ? 44 : 36;
  const mark = c >= t
    ? '<div class="mark">تم بفضل الله</div>' : '';
  return beads(c, t) + `<div class="ring-mid">
      <div class="count" style="font-size:${size}rem">${cs}</div>
      <div class="count-sub">من ${ar(t)}</div>${mark}</div>`;
}

function tasbihView() {
  const d = tasLoad();
  const dh = curDhikr(d);
  view.innerHTML = `
    <div class="tasbih-bar">
      <a class="tgear" href="#/settings" aria-label="الإعدادات"><img src="icons/i3_settings.png" alt=""></a>
      <div class="ttitle">السبحة الإلكترونية</div>
      <button class="tback" data-back aria-label="رجوع"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg></button>
    </div>
    <div class="tdhikr" id="pick"><span class="dtext">${esc(dh.t)}</span><span class="caret">▾</span></div>
    <div class="tslot">
      <div class="ring" id="ring">${ringMarkup(d)}</div>
      <button class="tapbtn" id="tap"><span class="tapglyph">☝</span>تسبيح</button>
    </div>
    <div class="tactions">
      <button id="add"><span class="tg">✚</span>إضافة ذكر</button>
      <button id="tgt"><span class="tg">◎</span>تحديد هدف</button>
      <button id="reset"><span class="tg">↺</span>إعادة التصفير</button>
    </div>
    <div class="tgoals">${[33, 100, 1000].map(v => `<button class="goal ${v === d.target ? 'on' : ''}" data-g="${v}">${v === d.target ? '✓ ' : ''}${ar(v)}</button>`).join('')}</div>
    <div class="tprog"><span class="bar"><i id="bar" style="width:${Math.min(100, Math.round(d.count * 100 / d.target))}%"></i></span><span class="pct" id="pct">${ar(Math.min(100, Math.round(d.count * 100 / d.target)))}٪</span></div>
    <div class="trec">
      <button class="recbtn" id="rec"><span class="tg">▤</span>سجل التسبيحات</button>
      <span class="tot">الإجمالي: ${ar(d.total)}</span>
    </div>
    <a class="thome" href="#/home">العودة إلى الصفحة الرئيسية</a>
    <div class="tsound"><button class="chip ${d.sound ? 'on' : ''}" id="snd">الصوت ${d.sound ? 'مفتوح' : 'مقفول'}</button></div>`;

  const paint = () => {
    $('#ring').innerHTML = ringMarkup(d);
    $('#pct').textContent = ar(Math.min(100, Math.round(d.count * 100 / d.target))) + '٪';
    $('#bar').style.width = Math.min(100, Math.round(d.count * 100 / d.target)) + '%';
    $('.tot').textContent = 'الإجمالي: ' + ar(d.total);
  };

  $('#tap').onclick = () => {
    const before = d.count;
    d.count++; d.total++;
    tasSave(d);
    const reached = d.count >= d.target && before < d.target;
    if (d.sound) {
      if (reached) beep([660, 880, 1180], 0.55, 0.16);
      else beep([520], 0.05, 0.05);
    }
    if (reached) {
      if (!d.goalShown) { d.goalShown = true; tasSave(d); }
      if (navigator.vibrate) { try { navigator.vibrate([0, 90, 90, 90, 90, 240]); } catch (e) { } }
      toast('تم بفضل الله — أكملت ' + ar(d.target) + ' تسبيحة');
    } else if (d.count % 33 === 0) {
      toast('دورة كاملة: ' + ar(d.count) + ' تسبيحة');
    }
    paint();
    const g = $$('.goal');
    g.forEach(b => { const on = +b.dataset.g === d.target; b.classList.toggle('on', on); b.textContent = (on ? '✓ ' : '') + ar(+b.dataset.g); });
  };

  $$('.goal').forEach(b => b.onclick = () => {
    d.target = +b.dataset.g; d.goalShown = false; tasSave(d); tasbihView();
  });
  $('#snd').onclick = () => { d.sound = !d.sound; tasSave(d); tasbihView(); };
  $('#pick').onclick = () => dhikrSheet(d);
  $('#add').onclick = () => addDhikrSheet(d);
  $('#tgt').onclick = () => targetSheet(d);
  $('#reset').onclick = () => resetSheet(d);
  $('#rec').onclick = () => recordSheet(d);
}

/* قائمة الأذكار: مجمّعة وقابلة للبحث، وكل ذكر بمصدره وهدفه */
function dhikrSheet(d) {
  const all = dhikrAll(d);
  const box = overlay(`
    <div class="sheethead"><h2>الأذكار</h2><button class="x" data-close>✕</button></div>
    <input class="sheetsearch" id="dq" placeholder="ابحث في الأذكار">
    <div class="sheetlist" id="dl"></div>`);
  const fill = () => {
    const q = norm($('#dq', box).value);
    let last = '', html = '', n = 0;
    all.forEach(x => {
      if (q && !norm(x.t).includes(q) && !norm(x.s).includes(q) && !norm(x.g).includes(q)) return;
      if (x.g !== last) { last = x.g; html += `<div class="ghead">${esc(x.g)}</div>`; }
      html += `<div class="dhikr ${x.i === d.di ? 'on' : ''}" data-i="${x.i}">
          <div class="col"><div class="dt">${esc(x.t)}</div>
          <div class="ds">${esc(x.s || 'ذكر خاص بك')}</div></div>
          <span class="dn">${ar(x.n)}</span></div>`;
      n++;
    });
    $('#dl', box).innerHTML = n ? html : '<div class="empty">لا يوجد ذكر بهذا البحث</div>';
    $$('#dl .dhikr', box).forEach(el => el.onclick = () => {
      d.di = +el.dataset.i; d.target = all.find(x => x.i === d.di).n; d.goalShown = false;
      tasSave(d); window.closeOvl(); tasbihView();
    });
  };
  $('#dq', box).oninput = fill; fill();
}

function addDhikrSheet(d) {
  const box = overlay(`
    <div class="sheethead"><h2>إضافة ذكر</h2><button class="x" data-close>✕</button></div>
    <div class="sheetbody">
      <input class="sheetsearch" id="nt" placeholder="اكتب الذكر كما تريد حفظه">
      <button class="bigbtn" id="ok" style="margin-top:12rem">حفظ</button>
    </div>`);
  $('#ok', box).onclick = () => {
    const t = ($('#nt', box).value || '').trim();
    if (!t) return;
    d.custom.push({ t, n: 33 }); tasSave(d); window.closeOvl(); tasbihView();
  };
}

function targetSheet(d) {
  const box = overlay(`
    <div class="sheethead"><h2>تحديد هدف</h2><button class="x" data-close>✕</button></div>
    <div class="sheetbody">
      <input class="sheetsearch" id="tv" inputmode="numeric" value="${ar(d.target)}">
      <button class="bigbtn" id="ok" style="margin-top:12rem">حفظ</button>
    </div>`);
  $('#ok', box).onclick = () => {
    const v = parseInt(String($('#tv', box).value || '').replace(/[٠-٩]/g, x => String(x.charCodeAt(0) - 0x660)), 10);
    if (v > 0) { d.target = v; d.goalShown = false; tasSave(d); }
    window.closeOvl(); tasbihView();
  };
}

function resetSheet(d) {
  const box = overlay(`
    <div class="sheethead"><h2>إعادة التصفير</h2><button class="x" data-close>✕</button></div>
    <div class="sheetbody">
      <p class="sheetnote">سيبدأ العد من الصفر، وتُحفظ الجلسة الحالية في السجل.</p>
      <div class="sheetbtns"><button class="bigbtn" id="ok">تصفير</button><button class="bigbtn ghost" data-close>إلغاء</button></div>
    </div>`);
  $('#ok', box).onclick = () => {
    if (d.count > 0) { d.sessions.unshift({ at: Date.now(), count: d.count }); d.sessions = d.sessions.slice(0, 50); }
    d.count = 0; d.goalShown = false; tasSave(d); window.closeOvl(); tasbihView();
  };
}

function recordSheet(d) {
  const rows = d.sessions.length
    ? d.sessions.map(s => `<div class="kv"><span class="k">${new Date(s.at).toLocaleString('ar-EG', { day:'numeric', month:'short', hour:'2-digit', minute:'2-digit' })}</span><span class="v">${ar(s.count)} تسبيحة</span></div>`).join('')
    : '<div class="empty">لا جلسات محفوظة بعد</div>';
  const box = overlay(`
    <div class="sheethead"><h2>سجل التسبيحات</h2><button class="x" data-close>✕</button></div>
    <div class="sheetbody">${rows}
      <div class="kv"><span class="k">إجمالي التسبيحات</span><span class="v">${ar(d.total)}</span></div>
      <button class="bigbtn ghost" id="clr" style="margin-top:12rem">مسح السجل</button></div>`);
  $('#clr', box).onclick = () => { d.sessions = []; d.total = 0; tasSave(d); window.closeOvl(); tasbihView(); };
}

/* نافذة منبثقة عامة */
function overlay(inner) {
  const w = document.createElement('div');
  w.className = 'ovl';
  w.innerHTML = `<div class="ovlcard">${inner}</div>`;
  document.body.appendChild(w);
  w.addEventListener('click', e => { if (e.target === w) window.closeOvl(); });
  window.closeOvl = function () { w.remove(); };
  $$('[data-close]', w).forEach(b => b.onclick = window.closeOvl);
  return w;
}

/* ---------- مواقيت الصلاة: نفس حساب PrayerTimes.java ---------- */
var PRAYER_NAMES = ['الفجر','الظهر','العصر','المغرب','العشاء'];
var METHODS = [
  { id:'EGYPT', label:'الهيئة المصرية العامة للمساحة', fajr:19.5, isha:17.5, min:0 },
  { id:'MWL', label:'رابطة العالم الإسلامي', fajr:18.0, isha:17.0, min:0 },
  { id:'UMM_AL_QURA', label:'أم القرى — مكة المكرمة', fajr:18.5, isha:0, min:90 },
  { id:'ISNA', label:'أمريكا الشمالية — ISNA', fajr:15.0, isha:15.0, min:0 },
  { id:'KARACHI', label:'جامعة العلوم الإسلامية — كراتشي', fajr:18.0, isha:18.0, min:0 },
  { id:'DUBAI', label:'دبي', fajr:18.2, isha:18.2, min:0 },
  { id:'KUWAIT', label:'الكويت', fajr:18.0, isha:17.5, min:0 },
  { id:'TURKEY', label:'تركيا — ديانت', fajr:18.0, isha:17.0, min:0 }
];
function julianDay(y, mo, d) {
  if (mo <= 2) { y -= 1; mo += 12; }
  var a = Math.floor(y / 100), b = 2 - a + Math.floor(a / 4);
  return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (mo + 1)) + d + b - 1524.5;
}
function sunPos(jd) {
  var d = jd - 2451545.0;
  var g = ((357.529 + 0.98560028 * d) % 360) * Math.PI / 180;
  var q = (280.459 + 0.98564736 * d) % 360;
  var l = (q + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g)) * Math.PI / 180;
  var e = (23.439 - 0.00000036 * d) * Math.PI / 180;
  var dec = Math.asin(Math.sin(e) * Math.sin(l)) * 180 / Math.PI;
  var ra = Math.atan2(Math.cos(e) * Math.sin(l), Math.cos(l)) * 180 / Math.PI / 15;
  ra = ((ra % 24) + 24) % 24;
  var eqt = (q / 15 - ra) * 60;
  if (eqt > 30) eqt -= 1440;
  if (eqt < -30) eqt += 1440;
  return [dec, eqt];
}
function hourAngle(alt, lat, dec) {
  var cosH = (Math.sin(alt * Math.PI / 180) - Math.sin(lat * Math.PI / 180) * Math.sin(dec * Math.PI / 180))
    / (Math.cos(lat * Math.PI / 180) * Math.cos(dec * Math.PI / 180));
  cosH = Math.max(-1, Math.min(1, cosH));
  return Math.acos(cosH) * 180 / Math.PI / 15;
}
function minutesOf(h) { var v = Math.round(h * 60); return ((v % 1440) + 1440) % 1440; }
function prayerTimes(lat, lon, tz, y, mo, d, m) {
  var sun = sunPos(julianDay(y, mo, d));
  var dec = sun[0], eqt = sun[1];
  var noon = 12.0 + tz - lon / 15.0 - eqt / 60.0;
  var sunset = noon + hourAngle(-0.833, lat, dec);
  var fajr = noon - hourAngle(-m.fajr, lat, dec);
  var isha = m.min > 0 ? sunset + m.min / 60.0 : noon + hourAngle(-m.isha, lat, dec);
  var asrAlt = Math.atan(1.0 / (1.0 + Math.tan(Math.abs(lat - dec) * Math.PI / 180))) * 180 / Math.PI;
  var asr = noon + hourAngle(asrAlt, lat, dec);
  return [minutesOf(fajr), minutesOf(noon) + 1, minutesOf(asr), minutesOf(sunset), minutesOf(isha)];
}
function clockStr(min) {
  var h = Math.floor(min / 60) % 24, m = min % 60;
  var h12 = h % 12 === 0 ? 12 : h % 12;
  return ar(h12) + ':' + ar(m < 10 ? '0' + m : String(m)) + ' ' + (h < 12 ? 'ص' : 'م');
}
function setLoad() {
  var s = { theme:'light', notif:false, preAdhan:0, method:'EGYPT',
            place:{ n:'القاهرة', g:'القاهرة', a:30.0626, b:31.2497 }, reminders:[] };
  try { var raw = JSON.parse(localStorage.getItem('settings2') || 'null'); if (raw) s = Object.assign(s, raw); } catch (e) { }
  if (!s.place) s.place = { n:'القاهرة', g:'القاهرة', a:30.0626, b:31.2497 };
  if (!Array.isArray(s.reminders)) s.reminders = [];
  return s;
}
function setSave(s) { localStorage.setItem('settings2', JSON.stringify(s)); }
/* سرعة الأذكار: ١٫٥× افتراضيًا كما في الأندرويد، وتُحفظ مع بقية الإعدادات */
function adhSpeed() { var s = setLoad(); return (s && s.adhSpeed) || 1.5; }
function adhSetSpeed(v) { var s = setLoad(); s.adhSpeed = v; setSave(s); }

/* حجم الخط والعرض زي إعدادات الموبايل: كل المقاسات في الموقع rem، فتكبير الجذر يكبّر
   الواجهة كلها بنسبة واحدة، والحلقة تفضل بمقاسها المقفول. */
function fontScale() { var s = setLoad(); return (s && s.fontScale) || 1; }
function boldText() { var s = setLoad(); return !!(s && s.boldText); }
function applyFontScale() {
  document.documentElement.style.fontSize =
    'calc(min(100vw, 430px) / 393 * ' + fontScale() + ')';
  document.documentElement.classList.toggle('boldtext', boldText());
}

/* مقاس حلقة الخرز يُقفل مرة واحدة عند التحميل، فلا يتغيّر مع السكرول ولا مع شريط سفاري.
   في الأندرويد المقاس من ارتفاع الإطار (٢٤٠/١٤٥٦)، وهنا نفس النسبة بسقف عرض الشاشة. */
var __ringW = 0;
/* المقاس من العرض وحده. الارتفاع كان بيدخل في الحساب، وشريط سفاري بيغيّر الارتفاع
   لما يختفي أو يظهر، فالحلقة كانت بتكبر وتصغر مع السكرول واللمس. */
function lockRingSizes() {
  var w = Math.min(window.innerWidth || 393, 430);
  var adh = Math.round(w * 0.62);
  var tas = Math.round(w * 0.74);
  document.documentElement.style.setProperty('--ring-adh', adh + 'px');
  document.documentElement.style.setProperty('--ring-tas', tas + 'px');
  __ringW = w;
}
function methodOf(id) { for (var i = 0; i < METHODS.length; i++) if (METHODS[i].id === id) return METHODS[i]; return METHODS[0]; }
var notifTimers = [];
function scheduleNotifs() {
  notifTimers.forEach(function (t) { clearTimeout(t); });
  notifTimers = [];
  var s = setLoad();
  if (!s.notif || typeof Notification === 'undefined' || Notification.permission !== 'granted') return;
  var now = new Date(), tz = -now.getTimezoneOffset() / 60;
  var times = prayerTimes(s.place.a, s.place.b, tz, now.getFullYear(), now.getMonth() + 1, now.getDate(), methodOf(s.method));
  times.forEach(function (min, i) {
    var at = new Date(now.getFullYear(), now.getMonth(), now.getDate(), Math.floor(min / 60), min % 60, 0);
    var delay = at.getTime() - s.preAdhan * 60000 - Date.now();
    if (delay > 0 && delay < 86400000) {
      notifTimers.push(setTimeout(function () {
        try { new Notification('وقت ' + PRAYER_NAMES[i], { body: 'حديث اليوم جاهز في «هدي النبي ﷺ»', icon: 'icons/icon-192.png' }); } catch (e) { }
      }, delay));
    }
  });
}
function sourcesView() {
  var rows = [
    ['نصوص الأحاديث والتشكيل', [
      ['صحيح البخاري — الجامع المسند الصحيح', 'نص الأحاديث وترقيمها. طبعة دار التأصيل، القاهرة، الأولى ١٤٣٣هـ/٢٠١٢م، مراجعة على النسخة السلطانية.'],
      ['صحيح مسلم', 'نص الأحاديث وترقيمها. تحقيق محمد فؤاد عبد الباقي، مطبعة عيسى البابي الحلبي، القاهرة، ١٣٧٤هـ/١٩٥٥م.'],
      ['صحيح مسلم — ط. التركية (مشكول)', 'تشكيل المتون التي لم يشملها المشكول الأول. دار الطباعة العامرة، الأستانة، ١٣٣٤هـ.'],
      ['إرشاد الساري — نص الصحيح المشكول الموزَّع على الشرح', 'تشكيل متون البخاري التي لم يغطها مشكول التأصيل. المطبعة الكبرى الأميرية، بولاق، ١٣٠٤–١٣٠٥هـ.']
    ]],
    ['الشروح', [
      ['فتح الباري — ابن حجر العسقلاني', 'الشرح الأول للبخاري. نص رقمي من المكتبة الشاملة؛ لم تُسجَّل عندنا طبعة مطبوعة لهذا الملف.'],
      ['عمدة القاري شرح صحيح البخاري — بدر الدين العيني', 'الشرح الثاني للبخاري. نص رقمي من المكتبة الشاملة.'],
      ['إرشاد الساري لشرح صحيح البخاري — القسطلاني', 'الشرح الثالث للبخاري. المطبعة الكبرى الأميرية، بولاق، السادسة ١٣٠٤–١٣٠٥هـ.'],
      ['شرح صحيح البخاري — ابن بطال', 'الشرح الرابع للبخاري. تحقيق أبي تميم ياسر بن إبراهيم، مكتبة الرشد، الرياض، الثانية ١٤٢٣هـ/٢٠٠٣م.'],
      ['المنهاج شرح صحيح مسلم — النووي', 'الشرح الأول لمسلم. نص رقمي من المكتبة الشاملة.'],
      ['المُعْلم بفوائد مسلم — المازري', 'الشرح الثاني لمسلم. تحقيق محمد الشاذلي النيفر، الدار التونسية للنشر، الثانية ١٩٨٨م. الإدخال جارٍ.']
    ]],
    ['التخريج والفوائد وأسباب الورود', [
      ['التخريج', 'مقارنة آلية لنص الحديث مع الكتب التسعة، مع تنبيه أن غياب الرابط لا يعني عدم وجود الحديث.'],
      ['الآيات القرآنية', 'تُذكر كما وردت داخل نص الشرح المطبوع، ولم يُضف إليها نص من مصدر آخر.'],
      ['الفوائد', 'من قاعدة فوائد مشروحة بمصدرها، ولا يُعرض منها إلا ما تحقق منه.'],
      ['أسباب ورود الحديث', 'من كتب أسباب الورود، ويُذكر مصدر كل سبب معه، وما لا يُطابق حديثًا لا يُعرض.']
    ]]
  ];
  var html = topbar('مصادر التطبيق', { back: true }) + '<div class="page">';
  rows.forEach(function (group) {
    html += '<div class="sec-title">' + esc(group[0]) + '</div><div class="card" style="padding:4rem 14rem">';
    group[1].forEach(function (r, i) {
      html += '<div style="padding:10rem 0' + (i ? ';border-top:1px solid var(--line)' : '') + '">' +
        '<div style="font-weight:700">' + esc(r[0]) + '</div>' +
        '<div class="tsrc" style="margin-top:4rem">' + esc(r[1]) + '</div></div>';
    });
    html += '</div>';
  });
  html += '<div class="tsrc" style="margin-top:12rem">كل نص في التطبيق منقول من طبعة مطبوعة أو من ملف رقمي مُسمّى. ما لم تُسجَّل له طبعة مطبوعة عندنا يُقال ذلك صريحًا.</div>';
  html += '</div>';
  view.innerHTML = html;
  wireBack();
}

function settingsView() {
  var s = setLoad();
  var now = new Date(), tz = -now.getTimezoneOffset() / 60;
  var times = prayerTimes(s.place.a, s.place.b, tz, now.getFullYear(), now.getMonth() + 1, now.getDate(), methodOf(s.method));
  var html = topbar('الإعدادات', { back: false }) + '<div class="page">';
  html += '<div class="sec-title">المظهر</div><div class="card" style="padding:14rem"><div class="chips" style="margin:0">';
  [['light','فاتح'],['dark','داكن'],['system','حسب النظام']].forEach(function (p) {
    html += '<button class="chip ' + (s.theme === p[0] ? 'on' : '') + '" data-th="' + p[0] + '">' + p[1] + '</button>';
  });
  html += '</div></div>';
  html += '<div class="sec-title">حجم الخط</div><div class="card" style="padding:14rem"><div class="chips" style="margin:0">';
  [['1','عادي'],['1.15','كبير'],['1.3','أكبر']].forEach(function (p) {
    html += '<button class="chip ' + (fontScale() === parseFloat(p[0]) ? 'on' : '') + '" data-fs="' + p[0] + '">' + p[1] + '</button>';
  });
  html += '</div><div class="srow" style="padding:12rem 0 0"><span class="k">خط عريض</span>' +
    '<button class="switch ' + (boldText() ? 'on' : '') + '" id="boldtx"></button></div></div>';
  html += '<div class="sec-title">سرعة صوت الأذكار</div><div class="card" style="padding:14rem"><div class="chips" style="margin:0">';
  [1, 1.25, 1.5, 2, 2.5].forEach(function (v) {
    html += '<button class="chip ' + (adhSpeed() === v ? 'on' : '') + '" data-spd="' + v + '">×' + (v === 1 ? '1' : String(v).replace('.', '٫')) + '</button>';
  });
  html += '</div></div>';
  html += '<div class="sec-title">الإشعارات</div><div class="card">' +
    '<div class="srow"><span class="k">الإشعارات<span class="sub">إيقاف المفتاح يوقف كل التذكيرات</span></span>' +
    '<button class="switch ' + (s.notif ? 'on' : '') + '" id="notif"></button></div></div>';
  html += '<div class="sec-title">أوقات الصلاة</div><div class="card">' +
    '<div class="srow"><span class="k">المكان<span class="sub">' + esc(s.place.n + (s.place.g ? ' · ' + s.place.g : '')) + '</span></span><button class="chip" id="city">تغيير</button></div>' +
    '<div class="srow"><span class="k">موقعي الحالي</span><button class="chip" id="geo">تحديد</button></div>' +
    '<div class="srow"><span class="k">طريقة الحساب<span class="sub">' + esc(methodOf(s.method).label) + '</span></span><button class="chip" id="meth">تغيير</button></div>' +
    '<div class="srow"><span class="k">تنبيه قبل الأذان</span></div><div class="chips" style="margin:0;padding:0 14rem 14rem">';
  [0,5,10,15].forEach(function (v) {
    html += '<button class="chip ' + (s.preAdhan === v ? 'on' : '') + '" data-pre="' + v + '">' + (v === 0 ? 'بدون' : ar(v) + ' د') + '</button>';
  });
  html += '</div>';
  times.forEach(function (t, i) {
    html += '<div class="srow"><span class="k">' + PRAYER_NAMES[i] + '</span><span class="v" style="color:var(--brand);font-weight:700">' + clockStr(t) + '</span></div>';
  });
  html += '</div><div class="meta-line" style="text-align:right;margin:6rem 4rem 0">تُحسب الأوقات على جهازك دون إنترنت، والتنبيه لا يعمل إلا والصفحة مفتوحة.</div>';
  html += '<div class="sec-title">تذكيرات الحديث</div><div class="card">' +
    '<div class="srow"><span class="k">عدد التذكيرات الإضافية</span><button class="chip" id="rm">−</button>' +
    '<span class="v" style="margin:0 8rem">' + ar(s.reminders.length) + '</span><button class="chip" id="rp">+</button></div>';
  s.reminders.forEach(function (r, i) {
    html += '<div class="srow"><span class="k">تذكير ' + ar(i + 1) + '</span><input class="tin" type="time" value="' + r.time + '" data-ri="' + i + '"></div>';
  });
  html += '</div>';
  html += '<div class="sec-title">المفضلة</div><div class="card"><a class="srow" href="#/fav"><span class="k">إدارة المفضلة</span><span class="v">‹</span></a></div>';
  html += '<div class="sec-title">عن التطبيق</div><div class="card">' +
    '<div class="srow" id="shareapp"><span class="k">مشاركة التطبيق</span><span class="v">‹</span></div>' +
    '<a class="srow" href="#/sources"><span class="k">مصادر التطبيق</span><span class="v">‹</span></a>' +
    '<div class="srow" id="privacy"><span class="k">سياسة الخصوصية</span><span class="v">‹</span></div>' +
    '<div class="srow" id="about"><span class="k">معلومات التطبيق</span><span class="v">' + WEB_VERSION + '</span></div></div>' +
    '<div class="meta-line" style="margin-top:22rem">هدي النبي ﷺ · من صحيح البخاري وصحيح مسلم</div></div>';
  view.innerHTML = html;
  $$('[data-th]').forEach(function (b) { b.onclick = function () { setTheme(b.dataset.th); s.theme = b.dataset.th; setSave(s); settingsView(); }; });
  $$('[data-pre]').forEach(function (b) { b.onclick = function () { s.preAdhan = +b.dataset.pre; setSave(s); settingsView(); }; });
  $$('[data-spd]').forEach(function (b) { b.onclick = function () { adhSetSpeed(parseFloat(b.dataset.spd)); settingsView(); }; });
  $$('[data-fs]').forEach(function (b) { b.onclick = function () {
    var s2 = setLoad(); s2.fontScale = parseFloat(b.dataset.fs); setSave(s2); applyFontScale(); settingsView(); }; });
  var bt = $('#boldtx');
  if (bt) bt.onclick = function () {
    var s2 = setLoad(); s2.boldText = !s2.boldText; setSave(s2); applyFontScale(); settingsView(); };
  $('#notif').onclick = function () {
    if (s.notif) { s.notif = false; setSave(s); scheduleNotifs(); settingsView(); return; }
    if (typeof Notification === 'undefined') { toast('المتصفح لا يدعم الإشعارات'); return; }
    Notification.requestPermission().then(function (p) {
      if (p !== 'granted') { toast('الإشعارات غير مسموح بها من المتصفح'); return; }
      s.notif = true; setSave(s); scheduleNotifs(); settingsView();
    });
  };
  $('#city').onclick = function () { citySheet(s); };
  $('#geo').onclick = function () {
    if (!navigator.geolocation) { toast('المتصفح لا يدعم تحديد الموقع'); return; }
    toast('جاري تحديد الموقع…');
    navigator.geolocation.getCurrentPosition(function (pos) {
      s.place = { n: 'موقعي الحالي', g: '', a: pos.coords.latitude, b: pos.coords.longitude };
      setSave(s); settingsView();
    }, function () { toast('لم يُسمح بالوصول إلى الموقع'); }, { timeout: 8000 });
  };
  $('#meth').onclick = function () { methodSheet(s); };
  $('#rm').onclick = function () { s.reminders.pop(); setSave(s); settingsView(); };
  $('#rp').onclick = function () { if (s.reminders.length < 6) { s.reminders.push({ time: '18:00' }); setSave(s); settingsView(); } };
  $$('.tin').forEach(function (inp) { inp.onchange = function () { s.reminders[+inp.dataset.ri].time = inp.value; setSave(s); }; });
  $('#shareapp').onclick = function () {
    var url = location.origin + location.pathname;
    if (navigator.share) { navigator.share({ title: 'هدي النبي ﷺ', url: url }).catch(function () { }); }
    else { navigator.clipboard.writeText(url).then(function () { toast('تم نسخ الرابط'); }).catch(function () { toast('تعذر النسخ'); }); }
  };
  $('#privacy').onclick = function () {
    overlay('<div class="sheethead"><h2>سياسة الخصوصية</h2><button class="x" data-close>✕</button></div><div class="sheetbody"><p class="sheetnote">التطبيق يعمل بالكامل على جهازك: لا حساب، ولا إنترنت، ولا يجمع أي بيانات ولا يرسلها إلى أي جهة. المفضلة وإعدادات الإشعارات محفوظة على هاتفك فقط.</p></div>');
  };
  $('#about').onclick = function () {
    overlay('<div class="sheethead"><h2>معلومات التطبيق</h2><button class="x" data-close>✕</button></div><div class="sheetbody"><p class="sheetnote">هدي النبي ﷺ — الإصدار ' + WEB_VERSION + '</p><p class="sheetnote">مصدر البيانات: صحيح البخاري وصحيح مسلم</p><p class="sheetnote">بيانات الأحاديث من open-hadith-data (samt-qa)، رخصة البيانات CC BY 4.0. المتون والأسانيد نصوص تراثية ملك عام.</p></div>');
  };
}

/* One question on the first visit, skippable: which city's times? A man in Riyadh must not be
   handed Cairo's times without being told. The city the times are computed for is always named. */
function cityAskOnce() {
  var s = setLoad();
  try { if (localStorage.getItem('cityAsked')) return; } catch (e) { return; }
  // never over a page someone reached by a shared link: ask on the home screen only
  var h = location.hash || '';
  if (h && h !== '#/' && h !== '#') return;
  try { localStorage.setItem('cityAsked', '1'); } catch (e) { }
  var box = overlay('<div class="sheethead"><h2>أين تصلي؟</h2><button class="x" data-close>✕</button></div>' +
    '<div class="sheetbody"><p class="sheetnote">مواقيت الصلاة تُحسب لمدينتك. اختر مدينتك أو استخدم موقعك، وإن تجاوزت فالمواقيت تُحسب للقاهرة ويمكنك تغييرها من الإعدادات.</p>' +
    '<button class="bigbtn" id="askCity">اختر المدينة</button>' +
    '<button class="bigbtn ghost" id="askGeo" style="margin-top:10rem">استخدم موقعي</button>' +
    '<button class="bigbtn ghost" id="askSkip" style="margin-top:10rem">تجاوز</button></div>');
  $('#askCity', box).onclick = function () { window.closeOvl(); citySheet(s); };
  $('#askGeo', box).onclick = function () {
    window.closeOvl();
    if (!navigator.geolocation) { toast('المتصفح لا يدعم تحديد الموقع'); return; }
    toast('جاري تحديد الموقع…');
    navigator.geolocation.getCurrentPosition(function (pos) {
      s.place = { n: 'موقعي الحالي', g: '', a: pos.coords.latitude, b: pos.coords.longitude };
      setSave(s); toast('تم تحديد موقعك'); route();
    }, function () { toast('لم يُسمح بالوصول إلى الموقع'); }, { timeout: 8000 });
  };
  $('#askSkip', box).onclick = function () { window.closeOvl(); };
}

function methodSheet(s) {
  var box = overlay('<div class="sheethead"><h2>طريقة الحساب</h2><button class="x" data-close>✕</button></div><div class="sheetbody">' +
    METHODS.map(function (m) { return '<div class="dhikr ' + (s.method === m.id ? 'on' : '') + '" data-m="' + m.id + '"><div class="col"><div class="dt">' + esc(m.label) + '</div></div></div>'; }).join('') + '</div>');
  $$('[data-m]', box).forEach(function (el) { el.onclick = function () { s.method = el.dataset.m; setSave(s); window.closeOvl(); settingsView(); }; });
}
var CITIES = null;
function citySheet(s) {
  if (CITIES) return cityList(s);
  fetch('data/cities.json').then(function (r) { return r.json(); }).then(function (d) { CITIES = d.places || []; cityList(s); })
    .catch(function () { CITIES = []; cityList(s); });
}
function cityList(s) {
  var box = overlay('<div class="sheethead"><h2>اختيار مدينة</h2><button class="x" data-close>✕</button></div><input class="sheetsearch" id="cq" placeholder="ابحث عن مدينة"><div class="sheetlist" id="cl"></div>');
  function fill() {
    var q = norm($('#cq', box).value);
    var hits = CITIES.filter(function (c) { return !q || norm(c.n).indexOf(q) >= 0 || norm(c.g || '').indexOf(q) >= 0; }).slice(0, 60);
    $('#cl', box).innerHTML = hits.length ? hits.map(function (c) {
      return '<div class="dhikr" data-n="' + esc(c.n) + '" data-g="' + esc(c.g || '') + '" data-a="' + c.a + '" data-b="' + c.b + '"><div class="col"><div class="dt">' + esc(c.n) + '</div><div class="ds">' + esc(c.g || '') + '</div></div></div>';
    }).join('') : '<div class="empty">لا مدينة بهذا الاسم</div>';
    $$('#cl .dhikr', box).forEach(function (el) {
      el.onclick = function () {
        s.place = { n: el.dataset.n, g: el.dataset.g, a: +el.dataset.a, b: +el.dataset.b };
        setSave(s); window.closeOvl(); settingsView();
      };
    });
  }
  $('#cq', box).oninput = fill;
  fill();
}

/* ---------------------------------------------------------------- الأذكار
   قسم الأذكار في نسخة الويب: مكتبة، أبواب، وشاشة ذكر واحدة بعدّاد خرز.
   كل النصوص تُقرأ من data/adhkar.json نفسه الذي يقرأه تطبيق الأندرويد، ولا
   يُكتب هنا أي نص ديني. العدّاد يُحفظ في localStorage لكل يوم على حدة. */

var ADHKAR = null, adhkarPending = null, adhChainNext = null;

function loadAdhkar() {
  if (!adhkarPending) {
    adhkarPending = fetch('data/adhkar.json')
      .then(function (r) { return r.json(); })
      .then(function (d) { ADHKAR = d; return d; });
  }
  return adhkarPending;
}

function adhDayKey() {
  var d = new Date(), m = d.getMonth() + 1, day = d.getDate();
  return d.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
}
function adhStore() {
  try { return JSON.parse(localStorage.getItem('adhkar_done') || '{}'); } catch (e) { return {}; }
}
function adhPut(a) {
  var keys = Object.keys(a).sort();
  while (keys.length > 400) delete a[keys.shift()];
  localStorage.setItem('adhkar_done', JSON.stringify(a));
}
function adhTaps(id) {
  var day = adhStore()[adhDayKey()] || {};
  return day[id] || 0;
}
function adhSetTaps(id, taps) {
  var a = adhStore(), k = adhDayKey();
  a[k] = a[k] || {};
  if (taps > 0) a[k][id] = taps; else delete a[k][id];
  adhPut(a);
}
function adhDoneToday() {
  var day = adhStore()[adhDayKey()] || {}, n = 0;
  Object.keys(day).forEach(function (id) { if (day[id] > 0) n++; });
  return n;
}

/* عدد التكرار من نص الكتاب، بنفس قواعد Adhkar.parseTarget في الأندرويد:
   لا هدف حين يذكر الكتاب عددين («عشر مرات، أو مرة عند الكسل»). */
var ADH_W = null;
function adhNorm(s) {
  return String(s == null ? '' : s)
    .replace(/[\u064B-\u0652\u0670\u0640]/g, '')
    .replace(/[\u0623\u0625\u0622]/g, '\u0627')
    .replace(/\u0649/g, '\u064A')
    .replace(/\u0629/g, '\u0647');
}
function adhWords() {
  if (ADH_W) return ADH_W;
  ADH_W = {};
  function w(kind, value, words) {
    for (var i = 0; i < words.length; i++) ADH_W[adhNorm(words[i])] = { k: kind, v: value };
  }
  w(1, 1, ['واحدة', 'أحد', 'إحدى']);
  w(1, 2, ['مرتين', 'مرتان', 'اثنتين', 'اثنتان', 'اثنين']);
  w(1, 3, ['ثلاث', 'ثلاثا', 'ثلاثة']);
  w(1, 4, ['أربع', 'أربعا', 'أربعة']);
  w(1, 5, ['خمس', 'خمسا', 'خمسة']);
  w(1, 6, ['ست', 'ستا', 'ستة']);
  w(1, 7, ['سبع', 'سبعا', 'سبعة']);
  w(1, 8, ['ثمان', 'ثماني', 'ثمانيا', 'ثمانية']);
  w(1, 9, ['تسع', 'تسعا', 'تسعة']);
  w(1, 10, ['عشر', 'عشرة', 'عشرا']);
  w(2, 20, ['عشرون']);
  w(2, 30, ['ثلاثين']);
  w(2, 40, ['أربعين']);
  w(2, 50, ['خمسين']);
  w(2, 60, ['ستين']);
  w(2, 70, ['سبعين']);
  w(2, 80, ['ثمانين']);
  w(2, 90, ['تسعين']);
  w(3, 100, ['مائة', 'مئة']);
  w(3, 200, ['مائتين']);
  w(4, 1000, ['ألف']);
  return ADH_W;
}
function adhTarget(txt) {
  if (!txt) return 0;
  adhWords();
  var toks = adhNorm(txt).split(/[^\u0621-\u064A]+/);
  for (var i = 0; i < toks.length - 1; i++) {
    if (toks[i] === 'ث' && toks[i + 1].indexOf('لاث') === 0) {
      toks[i] = 'ثلاث';
      toks[i + 1] = toks[i + 1].slice(4);
    }
  }
  for (var j = 0; j < toks.length; j++) if (toks[j] === 'او') return 0;
  var u = 0, t = 0, h = 0, th = 0;
  toks.forEach(function (tok) {
    if (!tok) return;
    var k = tok;
    if (!ADH_W[k] && k.charAt(0) === 'و' && k.length > 1) k = k.slice(1);
    var e = ADH_W[k];
    if (!e) return;
    if (e.k === 1) u = Math.max(u, e.v);
    else if (e.k === 2) t = Math.max(t, e.v);
    else if (e.k === 3) h = Math.max(h, e.v);
    else th = Math.max(th, e.v);
  });
  return th * 1000 + h + t + u;
}

/* العدد كما في الأصل: الرقم المخزّن، وإلا القوس اللي فيه «مرة/مرات» جوه نص الذكر،
   وإلا مرة واحدة لكل ذكر. سطر تعليمات أو ختام مالوش عدّاد. نفس ترتيب Adhkar.java */
function adhBuried(text) {
  if (!text) return null;
  // القوس الأول اللي فيه عدد هو العدد (زي الأندرويد): آخر قوس كان بياخد البديل
  // («أو مرة واحدة عند الكسل») فيقرأ العدد واحدًا في مواضع عدّها مائة.
  var re = /\(([^()]*)\)/g, m;
  while ((m = re.exec(text))) {
    if (adhIsRep(m[1]) || /[0-9\u0660-\u0669]/.test(m[1])) return m[1];
  }
  var close = text.lastIndexOf(')');
  if (close > 0) {
    var open = text.lastIndexOf('(', close);
    if (open >= 0 && adhIsRep(text.slice(open + 1, close))) return text.slice(open + 1, close);
  }
  var br = text.indexOf(']');
  if (br > 0) {
    var bo = text.lastIndexOf('[', br);
    if (bo >= 0 && adhIsRep(text.slice(bo + 1, br))) return text.slice(bo + 1, br);
  }
  return null;
}
function adhIsRep(s) {
  var n = adhNorm(s);
  return n.indexOf('مره') > -1 || n.indexOf('مرات') > -1 || n.indexOf('مرتين') > -1;
}
function adhRecordTarget(a) {
  var t = 0;
  var c = a.count;
  if (typeof c === 'number') t = Math.round(c);
  else if (c != null && String(c).replace(/[^0-9\u0660-\u0669]/g, '') !== '') {
    t = adhTarget(String(c).replace(/[^0-9\u0660-\u0669]/g, ''));
  }
  if (!t) t = adhTarget(a.count);
  if (!t) t = adhTarget(adhBuried(a.text));
  if (!t && a.type !== 'instruction' && a.type !== 'closing') t = 1;
  return t;
}

/* حلقة الخرز: نفس هندسة BeadRing.java المعتمدة (٣٣ حبة، فاصل ذهبي كل ١١،
   هالة على الحبة الحالية، الشرابة أسفل الحلقة). المقاس نسبةً من عرض الشاشة
   كما في الموك المعتمد. */
var ADH_BOX = 140;
function adhRingSvg(taps, target, done) {
  var N = 33, BOX = ADH_BOX, C = BOX / 2;
  var R = C - BOX * 0.0955;
  var beadR = Math.PI * R / N * 0.96, sepR = beadR * 1.28;
  var filled = done ? N : (taps % N || (taps > 0 ? N : 0));
  var out = '<svg viewBox="0 0 ' + BOX + ' ' + BOX + '" aria-hidden="true">';
  if (done) out += '<circle cx="' + C + '" cy="' + C + '" r="' + (R + sepR * 0.9).toFixed(2) +
    '" fill="none" stroke="var(--gold)" stroke-opacity=".42" stroke-width="2"/>';
  for (var i = 0; i < N; i++) {
    var a = -Math.PI / 2 + 2 * Math.PI * i / N;
    var x = C + Math.cos(a) * R, y = C + Math.sin(a) * R;
    if (i % 11 === 10) {
      out += '<circle cx="' + x.toFixed(2) + '" cy="' + y.toFixed(2) + '" r="' + sepR.toFixed(2) +
        '" fill="var(--gold)"/>';
      continue;
    }
    var on = i < filled, cur = !done && i === filled - 1;
    if (cur) out += '<circle cx="' + x.toFixed(2) + '" cy="' + y.toFixed(2) + '" r="' +
      (beadR * 1.85).toFixed(2) + '" fill="rgba(242,203,85,.26)"/>';
    var fill = (cur || done) ? '#FFE9A8' : (on ? '#B98BF0' : '#8B5CD6');
    var rim = (cur || done) ? 'var(--gold)' : 'rgba(255,255,255,.35)';
    out += '<circle cx="' + x.toFixed(2) + '" cy="' + y.toFixed(2) + '" r="' + beadR.toFixed(2) +
      '" fill="' + fill + '" stroke="' + rim + '" stroke-width="1"/>';
    out += '<circle cx="' + (x - beadR * 0.3).toFixed(2) + '" cy="' + (y - beadR * 0.34).toFixed(2) +
      '" r="' + (beadR * 0.34).toFixed(2) + '" fill="rgba(255,255,255,.75)"/>';
  }
  return out + '</svg>';
}
function adhRingMid(taps, target, done) {
  var shown = ar(taps);                     // «٠ من ٧» من أول لحظة، زي الأندرويد
  var mark = done ? '<div class="adh-mark">تم بفضل الله</div>' : '';
  return '<div class="adh-mid-in">' +
    '<div class="adh-num">' + shown + '</div>' +
    (target > 0 ? '<div class="adh-of">من ' + ar(target) + '</div>' : '') + mark + '</div>';
}

/* ---------------------------------------------------------------- المكتبة */
/* نفس تقسيم الأبواب في Adhkar.java (themeOf): لا نجمع أبوابًا من عندنا */
var ADH_THEMES = {
  'النوم': [1, 28, 29, 30, 31],
  'الصلاة': [8, 9, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 32, 33],
  'الصباح والمساء': [27],
  'الطعام': [68, 69, 70, 71, 72, 73, 74, 75, 76],
  'السفر': [95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105],
  'المرض والموت': [48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 124],
  'المناسبات': [2, 3, 4, 5, 6, 7, 10, 11, 47, 77, 78, 79, 80, 81, 84, 85, 86, 87, 88, 89, 90,
    91, 92, 93, 94, 108, 109, 110, 115, 116, 117, 118, 119, 120, 121, 122, 123],
  'الأدعية والذكر': [34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 61, 62, 63, 64, 65, 66,
    67, 82, 83, 106, 107, 111, 112, 113, 114, 125, 126, 127, 128, 129, 130, 131, 132]
};

async function adhkarView() {
  var d = await loadAdhkar();
  var chs = d.chapters || [], recs = d.adhkar || [];
  function nOf(num) { var n = 0; recs.forEach(function (a) { if (a.chapter === num) n++; }); return n; }
  var sabN = nOf(27);
  var done = adhDoneToday();
  var TILES = [
    ['أذكار الصباح', 'adhkar_tile_sun.png', '#/adhkar/c/27/m'],
    ['أذكار المساء', 'adhkar_tile_moon.png', '#/adhkar/c/27/e'],
    ['أذكار النوم', 'adhkar_tile_bed.png', '#/adhkar/t/' + encodeURIComponent('النوم')],
    ['أذكار بعد الصلاة', 'adhkar_tile_mosque.png', '#/adhkar/t/' + encodeURIComponent('الصلاة')],
    ['أذكار متنوعة', 'adhkar_tile_beads.png', '#/adhkar/all'],
    ['الأدعية والأذكار', 'adhkar_tile_hands.png', '#/adhkar/t/' + encodeURIComponent('الأدعية والذكر')]
  ];
  var tiles = TILES.map(function (t) {
    return '<a class="lib-card" href="' + t[2] + '">' +
      '<img src="icons/' + t[1] + '" alt=""><span>' + t[0] + '</span></a>';
  }).join('');
  var rows = chs.map(function (c) {
    return '<a class="adh-ch" href="#/adhkar/c/' + c.num + '">' +
      '<span class="n">' + ar(c.num) + '</span>' +
      '<span class="t">' + esc(c.title) + '</span>' +
      '<span class="c">' + ar(nOf(c.num)) + '</span></a>';
  }).join('');
  view.innerHTML =
    '<div class="lib">' +
      '<div class="lib-tt">مكتبة الأذكار</div>' +
      '<div class="lib-sub">كن دائم الذكر واطمئن قلبك</div>' +
      '<div class="lib-rule"></div>' +
      '<div class="lib-hero"><img src="icons/header.webp" alt=""></div>' +
      '<div class="lib-search"><img src="icons/i3_search.png" alt="">' +
        '<input id="adhq" placeholder="ابحث عن ذكر…"></div>' +
      '<div class="lib-grid" id="libg">' + tiles + '</div>' +
      '<a class="lib-day" href="#/adhkar/c/27">' +
        '<img src="icons/i3_calendar_clock.png" alt="">' +
        '<span class="d1">أذكار اليوم</span>' +
        '<span class="d2">' + (done > 0 ? ('أنجزت ' + ar(done) + ' من ' + ar(sabN)) : ('معنى نعيشه مع ذكر الله')) + '</span>' +
      '</a>' +
      '<div class="adh-list" id="adhl" hidden>' + rows + '</div>' +
    '</div>';
  var box = $('#adhq');
  box.oninput = function () {
    var q = norm(box.value);
    var list = $('#adhl');
    list.hidden = !q;
    $('#libg').hidden = !!q;
    if (!q) return;
    $$('#adhl .adh-ch').forEach(function (el) {
      var hit = norm(el.querySelector('.t').textContent).indexOf(q) >= 0;
      el.style.display = hit ? '' : 'none';
    });
  };
}

/* باب واحد من قائمة أبواب مجموعة معيّنة */
async function adhkarTheme(theme) {
  var d = await loadAdhkar();
  var nums = ADH_THEMES[theme] || [];
  var recs = d.adhkar || [];
  function nOf(num) { var n = 0; recs.forEach(function (a) { if (a.chapter === num) n++; }); return n; }
  var rows = (d.chapters || []).filter(function (c) { return nums.indexOf(c.num) >= 0; })
    .map(function (c) {
      return '<a class="adh-ch" href="#/adhkar/c/' + c.num + '">' +
        '<span class="n">' + ar(c.num) + '</span>' +
        '<span class="t">' + esc(c.title) + '</span>' +
        '<span class="c">' + ar(nOf(c.num)) + '</span></a>';
    }).join('');
  view.innerHTML = topbar(theme) + '<div class="adh-body"><div class="adh-list">' + rows + '</div></div>';
  wireBack();
}

/* كل الأبواب */
async function adhkarAll() {
  var d = await loadAdhkar();
  var recs = d.adhkar || [];
  function nOf(num) { var n = 0; recs.forEach(function (a) { if (a.chapter === num) n++; }); return n; }
  var rows = (d.chapters || []).map(function (c) {
    return '<a class="adh-ch" href="#/adhkar/c/' + c.num + '">' +
      '<span class="n">' + ar(c.num) + '</span>' +
      '<span class="t">' + esc(c.title) + '</span>' +
      '<span class="c">' + ar(nOf(c.num)) + '</span></a>';
  }).join('');
  view.innerHTML = topbar('كل الأبواب') + '<div class="adh-body"><div class="adh-list">' + rows + '</div></div>';
  wireBack();
}


/* معاينة الصف: أول الذكر لا آخره، وتُقصّ عند نهاية كلمة لا في وسطها (نفس قاعدة الأندرويد) */
function adhPreview(s) {
  var t = String(s == null ? '' : s).replace(/\s+/g, ' ').trim();
  if (t.length <= 110) return t;
  var cut = t.lastIndexOf(' ', 110);
  if (cut < 55) cut = 110;
  return t.slice(0, cut).trim() + ' …';
}
var ADH_COUNT_WORDS = { '1': 'مرَّةً واحدةً', '2': 'مرَّتين', '3': 'ثلاثَ مرَّاتٍ', '4': 'أربعَ مرَّاتٍ',
  '5': 'خمسَ مرَّاتٍ', '6': 'ستَّ مرَّاتٍ', '7': 'سبعَ مرَّاتٍ', '8': 'ثمانيَ مرَّاتٍ',
  '9': 'تسعَ مرَّاتٍ', '10': 'عشرَ مرَّاتٍ' };
/* العدد كما يُعرض: رقم مجرّد يتحوّل كلامًا عربيًا، والصيغة المطبوعة تفضل كما هي */
function adhCountLabel(a) {
  var c = a && a.count;
  if (c == null || String(c).trim() === '') return '';
  var t = String(c).trim();
  if (/^[0-9]+$/.test(t)) return ADH_COUNT_WORDS[t] || ar(parseInt(t, 10));
  return t;
}

/* ---------------------------------------------------------------- باب */
async function adhkarChapter(num, seg) {
  var d = await loadAdhkar();
  var filter = adhListFilter(seg || '');
  var ch = null, recs = [];
  (d.chapters || []).forEach(function (c) { if (c.num === num) ch = c; });
  (d.adhkar || []).forEach(function (a) {
    if (a.chapter !== num) return;
    if (filter === 'morning' && !a.morning) return;
    if (filter === 'evening' && !a.evening) return;
    recs.push(a);
  });
  if (!ch) { location.hash = '#/adhkar'; return; }
  var rows = recs.map(function (a, i) {
    var t = adhRecordTarget(a), taps = adhTaps(a.id), done = t > 0 ? taps >= t : taps > 0;
    return '<a class="adh-row' + (done ? ' done' : '') + '" href="#/adhkar/d/' + encodeURIComponent(a.id) + (seg ? '/' + seg : '') + '">' +
      '<span class="n">' + ar(i + 1) + '</span>' +
      '<span class="tx"><span class="t">' + esc(adhPreview(adhTextOf(a, filter))) + '</span>' +
      (adhCountLabel(a) ? '<span class="cnt">' + esc(adhCountLabel(a)) + '</span>' : '') + '</span>' +
      (done ? '<span class="ok">✓</span>' : '') + '</a>';
  }).join('');
  var opening = (d.chapter_openings || {})[String(num)] || '';
  view.innerHTML = topbar(ch.title) +
    (opening ? '<div class="adh-open">' + esc(opening) + '</div>' : '') +
    '<div class="adh-body adh-rows">' + rows + '</div>';
  wireBack();
}

/* ---------------------------------------------------------------- ذكر واحد */
async function adhkarDhikr(id, seg) {
  var d = await loadAdhkar();
  var filter = adhListFilter(seg || '');
  var recs = d.adhkar || [], a = null;
  recs.forEach(function (x) { if (x.id === id) a = x; });
  if (!a) { location.hash = '#/adhkar'; return; }
  var sib = recs.filter(function (x) {
    if (x.chapter !== a.chapter) return false;
    if (filter === 'morning') return !!x.morning;
    if (filter === 'evening') return !!x.evening;
    return true;
  });
  var i = sib.indexOf(a);
  var prev = i > 0 ? sib[i - 1] : null, next = i >= 0 && i < sib.length - 1 ? sib[i + 1] : null;
  var t = adhRecordTarget(a);
  view.innerHTML = topbar(a.chapter_title || 'الأذكار') +
    '<div class="adh-card">' +
      '<div class="adh-text">' + esc(adhTextOf(a, filter)) + '</div>' +
      (a.evening_text && filter !== 'evening' ? '<div class="adh-eve"><div class="et">' + esc(a.evening_text) + '</div>' +
        '<div class="es">صيغة المساء — من الأصل المطبوع</div></div>' : '') +
      (a.reference ? '<div class="adh-hair"></div><div class="adh-src" id="src"><b>المصدر</b>' +
        '<span class="t">' + esc(a.reference) + '</span><span class="cv">▾</span></div>' : '') +
    '</div>' +
    '<div class="adh-mid">' +
      '<button class="adh-cbtn" id="share"><span class="d"><img src="icons/i3_share.png" alt=""></span><span>مشاركة</span></button>' +
      (t > 0
        ? '<div class="adh-ringwrap">' +
            '<button class="adh-ring" id="ring" aria-label="عدّ الذكر"></button>' +
            '<div class="adh-remain" id="remain"></div>' +
          '</div>'
        : '<div class="adh-ringwrap nocount"></div>') +
      '<button class="adh-cbtn" id="listen"><span class="d"><img src="icons/i3_volume_on.png" alt=""></span><span>استمع للذكر</span></button>' +
    '</div>' +
    '<div class="adh-credit">التسجيلات: محمد جمعة — أوبن دُعاء · رخصة المشاع الإبداعي ٤٫٠</div>' +
    '<button class="adh-donebtn" id="finish">تم التسبيح</button>' +
    '<div class="adh-nav">' +
      (next ? '<a class="nb" href="#/adhkar/d/' + encodeURIComponent(next.id) + '">التالي<span class="cv">‹</span></a>'
            : '<span class="nb off">التالي</span>') +
      (prev ? '<a class="nb" href="#/adhkar/d/' + encodeURIComponent(prev.id) + '"><span class="cv">›</span>السابق</a>'
            : '<span class="nb off">السابق</span>') +
    '</div>';

  function chapterDone() {
    var all = recs.filter(function (x) { return x.chapter === a.chapter; });
    var seen = false;
    for (var k = 0; k < all.length; k++) {
      var tt = adhRecordTarget(all[k]);
      if (tt <= 0) continue;
      seen = true;
      if (adhTaps(all[k].id) < tt) return false;
    }
    return seen;
  }
  function showDone() {
    if (document.getElementById('adhdone')) return;
    var wrap = document.createElement('div');
    wrap.id = 'adhdone';
    wrap.className = 'adh-done-scrim';
    wrap.innerHTML = '<div class="adh-done-card">' +
      '<div class="dc-t">تم بفضل الله</div>' +
      '<div class="dc-s">أتممت ' + esc(a.chapter_title || 'الأذكار') + '</div>' +
      '<button class="dc-b" id="dcok">حسنًا</button></div>';
    document.body.appendChild(wrap);
    document.getElementById('dcok').onclick = function () { wrap.remove(); };
  }

  function paint() {
    if (t <= 0) return;                       // no count: no ring to paint
    var taps = adhTaps(a.id), done = taps >= t;
    $('#ring').innerHTML = adhRingSvg(taps, t, done) + adhRingMid(taps, t, done);
    $('#remain').innerHTML = done ? '' : ('باقي ' + ar(Math.max(0, t - taps)));
  }
  paint();

  if (t > 0) $('#ring').onclick = function () {
    var taps = adhTaps(a.id) + 1;
    if (taps > t) taps = 1;                   // a finished round starts over on the next tap
    adhSetTaps(a.id, taps);
    paint();
    if (chapterDone()) showDone();
  };
  $('#share').onclick = function () {
    var txt = adhTextOf(a, filter) + (a.reference ? '\n\nالمصدر: ' + a.reference : '') + '\n\n— من تطبيق هدي النبي ﷺ';
    if (navigator.share) { navigator.share({ text: txt }).catch(function () {}); }
    else if (navigator.clipboard) {
      navigator.clipboard.writeText(txt).then(function () { toast('تم نسخ الذكر'); },
        function () { toast('تعذر النسخ'); });
    } else toast('المشاركة غير متاحة في هذا المتصفح');
  };
  // ---- الصوت: تشغيل/وقف بنفس الزرار، بسرعة الإعداد (١٫٥ افتراضيًا)، ويكرّر بعدد الذكر
  // ثم ينتقل للذكر اللي بعده في نفس الباب، زي التشغيل المتصل في الأندرويد
  var audioEl = null;
  function setListen(on) {
    var b = $('#listen');
    if (!b) return;
    b.classList.toggle('playing', on);
    b.innerHTML = '<span class="d"><img src="icons/' + (on ? 'i3_stop.png' : 'i3_volume_on.png') +
      '" alt=""></span><span>' + (on ? 'إيقاف' : 'استمع للذكر') + '</span>';
  }
  function stopAudio() {
    if (audioEl) { audioEl.onended = null; audioEl.onerror = null; audioEl.pause(); audioEl = null; }
    setListen(false);
  }
  function startAudio() {
    var srcUrl = adhAudioOf(a, filter);
    if (!srcUrl) { toast('لا يوجد تسجيل صوتي لهذا الذكر بعد'); return; }
    stopAudio();
    var want = Math.max(1, t), said = 0;
    audioEl = new Audio(srcUrl);
    // لوحة الوسائط في iOS/أندرويد تعرض الذكر اللي بيتشغّل، والدوسة عليها ترجّع لنفس الكارت
    if ('mediaSession' in navigator) {
      try {
        navigator.mediaSession.metadata = new window.MediaMetadata({
          title: (adhTextOf(a, filter) || '').slice(0, 60),
          artist: 'هدي النبي ﷺ — أذكار',
          album: a.chapter_title || 'الأذكار'
        });
        navigator.mediaSession.setActionHandler('pause', function () { stopAudio(); });
        navigator.mediaSession.setActionHandler('play', function () { startAudio(); });
        navigator.mediaSession.setActionHandler('stop', function () { stopAudio(); });
        if (next) {
          navigator.mediaSession.setActionHandler('nexttrack', function () {
            location.hash = '#/adhkar/d/' + encodeURIComponent(next.id);
          });
        }
        if (prev) {
          navigator.mediaSession.setActionHandler('previoustrack', function () {
            location.hash = '#/adhkar/d/' + encodeURIComponent(prev.id);
          });
        }
      } catch (e) { }
    }
    audioEl.playbackRate = adhSpeed();
    audioEl.preservesPitch = true;
    audioEl.webkitPreservesPitch = true;
    audioEl.onended = function () {
      said++;
      if (said < want && audioEl) {
        try { audioEl.currentTime = 0; audioEl.play().catch(function () { }); } catch (e) { stopAudio(); }
        return;
      }
      stopAudio();
      if (next) {
        adhChainNext = next.id;
        location.hash = '#/adhkar/d/' + encodeURIComponent(next.id);
      }
    };
    audioEl.onerror = function () { stopAudio(); toast('تعذر تشغيل التسجيل'); };
    setListen(true);
    var pr = audioEl.play();
    if (pr && pr.catch) pr.catch(function () { stopAudio(); toast('المتصفح منع التشغيل — اضغط مرة تانية'); });
  }
  $('#listen').onclick = function () { if (audioEl) stopAudio(); else startAudio(); };
  if (adhChainNext === a.id) { adhChainNext = null; setTimeout(startAudio, 60); }
  $('#finish').onclick = function () {
    var taps = adhTaps(a.id);
    adhSetTaps(a.id, t > 0 ? Math.max(taps, t) : Math.max(1, taps));
    toast('تم التسبيح');
    if (next) setTimeout(function () { location.hash = '#/adhkar/d/' + encodeURIComponent(next.id); }, 320);
    else paint();
  };
  var src = $('#src');
  if (src) src.onclick = function () { src.classList.toggle('open'); };
  wireBack();
}

/* القائمة: '' = الباب كله، 'm' = الصباح، 'e' = المساء (نفس تقسيم الأندرويد) */
function adhListFilter(v) { return v === 'm' ? 'morning' : v === 'e' ? 'evening' : null; }
function adhTextOf(a, filter) {
  if (filter === 'evening' && a.evening_text && String(a.evening_text).trim()) return a.evening_text;
  return a.text;
}
function adhAudioOf(a, filter) {
  if (filter === 'evening') {
    if (a.evening_audio && String(a.evening_audio).trim()) return a.evening_audio;
    if (a.evening_text && String(a.evening_text).trim()) return null;
  }
  return a.audio || null;
}
function adhHasAudioFor(a, filter) { return !!adhAudioOf(a, filter); }

async function adhkarRoute(parts) {
  if (parts[1] === 'c' && parts[2]) return adhkarChapter(parseInt(parts[2], 10), parts[3] || '');
  if (parts[1] === 'd' && parts[2]) return adhkarDhikr(decodeURIComponent(parts[2]), parts[3] || '');
  if (parts[1] === 't' && parts[2]) return adhkarTheme(decodeURIComponent(parts[2]));
  if (parts[1] === 'all') return adhkarAll();
  return adhkarView();
}

const TABS = { '':'home', home:'home', search:'search', fav:'fav', adhkar:'adhkar', settings:'settings', more:'settings' };

async function route() {
  const h = location.hash || '#/home';
  const parts = h.slice(2).split('/');
  const tab = TABS[parts[0]] || '';
  $$('#tabs a').forEach(a => a.classList.toggle('on', a.dataset.tab === tab));
  try {
    if (parts[0] === '' || parts[0] === 'home') await home();
    else if (parts[0] === 'book') await book(parts[1]);
    else if (parts[0] === 'kitab') await kitab(parts[1], parts[2]);
    else if (parts[0] === 'bab') await bab(parts[1], parts[2], parts[3]);
    else if (parts[0] === 'hadith') await hadith(decodeURIComponent(parts.slice(1).join('/')));
    else if (parts[0] === 'search') {
      if (parts[1]) state.query = decodeURIComponent(parts.slice(1).join('/'));
      searchView();
    }
    else if (parts[0] === 'fav') await favView();
    else if (parts[0] === 'topics') await topics();
    else if (parts[0] === 'topic') await topicChapters(decodeURIComponent(parts[1]));
    else if (parts[0] === 'wird') await wird();
    else if (parts[0] === 'tasbih') tasbihView();
    else if (parts[0] === 'settings' || parts[0] === 'more') settingsView();
    else if (parts[0] === 'adhkar') await adhkarRoute(parts);
    else if (parts[0] === 'sources') sourcesView();
    else await home();
  } catch (e) {
    view.innerHTML = '<div class="empty"><div class="t">تعذر تحميل البيانات</div>تحقق من الاتصال ثم أعد المحاولة</div>';
    const spx = document.getElementById('splash'); if (spx) spx.remove();
    console.error(e);
  }
  window.scrollTo(0, 0);
  if (typeof scheduleNotifs === 'function') scheduleNotifs();
  const sp = document.getElementById('splash');
  if (sp) { sp.classList.add('gone'); setTimeout(() => sp.remove(), 400); }
}

lockRingSizes();
applyFontScale();
window.addEventListener('orientationchange', function () {
  // الدوران يغيّر العرض فعلًا؛ أما ارتفاع شريط سفاري فلا يحرّك الحلقة
  if (Math.min(window.innerWidth || 393, 430) !== __ringW) lockRingSizes();
});
window.addEventListener('hashchange', route);
applyTheme();
route();
setTimeout(cityAskOnce, 900);

function drawCard(canvas, h, collName) {
  return window.__drawCard(canvas, h, collName);
}

if ('serviceWorker' in navigator) {
  navigator.serviceWorker.register('sw.js').catch(() => {});
}
