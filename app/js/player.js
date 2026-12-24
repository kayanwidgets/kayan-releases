/* مشغّل التلاوة — مصدر الصوت: mp3quran.net (سورة كاملة) و islamic.network (آية بآية) */
window.Player = (function () {
  const AU = new Audio();
  AU.preload = 'metadata';
  let mode = 'surah';
  let surah = 2;
  let ayahKey = '2:1';
  const reciterKey = () => (window.Engine && Engine.settings().reciter) || (window.AUDIO && AUDIO.default) || 'husary';
  let loop = false;
  const speeds = [1, 0.75, 1.25, 1.5];
  let si = 0;

  function fmt(s) {
    if (!isFinite(s) || s < 0) s = 0;
    const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), x = Math.floor(s % 60);
    const mm = String(m).padStart(2, '0'), ss = String(x).padStart(2, '0');
    return h ? h + ':' + mm + ':' + ss : mm + ':' + ss;
  }

  function urlFor() {
    const r = reciterKey();
    if (mode === 'ayah') {
      const g = ayahKey.indexOf('g:') === 0 ? +ayahKey.slice(2) : null;
      return g && window.AUDIO ? AUDIO.ayahUrl(r, g) : '';
    }
    return window.AUDIO ? AUDIO.surahUrl(r, surah) : '';
  }

  function load(play) {
    const u = urlFor();
    if (!u) return;
    AU.src = u;
    AU.loop = loop;
    AU.playbackRate = speeds[si];
    if (play) AU.play().catch(() => {});
  }

  function playSurah(s, on) {
    mode = 'surah';
    if (s) surah = s;
    load(on !== false);
  }

  function playAyah(key, on) {
    mode = 'ayah';
    ayahKey = key;
    load(on !== false);
  }

  /* تشغيل آية برقمها العام في المصحف (١..٦٢٣٦) */
  function playGlobal(g, on) {
    mode = 'ayah';
    ayahKey = 'g:' + g;
    AU.src = window.AUDIO ? AUDIO.ayahUrl(reciterKey(), g) : '';
    AU.loop = loop;
    AU.playbackRate = speeds[si];
    if (on !== false) AU.play().catch(() => {});
  }

  /* القارئ المختار: لو مش متاح آية بآية (البنا) بنقرأ بالحصري وبنقول للمستخدم */
  function reciterInfo() {
    const k = reciterKey();
    const R = (window.AUDIO && AUDIO.reciters) || {};
    const r = R[k] || {};
    return { key: k, name: r.name || '', short: r.short || '', riwayah: r.riwayah || '',
      ayahOk: !!(window.AUDIO && AUDIO.canAyah(k)) };
  }

  function toggle() {
    if (!AU.src) { load(false); }
    if (AU.paused) AU.play().catch(() => {}); else AU.pause();
    return !AU.paused;
  }

  function seek(delta) {
    if (!AU.duration) return;
    AU.currentTime = Math.max(0, Math.min(AU.duration, AU.currentTime + delta));
  }

  function seekTo(ratio) {
    if (!AU.duration) return;
    AU.currentTime = Math.max(0, Math.min(1, ratio)) * AU.duration;
  }

  /* ── ربط شاشة الاستماع ── */
  let auBound = false;
  function bindListen(root) {
    const el = root.querySelector('.ls');
    if (!el) return;
    const bar = el.querySelector('.track__bar');
    const fill = el.querySelector('.track__bar i');
    const times = el.querySelectorAll('.track__times span');
    const play = el.querySelector('.play');
    const ctls = el.querySelectorAll('.ctl');
    const rec = el.querySelector('.reciter__in b');
    const riw = el.querySelector('.reciter__in small');
    const r = reciterInfo();
    if (r && rec) rec.textContent = r.name;
    if (r && riw) riw.textContent = r.riwayah;

    function paint() {
      const d = AU.duration || 0;
      const c = AU.currentTime || 0;
      if (fill) fill.style.width = (d ? (c / d) * 100 : 0) + '%';
      if (times[0]) times[0].textContent = fmt(c);
      if (times[1]) times[1].textContent = fmt(d);
    }

    play?.addEventListener('click', e => {
      e.preventDefault();
      const on = toggle();
      play.classList.toggle('is-playing', on);
      /* أيقونة التشغيل/الإيقاف من مكتبة أيقونات المستخدم نفسه */
      const im = play.querySelector('img[data-ic]');
      if (im) { im.dataset.ic = on ? 'pause' : 'play'; if (window.paintIcons) paintIcons(); }
    });
    bar?.addEventListener('click', e => {
      const rc = bar.getBoundingClientRect();
      /* RTL: البداية على اليمين */
      const ratio = 1 - (e.clientX - rc.left) / rc.width;
      seekTo(ratio);
    });
    el.querySelector('[data-act="back"]')?.addEventListener('click', e => { e.preventDefault(); seek(-10); });
    el.querySelector('[data-act="fwd"]')?.addEventListener('click', e => { e.preventDefault(); seek(10); });
    /* زرار السرعة في صف الخيارات */
    const sp = el.querySelector('#speedPill');
    const paintSpeed = () => { if (sp) sp.textContent = 'سرعة ' + speeds[si] + '×'; };
    if (sp) {
      paintSpeed();
      sp.addEventListener('click', e => {
        e.preventDefault();
        si = (si + 1) % speeds.length;
        AU.playbackRate = speeds[si];
        paintSpeed();
      });
    }

    if (!auBound) {
      auBound = true;
      AU.addEventListener('timeupdate', () => { if (document.querySelector('.ls')) paint(); });
      AU.addEventListener('loadedmetadata', () => { if (document.querySelector('.ls')) paint(); });
    }
    paint();
  }

  /* شاشة المصحف: شريط تقدم وأزرار للآية اللي بتتسمع */
  function bindMushaf(root) {
    const el = root.querySelector('.ms');
    if (!el) return;
    const bar = el.querySelector('.player__bar');
    const fill = el.querySelector('.player__bar i');
    const times = el.querySelectorAll('.player__times span');
    const play = el.querySelector('.play');
    function paint() {
      const d = AU.duration || 0, c = AU.currentTime || 0;
      if (fill) fill.style.width = (d ? (c / d) * 100 : 0) + '%';
      if (times[0]) times[0].textContent = fmt(c);
      if (times[1]) times[1].textContent = fmt(d);
    }
    play?.addEventListener('click', e => {
      e.preventDefault();
      const on = toggle();
      play.classList.toggle('is-playing', on);
      /* أيقونة التشغيل/الإيقاف من مكتبة أيقونات المستخدم نفسه */
      const im = play.querySelector('img[data-ic]');
      if (im) { im.dataset.ic = on ? 'pause' : 'play'; if (window.paintIcons) paintIcons(); }
    });
    bar?.addEventListener('click', e => {
      const rc = bar.getBoundingClientRect();
      seekTo(1 - (e.clientX - rc.left) / rc.width);
    });
    if (!auBound) {
      auBound = true;
      AU.addEventListener('timeupdate', () => { if (document.querySelector('.ls, .ms')) paint(); });
      AU.addEventListener('loadedmetadata', () => { if (document.querySelector('.ls, .ms')) paint(); });
    }
    paint();
  }

  function bind(root) { bindListen(root); bindMushaf(root); }

  function setLoop(on) { loop = !!on; AU.loop = loop; return loop; }
  function loopState() { return loop; }

  return { bind, toggle, playSurah, playAyah, playGlobal, seek, seekTo, audio: AU, reciterInfo, setLoop, loopState,
    state: () => ({ paused: AU.paused, t: AU.currentTime, d: AU.duration, mode, ayahKey, surah }) };
})();
