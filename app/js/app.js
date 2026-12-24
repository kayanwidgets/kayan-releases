/* router + theme + interactions */
(function () {
  const root = document.getElementById('root');
  const q = new URLSearchParams(location.search);
  const still = q.has('still');

  let route = q.get('screen') || 'splash';
  let theme = q.get('theme') || 'dark';

  if (still) {
    document.documentElement.classList.add('no-anim'); document.documentElement.dataset.still = '1';
    document.documentElement.style.setProperty('--still-h', (q.get('vh') || innerHeight) + 'px');
  }
  if (q.get('fs')) document.documentElement.style.setProperty('--fs', q.get('fs'));

  function setTheme(t) {
    theme = t;
    document.documentElement.dataset.theme = t;
    document.querySelector('meta[name=theme-color]')
      ?.setAttribute('content', t === 'dark' ? '#250510' : '#FBEDE6');
    paintIcons();
  }

  /* الصفحة تنتهي عند آخر سطر كامل: نضبط الحشو السفلي ليكون حد الإطار بين سطرين */
  window.__fitInfo = () => {
    const fr = document.querySelector('.page__frame'); if (!fr) return null;
    const p = fr.querySelector('.ayahs'); const cs = getComputedStyle(p), fs = getComputedStyle(fr);
    return { lineHeight: cs.lineHeight, padT: fs.paddingTop, padB: fs.paddingBottom,
      clientH: fr.clientHeight, scrollH: fr.scrollHeight, ayahsH: p.offsetHeight,
      ayahsPB: getComputedStyle(p).paddingBottom };
  };

  /* ── هندسة صفحة المصحف: ثوابت مسمّاة، كل المقاسات تتشتق منها ── */
  const MSG = {
    refW: 393,          /* العرض المرجعي اللي اتظبطت عليه الأرقام */
    framePadX: 10,      /* حشو إطار النص أفقي */
    framePadY: 8,       /* حشو إطار النص رأسي */
    textTop: 20,        /* أول سطر: من أعلى إطار النص */
    textBottom: 18,     /* آخر سطر: من أسفل إطار النص */
    rows: 15,           /* عدد سطور الصفحة المطبوعة */
    lineMax: 0.78,      /* أقصى مقاس لخط السطر كنسبة من ارتفاع السطر */
    basmalaScale: 0.95, /* البسملة نسبةً لخط السطر */
    bandScale: 0.72,    /* رأس السورة نسبةً لخط السطر */
    aynumDia: 1.34,     /* قطر دايرة الآية (em من خط السطر) */
    aynumFont: 0.50,    /* مقاس رقم الآية (em) */
    aynumDrop: 0.26,    /* نزول مركز الدايرة تحت خط الأساس (em) */
    linePadX: 0.62     /* حشو السطر أفقي عشان الدايرة ما تتقصّش */
  };
  window.MSG = MSG;

  /* قياس خطوط الخط نفسه: أعلى/أسفل الحبر عشان الرقم يتوسّط جوه بروازه */
  const _mctx = document.createElement('canvas').getContext('2d');
  function inkMetrics(font, txt) {
    _mctx.font = font;
    const m = _mctx.measureText(txt);
    const fs = parseFloat(/([0-9.]+)px/.exec(font)[1]);
    return {
      asc: m.fontBoundingBoxAscent || fs * 0.8,
      desc: m.fontBoundingBoxDescent || fs * 0.2,
      inkAsc: m.actualBoundingBoxAscent || fs * 0.5,
      inkDesc: m.actualBoundingBoxDescent || 0,
      width: m.width,
      inkLeft: m.actualBoundingBoxLeft || 0,
      inkRight: m.actualBoundingBoxRight || 0
    };

  }

  /* قياس موحّد: أكبر نسبة عرض في كل صفحات المصحف → مقاس خط واحد لكل الصفحات */
  if (q.has('fitall')) {
    const run = async () => {
      try { await document.fonts.load('100px "Amiri Quran"'); } catch (e) {}
      await document.fonts.ready;
      const cv = document.createElement('canvas');
      const cx = cv.getContext('2d');
      cx.font = '100px "Amiri Quran", serif';
      const avail = (MSG.refW - 2 * (MSG.framePadX + 2));
      let worst = { r: 0, page: 0, line: 0 }, worstPage = 0, n = 0;
      for (let pg = 1; pg <= 604; pg++) {
        if (!window.MPAGE[pg]) {
          await new Promise(res => { const sc = document.createElement('script'); sc.src = 'data/mushaf/page-' + String(pg).padStart(3, '0') + '.js'; sc.onload = res; sc.onerror = res; document.head.appendChild(sc); });
        }
        const lines = window.MPAGE[pg] || [];
        lines.forEach((l, i) => {
          const t = (l.x || '').replace(/\s+/g, ' ').trim();
          if (!t) return;
          n++;
          const r = cx.measureText(t).width / 100;
          if (r > worst.r) worst = { r, page: pg, line: i + 1 };
        });
        worstPage = Math.max(worstPage, lines.length);
      }
      const fs = Math.floor(avail / (worst.r + 2 * MSG.linePadX));
      console.log('FITALL', JSON.stringify({ pages: 604, lines: n, worst, avail: +avail.toFixed(2), globalFs: fs, maxLines: worstPage }));
    };
    run();
  }

  /* فحص شامل: كل صفحة من الـ٦٠٤ بتحمّل خطها وبيرسم بحروفه الحقيقية */
  if (q.has('checkall')) {
    (async () => {
      const bad = [], nofont = [], over = [];
      for (let pg = 1; pg <= 604; pg++) {
        if (!window.MPAGE[pg]) await new Promise(res => { const sc = document.createElement('script'); sc.src = 'data/mushaf/page-' + String(pg).padStart(3, '0') + '.js'; sc.onload = res; sc.onerror = res; document.head.appendChild(sc); });
        await ensurePageFont(pg);
        const fam = 'QPC' + pg;
        const okFont = document.fonts.check('100px "' + fam + '"');
        _mctx.font = '100px "' + fam + '", serif';
        const lines = (window.MPAGE[pg] || []).filter(l => l.q);
        if (!lines.length) { nofont.push(pg); continue; }
        let widest = 0;
        for (const l of lines) widest = Math.max(widest, _mctx.measureText(l.q).width);
        const zero = widest < 1;
        if (!okFont || zero) { bad.push(pg); continue; }
      }
      console.log('CHECKALL', JSON.stringify({ total: 604, missingFontOrGlyphs: bad, pagesWithoutGlyphLines: nofont }));
    })();
  }

  /* حطّ برواز كل رقم في منتصف ارتفاع سطره بالظبط، والرقم في منتصف البرواز */
  function placeAynum(box, fs, pitch) {
    const marks = box.querySelectorAll('.aynum');
    if (!marks.length) return [];
    const dia = MSG.aynumDia * fs;
    const lineCs = getComputedStyle(box);
    const fam = "'Amiri Quran',serif";
    const fm = inkMetrics(fs + 'px ' + fam, 'بِسْمِ');
    const baseline = (pitch - (fm.asc + fm.desc)) / 2 + fm.asc;   /* خط الأساس جوه السطر */
    const dy = pitch / 2 - (baseline - dia / 2);                  /* مركز البرواز على منتصف السطر */
    const out = [];
    marks.forEach(el => {
      el.style.transform = 'translateY(' + dy.toFixed(2) + 'px)';
      const b = el.querySelector('b');
      if (!b) return;
      const cs = getComputedStyle(b);
      const bf = cs.fontStyle + ' ' + cs.fontWeight + ' ' + cs.fontSize + ' ' + cs.fontFamily;
      const bm = inkMetrics(bf, (b.textContent || '١').trim());
      const L = parseFloat(cs.fontSize);            /* line-height:1 */
      const bl = (L - (bm.asc + bm.desc)) / 2 + bm.asc;
      const inkCenter = bl - (bm.inkAsc - bm.inkDesc) / 2;
      const fixY = L / 2 - inkCenter;
      /* تصحيح أفقي: مركز حبر الرقم مقابل مركز صندوقه */
      const fixX = -((bm.inkRight - bm.inkLeft) / 2 - bm.width / 2);
      b.style.transform = 'translate(' + fixX.toFixed(2) + 'px,' + fixY.toFixed(2) + 'px)';
      out.push({ digits: b.textContent.trim(), dia: +dia.toFixed(2), fixX: +fixX.toFixed(2), fixY: +fixY.toFixed(2), digitW: +bm.width.toFixed(2) });
    });
    return out;
  }
  window.__placeAynum = placeAynum;

  function fitPageLines() {
    const ms = window.MSURAH;
    const fr0 = document.querySelector('.page__frame');
    const ay0 = fr0 && fr0.querySelector('.ayahs');
    if (ms && ms.lines) {
      const box = fr0 && fr0.querySelector('.mslines');
      if (!box) return;
      const lines = Array.prototype.slice.call(box.querySelectorAll('.msline'));
      if (!lines.length) return;
      /* كل الأرقام مشتقة من الثوابت: العرض المرجعي ٣٩٣ والنسبة scale */
      const scale = box.clientWidth / (MSG.refW - 2 * (MSG.framePadX + 2));
      const H = box.clientHeight;
      const TOP = MSG.textTop * scale;
      const BOT = H - MSG.textBottom * scale;
      const n = lines.length;
      const slots = n >= MSG.rows ? MSG.rows : n;
      const pitch = (BOT - TOP) / slots;
      const width = Math.max(80, box.clientWidth);
      let fs = Math.floor(pitch * MSG.lineMax);
      /* مسطرة قياس مخفية بنفس الخط: أوسع سطر لازم يدخل جوه عرض الصفحة */
      const probe = document.createElement('div');
      probe.style.cssText = 'position:absolute;left:0;top:0;visibility:hidden;white-space:nowrap;display:inline-block;padding:0';
      box.appendChild(probe);
      const widest = (size) => {
        probe.style.fontSize = size + 'px';
        let w = 0;
        lines.forEach(l => {
          probe.innerHTML = l.innerHTML;
          w = Math.max(w, probe.getBoundingClientRect().width);
        });
        return w;
      };
      /* سطر البسملة بخط البسملة نفسه (QPC2BSML) */
      let basFs = 0, basFit = Infinity;
      const basLine = lines.find(l => l.classList.contains('msline--bsml'));
      if (basLine) {
        _mctx.font = '100px "QPCBSML", serif';
        const mb = _mctx.measureText(basLine.textContent);
        const rb = mb.width / 100;
        const inkH = ((mb.actualBoundingBoxAscent || 0) + (mb.actualBoundingBoxDescent || 0)) / 100;
        /* البسملة في المطبوع بنفس مقاس سطر النص تقريبًا، مش أكبر منه */
        if (rb > 0) basFit = width / (rb + 2 * MSG.linePadX);
        if (inkH > 0) basFit = Math.min(basFit, (pitch * 0.92) / inkH);
      }
      /* السطور المطبوعة بخط الصفحة: مقاسها محسوب من عرض الخط نفسه، مفيش justify ولا تمديد */
      const qpcLines = lines.filter(l => l.classList.contains('msline--qpc'));
      if (qpcLines.length) {
        const fam = 'QPC' + (ms.page || 1);
        _mctx.font = '100px "' + fam + '", serif';
        let fit = Infinity;
        qpcLines.forEach(l => {
          const r = _mctx.measureText(l.textContent).width / 100;
          if (r > 0) fit = Math.min(fit, width / (r + 2 * MSG.linePadX));
        });
        if (isFinite(fit)) fs = Math.floor(Math.min(fit, pitch * 0.96));
      } else {
        let guard = 0;
        while (fs > 9 && widest(fs) > width - 2 * MSG.linePadX * fs + 1 && guard++ < 80) fs -= 1;
      }
      if (basFit !== Infinity) basFs = Math.min(Math.floor(basFit), fs);
      probe.remove();      box.style.fontSize = fs + 'px';
      box.style.setProperty('--ms-fs', fs + 'px');
      box.style.setProperty('--ay-dia', MSG.aynumDia + 'em');
      box.style.setProperty('--ay-fs', MSG.aynumFont + 'em');
      box.style.setProperty('--ay-drop', MSG.aynumDrop + 'em');
      lines.forEach((l, i) => {
        l.style.top = (TOP + i * pitch).toFixed(2) + 'px';
        l.style.height = pitch.toFixed(2) + 'px';
        l.style.lineHeight = pitch.toFixed(2) + 'px';
        if (l.classList.contains('msline--band')) l.style.fontSize = (fs * MSG.bandScale).toFixed(1) + 'px';
        else if (l.classList.contains('msline--bas')) l.style.fontSize = (fs * MSG.basmalaScale).toFixed(1) + 'px';
        else if (l.classList.contains('msline--bsml')) { l.style.fontSize = (basFs || fs) + 'px'; l.style.fontFamily = '"QPCBSML", serif'; }
        else if (l.classList.contains('msline--qpc')) { l.style.fontSize = fs + 'px'; l.style.fontFamily = '"QPC' + (ms.page || 1) + '", serif'; }
        else l.style.fontSize = '';
      });
      /* قياس حقيقي بعد الرسم: أوسع سطر لازم يدخل جوّه الصندوق بمسافة أمان.
         القياس على العرض المرسوم فعلاً (scrollWidth) لأن تقريب عرض الحروف عند المقاسات الصغيرة
         بيزوّد العرض عن الحساب النظري، وده اللي كان بيقص آخر كلمة من الشمال. */
      const SAFE = 6;                        /* مسافة أمان: ٣ بكسل من كل ناحية */
      const qpcNow = lines.filter(l => l.classList.contains('msline--qpc'));
      if (qpcNow.length) {
        const inner = box.clientWidth;
        box.style.overflow = 'visible';
        /* عرض النص المرسوم فعلاً: Range على محتوى السطر (scrollWidth مش بيكشف الفايض الشمال في RTL) */
        const lineW = l => {
          const rg = document.createRange();
          rg.selectNodeContents(l);
          const w = rg.getBoundingClientRect().width;
          rg.detach && rg.detach();
          return w;
        };
        const tooWide = () => {
          let over = 0;
          qpcNow.forEach(l => { over = Math.max(over, lineW(l) + 2 * MSG.linePadX * fs + SAFE - inner); });
          return over;
        };
        let guard2 = 0, over = tooWide();
        const startOver = over;
        while (over > 0 && fs > 8 && guard2++ < 60) {
          /* نقص نسبة الزيادة مرة واحدة (تقريب أولي) وبعدها خطوة خطوة */
          const step = over > 4 ? Math.max(1, Math.ceil(fs * (over / Math.max(1, inner)) * 1.2)) : 1;
          fs -= step;
          box.style.setProperty('--ms-fs', fs + 'px');
          qpcNow.forEach(l => { l.style.fontSize = fs + 'px'; });
          over = tooWide();
        }
        box.style.overflow = '';
        /* ضبط السطر المطبوع: السطور غير المتوسّطة بتملا عرض الصندوق بالظبط
           بضبط مسافة ما بين الكلمات (زي ما المطبعة بتعمل)، فحد السطر الشمال بيبقى مستقيم
           ومفيش تصغير عشوائي للخط ولا قص. */
        /* عرض الكتلة = عرض أعرض سطر طبيعي في الصفحة (زي ما المطبعة بتضبط الماستر)،
           وبعدها كل سطر يتضبط على نفس العرض بمسافة ما بين الكلمات. */
        qpcNow.forEach(l => { l.style.wordSpacing = '0px'; });
        const nat = qpcNow.map(l => lineW(l));
        const wmax = Math.max.apply(null, nat);
        const target = Math.min(wmax, inner - 2 * MSG.linePadX * fs - 6);
        qpcNow.forEach((l, i) => {
          if (l.classList.contains('msline--mid')) return;
          const nsp = (l.textContent.match(/ /g) || []).length;
          if (!nsp) return;
          const d = target - nat[i];
          l.style.wordSpacing = (d / nsp).toFixed(2) + 'px';
        });
        /* حروف QPC2 بيطلع منها حبر بره صندوق العرض (خصوصًا في نهاية السطر)،
           فبيبان النص مزحلق شمال. بنقيس زيادة الحبر يمين/شمال ونزحلق الكتلة بنص الفرق
           عشان الحبر نفسه (مش صندوق العرض) يبقى في نص الإطار. */
        let inkL = 0, inkR = 0;
        try {
          _mctx.font = fs + 'px "QPC' + (ms.page || 1) + '"';
          qpcNow.forEach(l => {
            const m = _mctx.measureText(l.textContent);
            if (m.actualBoundingBoxLeft) inkL = Math.max(inkL, m.actualBoundingBoxLeft);
            if (m.actualBoundingBoxRight) inkR = Math.max(inkR, m.actualBoundingBoxRight - m.width);
          });
        } catch (e) {}
        const shiftX = (inkL - inkR) / 2;
        box.style.transform = shiftX ? 'translateX(' + shiftX.toFixed(2) + 'px)' : '';
        window.__msFit = { startOver: +startOver.toFixed(1), endOver: +tooWide().toFixed(1), fs, inkL: +inkL.toFixed(2), inkR: +inkR.toFixed(2), shiftX: +shiftX.toFixed(2) };
      }
      const ayInfo = placeAynum(box, fs, pitch);
      window.__msGeo = { fit: window.__msFit || null, basFs, TOP: +TOP.toFixed(2), BOT: +BOT.toFixed(2), pitch: +pitch.toFixed(2), slots, lines: n, fs, scale: +scale.toFixed(3), H, aynum: ayInfo };
      if (/[?&]msdbg=1/.test(location.search)) {
        const fr = fr0.getBoundingClientRect();
        const rows = lines.map((l, i) => {
          const r = l.getBoundingClientRect();
          return { i: i + 1, top: +(r.top - fr.top).toFixed(2), bottom: +(r.bottom - fr.top).toFixed(2), h: +r.height.toFixed(2), fs: getComputedStyle(l).fontSize };
        });
        const marks = Array.prototype.map.call(box.querySelectorAll('.aynum i'), el => {
          const r = el.getBoundingClientRect();
          return { d: +r.width.toFixed(2), cx: +(r.left - fr.left + r.width / 2).toFixed(2), cy: +(r.top - fr.top + r.height / 2).toFixed(2) };
        });
        const pg = document.querySelector('.ms .page') || fr0.parentElement;
        const pgr = pg.getBoundingClientRect();
        const boxR = box.getBoundingClientRect();
        const dump = tag => {
          const f = fr0.getBoundingClientRect(), bx = box.getBoundingClientRect(), pg2 = (document.querySelector('.ms .page')||fr0.parentElement).getBoundingClientRect();
          console.log('MSDBG2', tag, JSON.stringify({ frameH: +f.height.toFixed(2), frameBottom: +f.bottom.toFixed(2), boxH: +bx.height.toFixed(2), boxBottom: +bx.bottom.toFixed(2), cardH: +pg2.height.toFixed(2), cardBottom: +pg2.bottom.toFixed(2), winH: innerHeight }));
        };
        dump('now'); setTimeout(() => dump('t+1200'), 1200);
        console.log('MSDBG', JSON.stringify({ page: ms.page, geo: window.__msGeo, frame: { w: +fr.width.toFixed(2), h: +fr.height.toFixed(2) },
          card: { cls: pg.className, w: +pgr.width.toFixed(2), h: +pgr.height.toFixed(2), top: +pgr.top.toFixed(2), bottom: +pgr.bottom.toFixed(2) },
          boxR: { h: +boxR.height.toFixed(2), top: +(boxR.top-fr.top).toFixed(2), bottom: +(boxR.bottom-fr.top).toFixed(2) },
          colorCS: (() => { const l0 = box.querySelector('.msline--qpc') || box.querySelector('.msline'); const cs = l0 ? getComputedStyle(l0) : null;
            const fr2 = getComputedStyle(fr0), bx2 = getComputedStyle(box), pgc = getComputedStyle(fr0.parentElement);
            return { line: cs && { color: cs.color, opacity: cs.opacity, filter: cs.filter, blend: cs.mixBlendMode },
                     frame: { bg: fr2.backgroundColor, opacity: fr2.opacity, filter: fr2.filter, blend: fr2.mixBlendMode },
                     box: { opacity: bx2.opacity, filter: bx2.filter, blend: bx2.mixBlendMode },
                     page: { opacity: pgc.opacity, filter: pgc.filter, blend: pgc.mixBlendMode } }; })(),
          cardCS: { h: getComputedStyle(pg).height, maxH: getComputedStyle(pg).maxHeight, ar: getComputedStyle(pg).aspectRatio, flex: getComputedStyle(pg).flex },
          rows,
          lineBoxes: qpcLines.map((l, i) => { const rg = document.createRange(); rg.selectNodeContents(l); const r = rg.getBoundingClientRect(); const lr = l.getBoundingClientRect(); return { i: i + 1, left: +(r.left - fr.left).toFixed(2), right: +(r.right - fr.left).toFixed(2), w: +r.width.toFixed(2), top: +(lr.top - fr.top).toFixed(2), h: +lr.height.toFixed(2) }; }),
          frameW: +fr.width.toFixed(2), boxW: +box.clientWidth.toFixed(2),
          marks }));
      }
      fr0.scrollTop = 0;
      return;
    }
    if (ms && ms.page && fr0 && ay0) {
      let k = 1;
      document.documentElement.style.setProperty('--msfit', '1');
      while (k > 0.62 && fr0.scrollHeight > fr0.clientHeight + 1) {
        k -= 0.02;
        document.documentElement.style.setProperty('--msfit', String(k));
      }
      fr0.scrollTop = 0;
      return;
    }
    const fr = document.querySelector('.page__frame');
    if (!fr) return;
    const p = fr.querySelector('.ayahs');
    if (!p) return;
    const cs = getComputedStyle(p);
    const lh = parseFloat(cs.lineHeight) || 0;
    if (!lh) return;
    p.style.paddingBottom = '0px';
    const frRect = fr.getBoundingClientRect();
    const padB = parseFloat(getComputedStyle(fr).paddingBottom) || 0;
    const contentBottom = frRect.bottom - padB;
    const textTop = p.getBoundingClientRect().top + (parseFloat(cs.paddingTop) || 0);
    const n = Math.floor((contentBottom - textTop) / lh);
    if (n < 1) return;
    const boundary = textTop + Math.max(1, n - 1) * lh;
    const slack = contentBottom - boundary;
    if (slack > 0.5) fr.style.paddingBottom = (padB + slack) + 'px';
  }


  function render(name, fromPop) {
    route = name;
    if (!still && !fromPop) { try { history.pushState({ s: name }, '', '#' + name); } catch (e) {} }
    const fn = S[name] || S.splash;
    if (name === 'mushaf' && !window.MSURAH) {
      root.innerHTML = fn();
      paintIcons();
      ensureMushaf();
      return;
    }
    root.innerHTML = fn();
    if (name === 'mushaf') {
      requestAnimationFrame(fitPageLines);
      setTimeout(fitPageLines, 300);
      setTimeout(fitPageLines, 1200);
      if (document.fonts && document.fonts.ready) document.fonts.ready.then(() => { fitPageLines(); setTimeout(fitPageLines, 250); });
    }
    if (!still && window.Player) Player.bind(root);
    paintIcons();
    root.querySelectorAll('[data-go]').forEach(el =>
      el.addEventListener('click', e => {
        e.preventDefault();
        if (el.dataset.go === 'review' && !still && window.Engine) { startSession(); return; }
        render(el.dataset.go);
      }));
    root.querySelectorAll('[data-page]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openPage(+el.dataset.page); }));
    root.querySelectorAll('[data-theme-toggle]').forEach(el =>
      el.addEventListener('click', () => {
        setTheme(theme === 'dark' ? 'light' : 'dark');
        el.classList.toggle('is-on', theme === 'dark');
      }));
    root.querySelectorAll('[data-picker]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openPicker(); }));
    root.querySelectorAll('.ayah[data-g]').forEach(el =>
      el.addEventListener('click', () => {
        root.querySelectorAll('.ayah').forEach(a2 => a2.classList.remove('is-on'));
        el.classList.add('is-on');
        openAyah(+el.dataset.g, +el.dataset.a, el.textContent.replace(/[٠-٩]+\s*$/, '').trim());
      }));
    root.querySelectorAll('[data-dnd]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openDnd(); }));
    root.querySelectorAll('[data-backup]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openBackup(); }));
    root.querySelectorAll('[data-tj]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openTajweed(); }));
    root.querySelectorAll('[data-repeat]').forEach(el =>
      el.addEventListener('click', e => {
        e.preventDefault();
        if (!window.Player) return;
        const on = Player.setLoop(!Player.loopState());
        el.classList.toggle('is-on', on);
        el.setAttribute('aria-pressed', on ? 'true' : 'false');
        el.textContent = on ? 'تكرار مفعّل' : 'التكرار';
      }));
    root.querySelectorAll('[data-reciter]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openReciter(); }));
    root.querySelectorAll('[data-profile]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openProfile(); }));
    root.querySelectorAll('[data-level]').forEach(el =>
      el.addEventListener('click', () => {
        root.querySelectorAll('[data-picker]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openPicker(); }));
    root.querySelectorAll('.ayah[data-g]').forEach(el =>
      el.addEventListener('click', () => {
        root.querySelectorAll('.ayah').forEach(a2 => a2.classList.remove('is-on'));
        el.classList.add('is-on');
        openAyah(+el.dataset.g, +el.dataset.a, el.textContent.replace(/[٠-٩]+\s*$/, '').trim());
      }));
    root.querySelectorAll('[data-dnd]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openDnd(); }));
    root.querySelectorAll('[data-backup]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openBackup(); }));
    root.querySelectorAll('[data-tj]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openTajweed(); }));
    root.querySelectorAll('[data-reciter]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openReciter(); }));
    root.querySelectorAll('[data-profile]').forEach(el =>
      el.addEventListener('click', e => { e.preventDefault(); openProfile(); }));
    root.querySelectorAll('[data-level]').forEach(x => x.classList.remove('is-on'));
        el.classList.add('is-on');
      }));
    root.querySelectorAll('.chip').forEach(el =>
      el.addEventListener('click', () => {
        root.querySelectorAll('.chip').forEach(x => x.classList.remove('is-on'));
        el.classList.add('is-on');
      }));
    root.querySelectorAll('[data-step]').forEach(el =>
      el.addEventListener('click', () => {
        const l = root.querySelector('#juzLabel');
        const cur = +(l?.dataset.juz || 1);
        const next = Math.min(30, Math.max(1, cur + Number(el.dataset.step)));
        if (l) { l.dataset.juz = next; l.innerHTML = juzText(next); }
      }));
    bindPager();
    if (!still) root.querySelector('.screen')?.classList.add('is-in');
  }

  function bindPager() {
    if (window.MSURAH && window.MSURAH.lines) return;
    const frame = root.querySelector('.page__frame');
    const no = root.querySelector('#pageNo');
    if (!frame || !no) return;
    const calc = () => {
      const h = frame.clientHeight || 1;
      const total = Math.max(1, Math.ceil(frame.scrollHeight / h));
      const cur = Math.min(total, Math.round(frame.scrollTop / h) + 1);
      no.textContent = arNum(cur) + ' / ' + arNum(total);
      no.classList.toggle('is-more', cur < total);
    };
    no.onclick = e => {
      e.preventDefault();
      const h = frame.clientHeight || 1;
      frame.scrollTo({ top: frame.scrollTop + h, behavior: still ? 'auto' : 'smooth' });
    };
    frame.addEventListener('scroll', calc, { passive: true });
    if (q.get('scroll')) {
      const r = parseFloat(q.get('scroll'));
      setTimeout(() => {
        const h = frame.clientHeight || 1;
        const total = Math.max(1, Math.ceil(frame.scrollHeight / h));
        frame.scrollTop = Math.min(frame.scrollHeight - h, Math.round(r * (total - 1)) * h);
        calc();
      }, 80);
    }
    calc();
  }

  function juzText(n) {
    const w = { 1: 'جزء واحد', 2: 'جزءان' };
    return w[n] ? w[n].replace(' ', '<br>') : `${n}<br>أجزاء`;
  }

  if (!still && window.Engine) window.LIVE = Engine.live();

  /* المصحف بيفتح على آخر سورة فتحها المستخدم (أو البقرة) لو مفيش سورة محمّلة */
  function ensureMushaf() {
    if (route !== 'mushaf' || window.MSURAH) return false;
    if (q.get('surah')) { openSurah(+q.get('surah')); return true; }
    if (q.get('page')) { openPage(+q.get('page')); return true; }
    const lastPage = (window.Engine && Engine.settings().lastPage) || 1;
    openPage(lastPage);
    return true;
  }

  function arNum(n) { return String(n).replace(/[0-9]/g, d => '٠١٢٣٤٥٦٧٨٩'[d]); }

  /* جلسة مراجعة على بيانات حقيقية: البطاقات المستحقة اليوم أو أول ١٠ آيات */
  function startSession() {
    const due = Engine.dueList();
    const all = Object.values(Engine.cards());
    const list = (due.length ? due : all).slice(0, 10);
    if (!list.length) return;
    const total = list.length;
    let i = 0, graded = 0;
    const auto = q.get('ses');
    const overlay = document.createElement('div');
    overlay.className = 'ses';
    document.body.appendChild(overlay);
    const V = {};
    const SNAME = {};
    async function ensure(c) {
      const k = c.s + ':' + c.a;
      if (V[k] !== undefined) return;
      try {
        if (!window.SURAH_INDEX) await loadScript('data/index.js');
        if (!window['SURAH_' + c.s]) await loadScript('data/surah/' + String(c.s).padStart(3, '0') + '.js');
        const sr = window['SURAH_' + c.s];
        if (sr) {
          SNAME[c.s] = cleanName(sr.name);
          const a = sr.ayahs.find(x => +x.n === +c.a);
          V[k] = a ? a.t : '';
        }
      } catch (e) { V[k] = ''; }
    }

    async function paint() {
      if (i >= total) { done(); return; }
      const c = list[i];
      await ensure(c);
      if (i >= total) { done(); return; }
      const v = { t: V[c.s + ':' + c.a] || '' };
      overlay.innerHTML = `
      <div class="ses__top">
        <button class="hdr__btn ses__x" aria-label="رجوع">${ic('back')}</button>
        <span class="ses__t">مراجعة سورة ${SNAME[c.s] || ''}</span>
        <span class="ses__p">${arNum(i + 1)} من ${arNum(total)}</span>
      </div>
      <div class="ses__bar"><i style="width:${Math.round((i / total) * 100)}%"></i></div>
      <div class="ses__rec">${(() => { const r = Player.reciterInfo(); return r.ayahOk ? (r.short + ' · ' + r.riwayah) : (r.short + ' للاستماع · المراجعة بالحصري'); })()}</div>
      <div class="ses__card card">
        <p class="ses__ayah">${v ? v.t : ''}</p>
        <span class="ses__no">${arNum(c.a)}</span>
        <button class="ses__hear" data-hear="1">${ic('play', 'ses__hear-ic')}اسمع الآية</button>
      </div>
      <div class="ses__grades">
        <button class="ses__g ses__g--again" data-g="again">أعد</button>
        <button class="ses__g ses__g--hard" data-g="hard">صعب</button>
        <button class="ses__g ses__g--good" data-g="good">جيد</button>
      </div>`;
      paintIcons();
      overlay.querySelector('.ses__x').onclick = close;
      const hear = overlay.querySelector('.ses__hear');
      if (hear) hear.onclick = () => { Player.playAyah(list[i].s + ':' + list[i].a); };
      overlay.querySelectorAll('[data-g]').forEach(b => {
        b.onclick = () => {
          Engine.grade(list[i].s + ':' + list[i].a, b.dataset.g);
          Engine.addSeconds(18);
          graded++; i++; paint();
        };
      });
    }

    function done() {
      overlay.innerHTML = `<div class="ses__done">
        <span class="ses__check">${ic('check')}</span>
        <b>خلصت ${arNum(graded)} آية</b>
        <small>هترجعلك تاني حسب جدول التكرار</small>
        <button class="btn ses__ok">تم</button></div>`;
      paintIcons();
      const ci = overlay.querySelector('.ses__check img');
      if (ci) ci.src = 'assets/icons/check-light.png';
      overlay.querySelector('.ses__ok').onclick = close;
    }

    function close() {
      overlay.remove();
      window.LIVE = Engine.live();
      render('home');
    }

    if (auto === 'done') { i = total; graded = total; }
    else if (auto && !isNaN(+auto)) { i = Math.min(total - 1, Math.max(0, +auto - 1)); }
    paint();
  }
  window.__startSession = startSession;


  /* منتقي وقت عربي: ١٢ ساعة مع ص/م — مش AM/PM بتاع المتصفح */
  const AR_D = '٠١٢٣٤٥٦٧٨٩';
  function arabicNum(n) { return String(n).replace(/[0-9]/g, d => AR_D[d]); }
  function isAr() { return (document.documentElement.lang || 'ar').toLowerCase().startsWith('ar'); }
  function tp(k, v24) {
    const [h24, m] = (v24 || '22:30').split(':').map(Number);
    const pm = h24 >= 12;
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    const num = n => (isAr() ? arabicNum(n) : String(n));
    const pad = n => String(n).padStart(2, '0');
    const hours = Array.from({ length: 12 }, (_, i) => i + 1)
      .map(h => `<option value="${h}"${h === h12 ? ' selected' : ''}>${num(h)}</option>`).join('');
    const mvals = Array.from({ length: 12 }, (_, i) => i * 5);
    if (!mvals.includes(m)) mvals.push(m);
    mvals.sort((x, y) => x - y);
    const mins = mvals.map(x => `<option value="${x}"${x === m ? ' selected' : ''}>${num(pad(x))}</option>`).join('');
    return `<div class="tpick" data-k="${k}">
      <select class="tpick__h">${hours}</select><span class="tpick__c">:</span>
      <select class="tpick__m">${mins}</select>
      <button class="tpick__ap" data-pm="${pm ? 1 : 0}">${isAr() ? (pm ? 'م' : 'ص') : (pm ? 'PM' : 'AM')}</button>
    </div>`;
  }
  function readTp(el) {
    const h = Number(el.querySelector('.tpick__h').value);
    const m = Number(el.querySelector('.tpick__m').value);
    const pm = el.querySelector('.tpick__ap').dataset.pm === '1';
    const h24 = (h % 12) + (pm ? 12 : 0);
    return String(h24).padStart(2, '0') + ':' + String(m).padStart(2, '0');
  }


  /* ── تحميل نص المصحف: فهرس + سورة عند الطلب ── */
  const MARKS = /[\u064B-\u0652\u0670\u06D6-\u06ED\u08F0-\u08F2\u0640]/g;
  const cleanName = s => (s || '').replace(/^سُورَةُ\s*/, '').replace(MARKS, '').trim();
  function loadScript(src) {
    return new Promise((res, rej) => {
      const s = document.createElement('script');
      s.src = src; s.onload = () => res(); s.onerror = () => rej(new Error('فشل تحميل ' + src));
      document.head.appendChild(s);
    });
  }

  async function openSurah(n) {
    if (!window.SURAH_INDEX) await loadScript('data/index.js');
    if (!window['SURAH_' + n]) await loadScript('data/surah/' + String(n).padStart(3, '0') + '.js');
    const s = window['SURAH_' + n];
    if (!s) return;
    window.MSURAH = { n: s.n, name: cleanName(s.name), ayahs: s.ayahs };
    if (window.Engine) { Engine.seedSurah(s.n, s.ayahs); Engine.setSetting('lastSurah', s.n); }
    render('mushaf');
    root.querySelector('.page')?.scrollTo(0, 0);
  }
  window.__openSurah = openSurah;

  function surahPageRange() {
    if (window.__SPR) return window.__SPR;
    const m = {};
    Object.keys(window.PAGES || {}).forEach(pg => {
      (window.PAGES[pg] || []).forEach(seg => {
        const n = seg[0];
        if (!m[n]) m[n] = [+pg, +pg];
        m[n][0] = Math.min(m[n][0], +pg); m[n][1] = Math.max(m[n][1], +pg);
      });
    });
    window.__SPR = m; return m;
  }

  /* خط الصفحة المطبوعة: بنحمّل خط الصفحة المفتوحة بس (مش الـ٦٠٤ مرة واحدة) */
  const _fontDone = {};
  let _bsmlDone = false;
  async function ensureBasmalaFont() {
    if (_bsmlDone) return true;
    if (!document.querySelector('style[data-qpc="bsml"]')) {
      const st = document.createElement('style');
      st.dataset.qpc = 'bsml';
      st.textContent = '@font-face{font-family:"QPCBSML";src:url("assets/qpc/QPC2BSML.ttf") format("truetype");font-display:block}';
      document.head.appendChild(st);
    }
    try { await document.fonts.load('100px "QPCBSML"'); } catch (e) {}
    _bsmlDone = true;
    return true;
  }

  async function ensurePageFont(pg) {
    ensureBasmalaFont();
    const fam = 'QPC' + pg;
    if (_fontDone[fam]) return true;
    if (!document.querySelector('style[data-qpc="' + pg + '"]')) {
      const st = document.createElement('style');
      st.dataset.qpc = pg;
      st.textContent = '@font-face{font-family:"' + fam + '";src:url("assets/qpc/p' + String(pg).padStart(3, '0') + '.woff2") format("woff2");font-display:block}';
      document.head.appendChild(st);
    }
    try { await document.fonts.load('100px "' + fam + '"'); await document.fonts.ready; } catch (e) {}
    _fontDone[fam] = true;
    return true;
  }

  async function openPage(pg) {
    pg = Math.max(1, Math.min(604, +pg || 1));
    if (!window.PAGES) await loadScript('data/pages.js');
    const segs = window.PAGES[pg];
    if (!segs) return;
    const segments = [];
    for (const seg of segs) {
      const n = seg[0], from = seg[1], to = seg[2];
      if (!window['SURAH_' + n]) await loadScript('data/surah/' + String(n).padStart(3, '0') + '.js');
      const s = window['SURAH_' + n];
      if (!s) continue;
      segments.push({ n, name: cleanName(s.name), first: from === 1,
        ayahs: s.ayahs.filter(a => a.n >= from && a.n <= to) });
    }
    if (!window.MPAGE || !window.MPAGE[pg]) await loadScript('data/mushaf/page-' + String(pg).padStart(3, '0') + '.js');
    await ensurePageFont(pg);
    const lines = (window.MPAGE && window.MPAGE[pg]) || null;
    const rng = surahPageRange();
    const sub = segments.length === 1
      ? `${segments[0].name} · صفحة ${arNum(pg - rng[segments[0].n][0] + 1)} من ${arNum(rng[segments[0].n][1] - rng[segments[0].n][0] + 1)}`
      : `${segments[0].name} ← ${segments[segments.length - 1].name} · ${arNum(segments.length)} سور`;
    window.MSURAH = { page: pg, segments, lines, pageSub: sub,
      title: segments.length === 1 ? 'سورة ' + segments[0].name : 'المصحف' };
    if (window.Engine) Engine.setSetting('lastPage', pg);
    render('mushaf');
  }
  window.__openPage = openPage;

  function openPicker() {
    const list = window.SURAH_INDEX || [];
    const el = document.createElement('div');
    el.className = 'sheet';
    el.innerHTML = `
      <div class="sheet__scrim"></div>
      <div class="sheet__card sheet__card--tall">
        <div class="sheet__head"><b>اختر السورة</b><button class="sheet__x" aria-label="إغلاق">${ic('back')}</button></div>
        <input class="picker__q" id="pkQ" placeholder="ابحث باسم السورة أو رقمها">
        <div class="picker" id="pkList">${list.length ? list.map(s => `
          <button class="picker__i" data-n="${s.n}"><span class="picker__n">${arNum(s.n)}</span>
            <span class="picker__t">${cleanName(s.name)}</span>
            <small>${arNum(s.count)} آية</small></button>`).join('') : '<p class="picker__empty">…</p>'}</div>
      </div>`;
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();
    const close = () => el.remove();
    el.querySelector('.sheet__scrim').onclick = close;
    el.querySelector('.sheet__x').onclick = close;
    const q = el.querySelector('#pkQ');
    q.oninput = () => {
      const v = q.value.trim();
      el.querySelectorAll('.picker__i').forEach(b => {
        const t = b.textContent || '';
        b.style.display = (!v || t.includes(v) || b.dataset.n === v) ? '' : 'none';
      });
    };
    el.querySelectorAll('.picker__i').forEach(b => b.onclick = () => { close(); openSurah(+b.dataset.n); });
    if (!list.length) loadScript('data/index.js').then(() => { close(); openPicker(); });
  }
  window.__openPicker = openPicker;





  /* ── اختيار القارئ ── */
  function openReciter() {
    const R = (window.AUDIO && AUDIO.reciters) || {};
    const order = (window.AUDIO && AUDIO.order) || Object.keys(R);
    const cur = Engine.settings().reciter || AUDIO.default;
    const el = document.createElement('div');
    el.className = 'sheet';
    el.innerHTML = `
      <div class="sheet__scrim"></div>
      <div class="sheet__card">
        <div class="sheet__head"><b>اختر القارئ</b><button class="sheet__x" aria-label="إغلاق">${ic('back')}</button></div>
        <p class="sheet__sub">الاختيار بيتحفظ ويشتغل في الاستماع والمراجعة والتسميع.</p>
        <div class="rec__list">
          ${order.map(k => {
            const r = R[k] || {};
            const off = !(window.AUDIO && AUDIO.canAyah(k));
            return `<button class="rec__i${k === cur ? ' is-on' : ''}" data-r="${k}">
              <span class="rec__txt"><b>${r.name || k}</b><small>${r.riwayah || ''}</small></span>
              ${off ? '<span class="rec__tag">استماع فقط</span>' : '<span class="rec__tag rec__tag--ok">مراجعة</span>'}
            </button>`;
          }).join('')}
        </div>
        <p class="sheet__note">المراجعة آية بآية متاحة للحصري والمنشاوي. لو اخترت البنا، الاستماع بيه والمراجعة بتتم بالحصري تلقائياً.</p>
      </div>`;
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();
    const close = () => el.remove();
    el.querySelector('.sheet__scrim').onclick = close;
    el.querySelector('.sheet__x').onclick = close;
    el.querySelectorAll('[data-r]').forEach(b => b.onclick = () => {
      Engine.setSetting('reciter', b.dataset.r);
      close();
      render(route);
    });
  }

  /* ── الاسم في الملف الشخصي ── */
  function openProfile() {
    const el = document.createElement('div');
    el.className = 'sheet';
    el.innerHTML = `
      <div class="sheet__scrim"></div>
      <div class="sheet__card">
        <div class="sheet__head"><b>اسمك</b><button class="sheet__x" aria-label="إغلاق">${ic('back')}</button></div>
        <p class="sheet__sub">الاسم بيظهر في الترحيب. سيبه فاضي لو مش عايز اسم.</p>
        <div class="sheet__t"><input id="pfName" value="${(Engine.settings().name || '').replace(/"/g, '&quot;')}" placeholder="صديقي"></div>
        <button class="btn sheet__btn" id="pfSave">حفظ</button>
      </div>`;
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();
    const close = () => el.remove();
    el.querySelector('.sheet__scrim').onclick = close;
    el.querySelector('.sheet__x').onclick = close;
    el.querySelector('#pfSave').onclick = () => {
      Engine.setSetting('name', (el.querySelector('#pfName').value || '').trim());
      close(); render(route);
    };
  }

  /* ── قواعد التجويد: الأبواب والدروس (المحتوى بيتضاف بعد المصدر) ── */
  function openTajweed(dbg) {
    const data = window.TAJWEED || [];
    let view = { level: 'cats', cat: null, lesson: null };
    const el = document.createElement('div');
    el.className = 'sheet';
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();

    function head(title, canBack) {
      return `<div class="sheet__head">
        ${canBack ? `<button class="sheet__x sheet__x--back" id="tjBack" aria-label="رجوع">${ic('back')}</button>` : ''}
        <b>${title}</b>
        <button class="sheet__x" id="tjClose" aria-label="إغلاق">${ic('back')}</button>
      </div>`;
    }

    function render() {
      let body = '';
      if (view.level === 'cats') {
        body = `<div class="picker">${data.map(c => `
          <button class="picker__i" data-cat="${c.k}">
            <span class="picker__t">${c.t}</span>
            <small>${arNum(c.lessons.length)} دروس</small>
          </button>`).join('')}</div>`;
      } else if (view.level === 'lessons') {
        const c = data.find(x => x.k === view.cat);
        body = `<div class="picker">${(c ? c.lessons : []).map((l, i) => `
          <button class="picker__i" data-les="${i}">
            <span class="picker__t">${l}</span>
            <small>لسه</small>
          </button>`).join('')}</div>`;
      } else {
        const c = data.find(x => x.k === view.cat);
        const name = c ? c.lessons[view.lesson] : '';
        body = `<div class="tj-empty">
          <b>${name}</b>
          <p>الشرح والأمثلة والتسجيل الصوتي بتتضاف بعد ما يوصل المصدر المعتمد ويراجعه شيخ.
             مش هنكتب شرح من عندنا ولا من مصدر مش متأكدين منه.</p>
        </div>`;
      }
      const cat = data.find(x => x.k === view.cat) || {};
      const title = view.level === 'cats' ? 'قواعد التجويد'
        : (view.level === 'lessons' ? cat.t : (cat.lessons || [])[view.lesson] || 'درس');
      el.innerHTML = `
        <div class="sheet__scrim"></div>
        <div class="sheet__card sheet__card--tall">
          ${head(title, view.level !== 'cats')}
          <div class="tj__body">${body}</div>
        </div>`;
      paintIcons();
      el.querySelector('.sheet__scrim').onclick = close;
      el.querySelector('#tjClose').onclick = close;
      const back = el.querySelector('#tjBack');
      if (back) back.onclick = () => {
        view = view.level === 'lesson' ? { level: 'lessons', cat: view.cat, lesson: null } : { level: 'cats', cat: null, lesson: null };
        render();
      };
      el.querySelectorAll('[data-cat]').forEach(b => b.onclick = () => {
        view = { level: 'lessons', cat: b.dataset.cat, lesson: null }; render();
      });
      el.querySelectorAll('[data-les]').forEach(b => b.onclick = () => {
        view = { level: 'lesson', cat: view.cat, lesson: +b.dataset.les }; render();
      });
    }
    const close = () => el.remove();
    render();
    if (dbg === '2' || dbg === '3') {
      view = { level: 'lessons', cat: data[0].k, lesson: null }; render();
      if (dbg === '3') { view = { level: 'lesson', cat: data[0].k, lesson: 1 }; render(); }
    }
  }
  window.__openTajweed = openTajweed;

  /* ── النسخة الاحتياطية: تصدير واستيراد تقدم الحفظ ── */
  function backupName() {
    const d = new Date();
    const p = n => String(n).padStart(2, '0');
    return 'quran-progress-' + d.getFullYear() + p(d.getMonth() + 1) + p(d.getDate()) + '.json';
  }

  function openBackup() {
    const el = document.createElement('div');
    el.className = 'sheet';
    const stats = () => {
      const c = Engine.cards();
      const n = Object.keys(c).length;
      const done = Object.values(c).filter(x => (x.lv || 0) > 0).length;
      const days = Object.keys(Engine.load().days || {}).length;
      return `${arNum(done)} آية اتحفظت من ${arNum(n)} · ${arNum(days)} يوم في السجل`;
    };
    el.innerHTML = `
      <div class="sheet__scrim"></div>
      <div class="sheet__card sheet__card--ayah">
        <div class="sheet__head"><b>النسخة الاحتياطية</b><button class="sheet__x" aria-label="إغلاق">${ic('back')}</button></div>
        <p class="sheet__sub">احفظ تقدمك في ملف تحتفظ بيه بره الموبايل، وترجّعه في أي وقت أو على جهاز تاني.</p>
        <div class="ay-tabs">
          <button class="ay-tab is-on" data-bk="out">تصدير</button>
          <button class="ay-tab" data-bk="in">استيراد</button>
        </div>
        <div class="ay-body" id="bkBody"></div>
      </div>`;
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();
    const close = () => el.remove();
    el.querySelector('.sheet__scrim').onclick = close;
    el.querySelector('.sheet__x').onclick = close;
    const body = el.querySelector('#bkBody');
    let tab = 'out';

    function paint() {
      if (tab === 'out') {
        const json = Engine.exportJSON();
        body.innerHTML = `
          <p class="ay-src-line">${stats()}</p>
          <textarea class="bk__ta" readonly id="bkOut">${json}</textarea>
          <div class="bk__acts">
            <button class="btn" id="bkSave">حفظ كملف</button>
            <button class="btn sheet__btn--ghost" id="bkCopy">نسخ النص</button>
          </div>
          <p class="bk__msg" id="bkMsg"></p>`;
        const msg = body.querySelector('#bkMsg');
        body.querySelector('#bkSave').onclick = () => {
          const name = backupName();
          try {
            if (window.AndroidBackup) {
              const p = AndroidBackup.save(json, name);
              const okp = p && p.indexOf('ERR') !== 0;
              msg.textContent = okp ? 'اتحفظ في: ' + p : 'مقدرتش أحفظ الملف، جرّب نسخ النص.';
              msg.className = 'bk__msg ' + (okp ? 'is-ok' : 'is-bad');
              return;
            }
            const a = document.createElement('a');
            a.href = URL.createObjectURL(new Blob([json], { type: 'application/json' }));
            a.download = name; a.click();
            setTimeout(() => URL.revokeObjectURL(a.href), 4000);
            msg.textContent = 'اتنزّل الملف: ' + name;
            msg.className = 'bk__msg is-ok';
          } catch (e) {
            msg.textContent = 'مقدرتش أحفظ الملف، جرّب نسخ النص.';
            msg.className = 'bk__msg is-bad';
          }
        };
        body.querySelector('#bkCopy').onclick = async () => {
          const ta = body.querySelector('#bkOut');
          try {
            if (navigator.clipboard) await navigator.clipboard.writeText(json);
            else { ta.select(); document.execCommand('copy'); }
            msg.textContent = 'اتنسخ. الصقه في ملاحظة أو رسالة لنفسك.';
            msg.className = 'bk__msg is-ok';
          } catch (e) {
            ta.focus(); ta.select();
            msg.textContent = 'اختار النص وانسخه يدوي.';
            msg.className = 'bk__msg is-bad';
          }
        };
      } else {
        body.innerHTML = `
          <p class="ay-src-line">هيتم دمج الملف مع تقدمك الحالي: البطاقات الأحدث بتغلب، والجديد بيتضاف.</p>
          <textarea class="bk__ta" id="bkIn" placeholder="الصق محتوى ملف النسخة الاحتياطية هنا"></textarea>
          <div class="bk__acts">
            <button class="btn" id="bkRestore">استعادة</button>
            <button class="btn sheet__btn--ghost" id="bkPick">اختيار ملف</button>
          </div>
          <p class="bk__msg" id="bkMsg"></p>
          <input type="file" accept=".json,application/json" id="bkFile" hidden>`;
        const msg = body.querySelector('#bkMsg');
        const ta = body.querySelector('#bkIn');
        const file = body.querySelector('#bkFile');
        file.onchange = () => {
          const f = file.files && file.files[0];
          if (!f) return;
          const r = new FileReader();
          r.onload = () => { ta.value = String(r.result || ''); msg.textContent = 'اتقرأ الملف: ' + f.name; msg.className = 'bk__msg is-ok'; };
          r.readAsText(f);
        };
        body.querySelector('#bkPick').onclick = () => {
          if (window.AndroidBackup) { try { AndroidBackup.pick(); return; } catch (e) {} }
          file.click();
        };
        body.querySelector('#bkRestore').onclick = () => {
          const res = Engine.importJSON(ta.value || '');
          if (res.ok) {
            msg.textContent = `اترجّع التقدم: ${arNum(res.added)} آية جديدة و${arNum(res.updated)} محدّثة.`;
            msg.className = 'bk__msg is-ok';
          } else {
            msg.textContent = res.err || 'الملف مش مقروء';
            msg.className = 'bk__msg is-bad';
          }
        };
      }
    }
    paint();
    el.querySelectorAll('[data-bk]').forEach(b => b.onclick = () => {
      tab = b.dataset.bk;
      el.querySelectorAll('[data-bk]').forEach(x => x.classList.toggle('is-on', x === b));
      paint();
    });
    window.__backupLoaded = txt => {
      tab = 'in';
      el.querySelectorAll('[data-bk]').forEach(x => x.classList.toggle('is-on', x.dataset.bk === 'in'));
      paint();
      const t = el.querySelector('#bkIn');
      if (t) t.value = txt;
      const m = el.querySelector('#bkMsg');
      if (m) { m.textContent = 'اتقرأ الملف. دوس استعادة.'; m.className = 'bk__msg is-ok'; }
    };
  }
  window.__openBackup = openBackup;

  /* ── فهم الآية: تفسير + ترجمة معاني من مصادر معلنة ── */
  const SRC = {
    muyassar: { n: 'التفسير الميسر', a: 'مجمع الملك فهد لطباعة المصحف الشريف', f: 'data/tafsir/muyassar.js', g: 'TAFSIR_MUYASSAR' },
    jalalayn: { n: 'تفسير الجلالين', a: 'جلال الدين المحلي وجلال الدين السيوطي', f: 'data/tafsir/jalalayn.js', g: 'TAFSIR_JALALAYN' },
    en: { n: 'Saheeh International', a: 'ترجمة معاني إلى الإنجليزية', f: 'data/trans/en.js', g: 'TRANS_EN', ltr: 1 },
    fr: { n: 'Muhammad Hamidullah', a: 'ترجمة معاني إلى الفرنسية', f: 'data/trans/fr.js', g: 'TRANS_FR', ltr: 1 }
  };

  async function need(key) {
    const S = SRC[key];
    if (!window[S.g]) await loadScript(S.f);
    return window[S.g] || [];
  }

  function openAyah(g, a, text) {
    const st = (window.Engine && Engine.settings()) || {};
    let tab = 'tf';
    let src = st.tafsirSrc || 'muyassar';
    let lang = st.transLang || 'en';
    const surah = window.MSURAH ? window.MSURAH.name : 'البقرة';
    const el = document.createElement('div');
    el.className = 'sheet';
    el.innerHTML = `
      <div class="sheet__scrim"></div>
      <div class="sheet__card sheet__card--ayah">
        <div class="sheet__head"><b>الآية ${arNum(a)} · سورة ${surah}</b><button class="sheet__x" aria-label="إغلاق">${ic('back')}</button></div>
        <div class="ay-card"><p class="ay-card__t">${text}</p><span class="ay-card__n">${arNum(a)}</span></div>
        <div class="ay-tabs">
          <button class="ay-tab is-on" data-tab="tf">التفسير</button>
          <button class="ay-tab" data-tab="tr">ترجمة المعاني</button>
        </div>
        <div class="ay-body" id="ayBody"><p class="ay-load">…</p></div>
        <div class="ay-acts">
          <button class="btn sheet__btn sheet__btn--ghost" id="ayHear">${ic('play')}اسمع الآية</button>
          <button class="btn sheet__btn" id="ayAdd">أضف للمراجعة</button>
        </div>
      </div>`;
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();
    const close = () => el.remove();
    el.querySelector('.sheet__scrim').onclick = close;
    el.querySelector('.sheet__x').onclick = close;

    const body = el.querySelector('#ayBody');
    const chips = (items, cur) => `<div class="ay-src">${items.map(([k, l]) =>
      `<button class="ay-chip${k === cur ? ' is-on' : ''}" data-k="${k}">${l}</button>`).join('')}</div>`;

    async function paint() {
      body.innerHTML = '<p class="ay-load">…</p>';
      if (tab === 'tf') {
        const list = await need(src);
        const S = SRC[src];
        body.innerHTML = chips([['muyassar', 'الميسر'], ['jalalayn', 'الجلالين']], src) +
          `<p class="ay-txt">${list[g] || '—'}</p>
           <p class="ay-src-line">المصدر: ${S.n} — ${S.a}</p>`;
      } else {
        const list = await need(lang);
        const S = SRC[lang];
        body.innerHTML = chips([['en', 'English'], ['fr', 'Français']], lang) +
          `<p class="ay-txt${S.ltr ? ' ay-txt--ltr' : ''}">${list[g] || '—'}</p>
           <p class="ay-src-line">المصدر: ${S.n} — ${S.a}</p>`;
      }
      body.querySelectorAll('.ay-chip').forEach(b => b.onclick = () => {
        if (tab === 'tf') { src = b.dataset.k; if (window.Engine) Engine.setSetting('tafsirSrc', src); }
        else { lang = b.dataset.k; if (window.Engine) Engine.setSetting('transLang', lang); }
        paint();
      });
    }
    paint();

    el.querySelectorAll('.ay-tab').forEach(b => b.onclick = () => {
      tab = b.dataset.tab;
      el.querySelectorAll('.ay-tab').forEach(x => x.classList.toggle('is-on', x === b));
      paint();
    });
    el.querySelector('#ayHear').onclick = () => { if (window.Player) Player.playGlobal(g); };
    el.querySelector('#ayAdd').onclick = () => {
      if (!window.Engine) return;
      const cards = Engine.cards();
      const k = (window.MSURAH ? window.MSURAH.n : 2) + ':' + a;
      if (cards[k]) { cards[k].due = Date.now(); Engine.save(); }
      const b = el.querySelector('#ayAdd');
      b.textContent = 'أضيفت للمراجعة ✓';
      setTimeout(() => { b.textContent = 'أضف للمراجعة'; }, 1400);
    };
  }
  window.__openAyah = openAyah;

  /* ── عدم الإزعاج المجدول (أندرويد) ── */
  function openDnd() {
    const st = (window.Engine && Engine.settings().dnd) || { enabled: false, from: '22:30', to: '06:30' };
    const native = !!window.AndroidDnd;
    const nat = native ? (() => { try { return JSON.parse(AndroidDnd.status()); } catch (e) { return { granted: false }; } })() : null;
    const el = document.createElement('div');
    el.className = 'sheet';
    el.innerHTML = `
      <div class="sheet__scrim"></div>
      <div class="sheet__card">
        <div class="sheet__head"><b>عدم الإزعاج المجدول</b><button class="sheet__x" aria-label="إغلاق">${ic('back')}</button></div>
        <p class="sheet__sub">التطبيق يهدّي إشعارات الموبايل في الوقت اللي تحبه ويرجّعها زي ما كانت.</p>
        <div class="sheet__times">
          <label class="sheet__t"><small>من</small>${tp('from', st.from)}</label>
          <label class="sheet__t"><small>إلى</small>${tp('to', st.to)}</label>
        </div>
        <div class="sheet__row"><span>الجدولة مفعّلة</span><button class="switch ${st.enabled ? 'is-on' : ''}" id="dndSw"><i></i></button></div>
        <p class="sheet__note">${native
          ? (nat && nat.granted ? 'الصلاحية ممنوحة — الجدولة هتشتغل.' : 'محتاج تسمح للتطبيق بالوصول لسياسة الإشعارات عشان الجدولة تشتغل.')
          : 'دي خاصية نسخة أندرويد. على الويب بنحفظ اختياراتك بس.'}</p>
        ${native && !(nat && nat.granted) ? '<button class="btn sheet__btn sheet__btn--ghost" id="dndGrant">اسمح بالوصول</button>' : ''}
        <button class="btn sheet__btn" id="dndSave">حفظ</button>
      </div>`;
    document.body.appendChild(el);
    if (!still) { try { history.pushState({ sheet: 1 }, '', location.hash); } catch (e) {} }
    paintIcons();
    const close = () => el.remove();
    el.querySelector('.sheet__scrim').onclick = close;
    el.querySelector('.sheet__x').onclick = close;
    const sw = el.querySelector('#dndSw');
    sw.onclick = () => sw.classList.toggle('is-on');
    el.querySelectorAll('.tpick__ap').forEach(b => {
      b.onclick = () => {
        const pm = b.dataset.pm === '1';
        b.dataset.pm = pm ? '0' : '1';
        b.textContent = isAr() ? (pm ? 'ص' : 'م') : (pm ? 'AM' : 'PM');
      };
    });
    el.querySelector('#dndGrant')?.addEventListener('click', () => window.AndroidDnd.requestAccess());
    el.querySelector('#dndSave').onclick = () => {
      const from = readTp(el.querySelector('.tpick[data-k="from"]'));
      const to = readTp(el.querySelector('.tpick[data-k="to"]'));
      const on = sw.classList.contains('is-on');
      if (window.Engine) Engine.setSetting('dnd', { enabled: on, from, to });
      if (native) {
        if (on) {
          const mins = t => { const [h, m] = t.split(':').map(Number); return h * 60 + m; };
          AndroidDnd.requestExactAlarm();
          AndroidDnd.schedule(mins(from), mins(to));
        } else {
          AndroidDnd.cancel();
        }
      }
      close();
    };
  }
  window.__openDnd = openDnd;


  /* الصوت يقف لما التطبيق يروح للخلفية (بند الـonPause في أندرويد) */
  window.__pauseAudio = () => {
    try {
      const a = document.querySelector('audio');
      if (a && !a.paused) { a.pause(); }
      document.querySelectorAll('.play.is-playing').forEach(b => b.classList.remove('is-playing'));
      if (window.Player && Player.state().paused === false) { try { Player.toggle(); } catch (e) {} }
    } catch (e) {}
    return true;
  };
  document.addEventListener('visibilitychange', () => { if (document.hidden) window.__pauseAudio(); });

  /* زر/إيماءة الرجوع في أندرويد: تقفل الشيت، أو ترجع للشاشة اللي قبلها، ومش تخرج من التطبيق */
  window.addEventListener('popstate', e => {
    const sh = document.querySelector('.sheet');
    if (sh) { sh.remove(); return; }
    const st = e.state && e.state.s;
    if (st && st !== route) { render(st, true); return; }
    if (route !== 'home') { render('home', true); return; }
    if (window.AndroidBack && AndroidBack.exit) { AndroidBack.exit(); return; }
    render('home', true);
  });

  /* فحص ذاتي: هل المحتوى بيتحرك فعلًا؟ ?audit=1 */
  window.auditScroll = () => {
    const out = [];
    document.querySelectorAll('.screen').forEach(sc => {
      const cands = [...sc.querySelectorAll('*')].filter(el => {
        const st = getComputedStyle(el);
        return /auto|scroll/.test(st.overflowY) && el.scrollHeight > el.clientHeight + 2;
      });
      const box = cands[0] || sc;
      const before = box.scrollTop;
      box.scrollTop = 240;
      const moved = box.scrollTop > before;
      box.scrollTop = before;
      const mid = document.elementFromPoint(innerWidth / 2, innerHeight / 2);
      out.push({ screen: sc.className.replace('screen ', '').trim(),
        contentH: box.scrollHeight, viewH: box.clientHeight,
        overflows: box.scrollHeight > box.clientHeight + 2, scrolled: moved,
        touchAction: getComputedStyle(box).touchAction,
        hitInside: !!mid && (box.contains(mid) || box === mid),
        hitTag: mid ? mid.tagName + '.' + (mid.className || '') : null });
    });
    const pre = document.createElement('pre');
    pre.id = 'audit'; pre.textContent = JSON.stringify(out);
    document.body.appendChild(pre);
    return out;
  };

  setTheme(theme);
  render(route);
  if (/[?&]audit=1/.test(location.search)) setTimeout(window.auditScroll, 300);
  if (q.has('ses') && !q.get('surah')) setTimeout(startSession, 60);
  if (q.has('dnd')) setTimeout(openDnd, 60);
  if (q.has('rec')) setTimeout(openReciter, 90);
  if (q.has('prof')) setTimeout(openProfile, 90);
  if (q.has('tj')) setTimeout(() => openTajweed(q.get('tj')), 80);
  if (q.has('backup')) setTimeout(() => { openBackup(); if (q.get('tab') === 'in') setTimeout(() => document.querySelector('.ay-tab[data-bk="in"]')?.click(), 150); }, 80);
  if (q.has('pick')) setTimeout(openPicker, 400);
  if (q.get('page')) setTimeout(async () => { if (!window.MSURAH || window.MSURAH.page !== +q.get('page')) await openPage(+q.get('page')); }, 30);
  if (q.get('surah')) setTimeout(async () => {
    if (!window.MSURAH || window.MSURAH.n !== +q.get('surah')) await openSurah(+q.get('surah'));
    if (q.has('ses')) { setTimeout(startSession, 120); return; }
    if (!q.get('ayah')) return;
    const g = +q.get('ayah'); const ms = window.MSURAH;
    const a = ms && ms.ayahs.find(x => +x.g === g);
    openAyah(g, a ? +a.n : 1, a ? a.t : '');
    if (q.get('tab') === 'tr') setTimeout(() => document.querySelector('.ay-tab[data-tab="tr"]')?.click(), 120);
  }, 30);
  if (q.has('audbg')) setTimeout(() => { const s = Player.state(); const au = Player.audio; document.title = JSON.stringify({s, rs: au.readyState, err: au.error && au.error.code, src: (au.currentSrc||au.src||'').slice(-40)}); }, 4000);
  if (q.has('play') && window.Player) Player.playSurah(2);

  /* شاشة اختبار أرقام الآيات: ?aytest=1 — بترسم ١ / ١٢ / ١٢٣ / ٦٢٣٦ بنفس محرّك الصفحة */
  if (q.has('aytest')) setTimeout(() => {
    const T = ['١', '١٢', '١٢٣', '٦٢٣٦'];
    const lines = [{ t: 'surah-header', x: 'اختبار أرقام الآيات' }];
    T.forEach((n, i) => {
      lines.push({ t: 'text', x: 'بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ ' + n });
      lines.push({ t: 'text', x: 'ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ ' + T[(i + 1) % 4] });
    });
    window.MSURAH = { page: 1, segments: [], lines, pageSub: 'اختبار', title: 'اختبار الأرقام' };
    render('mushaf');
  }, 20);
  if (route === 'splash' && !still) setTimeout(() => render('welcome'), 2200);
  window.__go = render;
  window.addEventListener('resize', () => setTimeout(fitPageLines, 120));
  if (/[?&]fitdbg=1/.test(location.search)) setTimeout(() => {
    const pre = document.createElement('pre'); pre.id = 'audit';
    pre.textContent = JSON.stringify(window.__fitInfo ? window.__fitInfo() : null);
    document.body.appendChild(pre);
  }, 1600);
})();

/* play/pause toggle using the user's own play + pause icons */
document.addEventListener('click', e => {
  const b = e.target.closest('.play');
  if (!b) return;
  b.classList.toggle('is-playing');
  const img = b.querySelector('img[data-ic]');
  if (!img) return;
  const on = b.classList.contains('is-playing');
  const mode = document.documentElement.dataset.theme === 'light' ? 'light' : 'dark';
  img.dataset.ic = on ? 'pause' : 'play';
  img.src = `assets/icons/${img.dataset.ic}-${mode}.png`;
});

/* مفتاح عدم الإزعاج: يُخزَّن هنا، والتنفيذ الفعلي على أندرويد */
document.addEventListener('click', e => {
  const sw = e.target.closest('.row .switch');
  if (!sw || !window.Engine) return;
  const row = sw.closest('.row');
  const label = row?.querySelector('.row__t')?.textContent || '';
  if (label.includes('عدم الإزعاج')) {
    Engine.setSetting('dnd', Object.assign({}, Engine.settings().dnd, { enabled: sw.classList.contains('is-on') }));
  }
});
