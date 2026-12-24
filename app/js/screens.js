const LIVE = () => window.LIVE || {home:{pct:75,wird:'12 صفحة'},stats:{pct:92,total:'28 ساعة 15 دقيقة'},achievement:{sessions:50,minutes:420,days:7},review:{due:3}};
/* ═══════════════════════════════════════════════════════════
   الشاشات — built to match the owner's UI kit
   ═══════════════════════════════════════════════════════════ */
const AY = (window.QURAN_BAQARAH || []).slice(0, 5);

const toAr = n => String(n).replace(/[0-9]/g, d => '٠١٢٣٤٥٦٧٨٩'[d]);
const userName = () => ((window.Engine && Engine.settings().name) || '').trim() || 'صديقي';
const userInitial = () => (((window.Engine && Engine.settings().name) || '').trim().charAt(0)) || '';
const reciterName = () => (window.Player ? Player.reciterInfo().name : 'الشيخ محمود خليل الحصري');
const reciterRiwayah = () => (window.Player ? Player.reciterInfo().riwayah : 'رواية حفص عن عاصم');
const rosette = n => `<span class="ayah-no">${toAr(n)}</span>`;

const S = {};

/* ── 1 · شاشة البداية ── */
S.splash = () => `
<section class="screen sp">
  <div class="sp__art" role="img" aria-label=""></div>
  <div class="sp__body">
    <h1 class="sp__title">القرآن الكريم</h1>
    <p class="sp__tag">نور لحياتك.. وهدى لقلبك</p>
  </div>
  <div class="sp__bar"><i></i></div>
</section>`;

/* ── 2 · الترحيب ── */
S.welcome = () => `
<section class="screen wl">
  <div class="wl__top">
    <div class="wl__sky" role="img" aria-label=""></div>
  </div>
  <div class="wl__card">
    <h1 class="wl__title">مرحبا بك في<br>القرآن الكريم</h1>
    <p class="wl__sub">رحلة إيمانية لحفظ القرآن<br>بسهولة ويسر</p>
    <button class="btn wl__cta" data-go="features">ابدأ رحلتك <span class="btn__arrow">←</span></button>
    <div class="dots"><i class="on"></i><i></i><i></i></div>
  </div>
</section>`;

/* ── 3 · مميزات التطبيق ── */
S.features = () => `
<section class="screen ft">
  <div class="ft__star">${ic('achievements', 'star')}</div>
  <h1 class="h1 center">مميزات التطبيق</h1>
  <ul class="featlist">
    ${[
      ['mushaf', 'حفظ القرآن بذكاء'],
      ['listen', 'الاستماع بأصوات مميزة'],
      ['review', 'مراجعة متدرجة'],
      ['tajweed', 'التجويد والتعلم'],
      ['stats', 'إحصائيات وإنجازات'],
      ['download', 'عمل بدون إنترنت']
    ].map(([i, t]) => `<li class="feat"><span class="feat__ic">${ic(i)}</span><span class="feat__t">${t}</span></li>`).join('')}
  </ul>
  <button class="btn ft__next" data-go="level">التالي <span class="btn__arrow">←</span></button>
</section>`;

/* ── 4 · اختر مستواك ── */
S.level = () => `
<section class="screen lv">
  <div class="head">
    <h1 class="h1">اختر مستواك</h1>
    <p class="sub">مستواك في حفظ القرآن</p>
  </div>
  <div class="levels">
    ${[
      ['learn', 'مبتدئ', '(القراءة فقط)'],
      ['tajweed', 'متوسط', '(الجزء أو أكثر)', true],
      ['levels', 'متقدم', '(الحفظ كامل)']
    ].map(([i, t, s, on]) => `
      <button class="level${on ? ' is-on' : ''}" data-level>
        <span class="level__ic">${ic(i)}</span>
        <span class="level__txt"><b>${t}</b><small>${s}</small></span>
      </button>`).join('')}
  </div>
  <button class="btn lv__next" data-go="goal">التالي <span class="btn__arrow">←</span></button>
</section>`;

/* ── 5 · حدد أهدافك ── */
S.goal = () => `
<section class="screen gl">
  <div class="gl__sky" role="img" aria-label=""></div>
  <div class="head center">
    <h1 class="h1">حدد أهدافك</h1>
    <p class="sub">كم تريد حفظه؟</p>
  </div>
  <div class="counter">
    <button class="rbtn" data-step="1" aria-label="أكثر"><i>+</i></button>
    <div class="counter__ring"><span id="juzLabel">جزء<br>واحد</span></div>
    <button class="rbtn" data-step="-1" aria-label="أقل"><i>−</i></button>
  </div>
  <p class="muted center gl__in">في خلال</p>
  <div class="chips">
    <button class="chip">3 أشهر</button>
    <button class="chip is-on">6 أشهر</button>
    <button class="chip">سنة</button>
  </div>
  <button class="btn gl__next" data-go="home">التالي <span class="btn__arrow">←</span></button>
</section>`;

/* ── 6 · الرئيسية ── */
S.home = () => `
<section class="screen hm">
  <header class="hm__top">
    <div class="greet"><span class="greet__hi">السلام عليكم</span>${(window.Engine && Engine.settings().name || '').trim() ? `<span class="greet__name">${userName()}</span>` : ''}</div>
    <div class="hm__actions">
      ${userInitial() ? `<span class="avatar" data-profile role="button" tabindex="0" aria-label="الملف الشخصي">${userInitial()}</span>` : ''}
    </div>
  </header>

  <div class="goalring">
    <svg class="goalring__svg" viewBox="0 0 200 200" aria-hidden="true">
      <defs><linearGradient id="goldRing" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" stop-color="#FBEBC8"/><stop offset=".45" stop-color="#DDB271"/><stop offset="1" stop-color="#A9762F"/>
      </linearGradient></defs>
      <circle cx="100" cy="100" r="84" class="ring__track"/>
      <circle cx="100" cy="100" r="84" class="ring__value" pathLength="100"/>
    </svg>
    <div class="goalring__center">
      <span class="goalring__pct">${LIVE().home.pct}<i>%</i></span>
      <span class="goalring__cap">من هدفك</span>
    </div>
  </div>

  <div class="wird card">
    <div class="wird__right"><span class="wird__title">ورد اليوم</span><span class="wird__meta">${LIVE().home.wird}</span></div>
    ${ic('mushaf', 'wird__icon')}
  </div>

  <div class="tiles">
    <a class="tile" data-go="review">${ic('review')}<span>المراجعة</span></a>
    <a class="tile" data-go="achievement">${ic('achievements')}<span>المحفوظ</span></a>
    <a class="tile" data-go="tajweed">${ic('recite')}<span>التجويد</span></a>
    <a class="tile" data-go="stats">${ic('stats')}<span>الإحصائيات</span></a>
  </div>

  <nav class="tabbar">
    <a class="tab is-on" data-go="home">${ic('home')}<span>الرئيسية</span></a>
    <a class="tab" data-go="mushaf">${ic('mushaf')}<span>المصحف</span></a>
    <a class="tab" data-go="stats">${ic('stats')}<span>التقدم</span></a>
    <a class="tab" data-go="settings">${ic('settings')}<span>المزيد</span></a>
  </nav>
</section>`;

/* ── 7 · المصحف ── */
S.mushaf = () => {
  const live = window.MSURAH;
  const num = (n) => String(n).replace(/[0-9]/g, d => '٠١٢٣٤٥٦٧٨٩'[d]);
  let title = 'سورة البقرة', body = '', pageNo = '', pageSub = '', p = null;
  if (live && live.lines) {
    p = live.page;
    const BAS = 'بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ';
    const short = live.lines.length < 15;
    const withAynum = (txt) => String(txt).replace(/([\u0660-\u0669]+)/g, '<span class="aynum"><i><b>$1</b></i></span>');
    /* السطر المطبوع: نص المصحف بأكواد خط الصفحة (qpcV2) — عرضه الطبيعي من الخط نفسه */
    body = `<div class="mslines${short ? ' mslines--short' : ''}">` + live.lines.map(l =>
      l.t === 'surah-header' ? `<div class="msline msline--band">${l.x}</div>`
      : l.t === 'basmala' ? `<div class="msline msline--bas msline--bsml">\uFDFD</div>`
      : (l.q ? `<div class="msline msline--qpc${l.c ? ' msline--mid' : ''}">${l.q}</div>` : `<div class="msline">${withAynum(l.x)}</div>`)).join('') + '</div>';
    title = live.title || 'المصحف';
    pageNo = `${num(p)} / ${num(604)}`;
    pageSub = live.pageSub || '';
  } else if (live && live.page) {
    p = live.page;
    const parts = [];
    live.segments.forEach(seg => {
      if (seg.first) {
        parts.push(`<div class="surah-band">سُورَةُ ${seg.name}</div>`);
        if (seg.n !== 1 && seg.n !== 9) parts.push('<div class="basmala">بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ</div>');
      }
      parts.push(seg.ayahs.map(a => `<span class="ayah" data-g="${a.g}" data-a="${a.n}">${a.t} ${rosette(a.n)}</span>`).join(' '));
    });
    body = parts.join(' ');
    title = live.title || 'المصحف';
    pageNo = `${num(p)} / ${num(604)}`;
    pageSub = live.pageSub || '';
  } else {
    const AY = live ? live.ayahs : (window.AY || []);
    body = live
      ? live.ayahs.map(a => `<span class="ayah" data-g="${a.g}" data-a="${a.n}">${a.t} ${rosette(a.n)}</span>`).join(' ')
      : (window.AY || []).map(v => `${v.t} ${rosette(v.n)}`).join(' ');
    if (live) title = 'سورة ' + live.name;
    pageNo = '١ / ٦٠٤';
  }
  const showBas = live && live.n !== 9 && live.n !== 1 && !live.page;
  return `
<section class="screen ms">
  <header class="hdr">
    <button class="hdr__btn" data-go="home">${ic('back')}</button>
    <span class="hdr__t" data-picker role="button" tabindex="0">${title}</span>
    <span class="hdr__end"><button class="hdr__btn" data-picker aria-label="بحث">${ic('search')}</button></span>
  </header>
  <div class="page">
    <div class="page__frame${live && live.lines ? ' page__frame--lines' : ''}">
      ${showBas ? `<div class="basmala">بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ</div>` : ''}
      ${live && live.lines ? body : `<p class="ayahs">${body}</p>`}
    </div>
    <div class="page__foot">
      <span class="page__no" id="pageNo">${pageNo}</span>
      ${pageSub ? `<span class="page__sub">${pageSub}</span>` : ''}
      ${p ? `<span class="page__nav"><button class="page__arrow" data-page="${p + 1}" aria-label="الصفحة التالية"><i class="chev chev--l"></i></button><button class="page__arrow" data-page="${p - 1}" aria-label="الصفحة السابقة"><i class="chev chev--r"></i></button></span>` : ''}
    </div>
  </div>
  <div class="player">
    <div class="player__bar"><i></i></div>
    <div class="player__times"><span>02:17</span><span>10:24</span></div>
    <div class="player__ctl">
      <span class="pill pill--info">${ic('listen')}القارئ</span>
      <button class="play" aria-label="تشغيل">${ic('play')}</button>
      <button class="pill" data-repeat>التكرار</button>
    </div>
  </div>
</section>`;
};

/* سهمَي التقديم/الرجوع: مرسومين في الكود، مش حروف، عشان الاتجاه ما يتقلبش في RTL */
const sk = dir => `<svg class="sk sk--${dir}" viewBox="0 0 26 16" aria-hidden="true"><path d="M11 1.2 L19 8 L11 14.8 Z M2 1.2 L10 8 L2 14.8 Z"/><rect x="20.6" y="1.2" width="2.6" height="13.6" rx="1.3"/></svg>`;

/* ── 8 · استمع وتعلم ── */
S.listen = () => `
<section class="screen ls">
  <header class="hdr">
    <button class="hdr__btn" data-go="home">${ic('back')}</button>
    <span class="hdr__t">استمع وتعلم</span>
    <button class="hdr__btn">${ic('listen')}</button>
  </header>
  <div class="reciter"><div class="reciter__ring">
    <div class="reciter__in" data-reciter role="button" tabindex="0"><b>${reciterName()}</b><small>${reciterRiwayah()}</small></div>
  </div></div>
  <div class="track">
    <div class="track__bar"><i></i></div>
    <div class="track__times"><span>02:17</span><span>10:24</span></div>
  </div>
  <div class="controls">
    <button class="ctl ctl--skip" data-act="back" aria-label="رجوع ١٠ ثواني">${sk('back')}</button>
    <button class="play play--circle" data-act="toggle" aria-label="تشغيل">${ic('play')}</button>
    <button class="ctl ctl--skip" data-act="fwd" aria-label="تقديم ١٠ ثواني">${sk('fwd')}</button>
  </div>
  <div class="optrow">
    <button class="pill pill--ghost pill--off" disabled aria-disabled="true" title="غير متاح في النسخة دي">جودة</button>
    <button class="pill pill--ghost pill--off" disabled aria-disabled="true" title="غير متاح في النسخة دي">موقت</button>
    <button class="pill pill--ghost" id="speedPill">${ic('speed')}سرعة</button>
  </div>
</section>`;

/* ── 9 · التجويد ── */
S.tajweed = () => `
<section class="screen tj">
  <header class="hdr">
    <button class="hdr__btn" data-go="home">${ic('back')}</button>
    <span class="hdr__t">التجويد</span>
    <button class="hdr__btn">${ic('tajweed')}</button>
  </header>
  <div class="letter"><span>ق</span></div>
  <p class="letter__desc">مخرج الحرف من أقصى اللسان</p>
  <div class="wave">${Array.from({length: 34}, (_, i) => `<i style="--h:${8 + Math.round(26 * Math.abs(Math.sin(i * 1.7)))}px"></i>`).join('')}</div>
  <button class="play play--sm" aria-label="تشغيل">${ic('play')}</button>
  <div class="tj__pills">
    <button class="pill" data-tj="1">${ic('tajweed')}القواعد</button>
    <button class="pill">${ic('bookmark')}المفضلة</button>
  </div>
</section>`;

/* ── 10 · المراجعة المتدرجة ── */
S.review = () => `
<section class="screen rv">
  <div class="head">
    <h1 class="h1">المراجعة المتدرجة</h1>
    <p class="sub">اختر المرحلة المناسبة</p>
  </div>
  <ol class="stages">
    ${[
      ['المرحلة الأولى', '(الآيات السابقة)'],
      ['المرحلة الثانية', '(مراجعة سريعة)'],
      ['المرحلة الثالثة', '(تثبيت المحفوظ)']
    ].map(([t, s], i) => `<li class="stage"><span class="stage__dot${i === 0 ? ' is-done' : ''}">${i === 0 ? ic('check') : i + 1}</span><span class="stage__txt"><b>${t}</b><small>${s}</small></span></li>`).join('')}
  </ol>
  <button class="btn rv__go" data-go="mushaf">ابدأ المراجعة <span class="btn__arrow">←</span></button>
</section>`;

/* ── 11 · إنجازك ── */
S.achievement = () => `
<section class="screen ac">
  <h1 class="h1 center">إنجازك</h1>
  <div class="medal">
    <div class="medal__ribbon"></div>
    <div class="medal__disc">★</div>
  </div>
  <p class="medal__grade">ممتاز</p>
  <p class="medal__what">أكملت حفظ جزء عم</p>
  <div class="stats3">
    <div class="stat"><b>${LIVE().achievement.sessions}</b><small>جلسة</small></div>
    <div class="stat"><b>${LIVE().achievement.minutes}</b><small>دقيقة</small></div>
    <div class="stat"><b>${LIVE().achievement.days}</b><small>أيام</small></div>
  </div>
  <button class="btn ac__share">${ic('share')}مشاركة إنجازك</button>
</section>`;

/* ── 12 · إحصائياتك ── */
S.stats = () => `
<section class="screen st">
  <header class="hdr">
    <button class="hdr__btn" data-go="home">${ic('back')}</button>
    <span class="hdr__t">إحصائياتك</span>
    <button class="hdr__btn">${ic('stats')}</button>
  </header>
  <div class="tabs"><button class="tab2 is-on">العام</button><button class="tab2">الشهر</button><button class="tab2">الأسبوع</button></div>
  <div class="donut">
    <svg viewBox="0 0 120 120"><circle cx="60" cy="60" r="52" class="dtr__t"/><circle cx="60" cy="60" r="52" class="dtr__v" pathLength="100"/></svg>
    <div class="donut__c"><b>${LIVE().stats.pct}<i>%</i></b><small>نسبة الإنجاز</small></div>
  </div>
  <div class="bars">
    ${['س','ح','ن','ث','ر','خ','ج'].map((d, i) => `<div class="bar"><i style="--h:${[42, 68, 30, 84, 56, 74, 48][i]}%"></i><span>${d}</span></div>`).join('')}
  </div>
  <div class="total card"><span>إجمالي الوقت</span><b>${LIVE().stats.total}</b></div>
  <nav class="tabbar">
    <a class="tab" data-go="home">${ic('home')}<span>الرئيسية</span></a>
    <a class="tab" data-go="mushaf">${ic('mushaf')}<span>المصحف</span></a>
    <a class="tab is-on" data-go="stats">${ic('stats')}<span>التقدم</span></a>
    <a class="tab" data-go="settings">${ic('settings')}<span>المزيد</span></a>
  </nav>
</section>`;

/* ── 13 · الإعدادات ── */
S.settings = () => `
<section class="screen se">
  <header class="hdr hdr--plain"><span class="hdr__t">الإعدادات</span><button class="hdr__btn" aria-label="الملف الشخصي">${ic('profile')}</button></header>
  <ul class="rows">
    ${[
      ['notifications', 'التنبيهات', 'قريباً'],
      ['calendar', 'عدم الإزعاج المجدول', 'أندرويد فقط'],
      ['learn', 'اللغة والخط', 'قريباً'],
      ['listen', 'التحكم في الصوت'],
      ['download', 'التحميل بدون إنترنت', 'قريباً'],
      ['sync', 'النسخ الاحتياطي'],
      ['lock', 'الخصوصية', 'قريباً'],
      ['learn', 'حول التطبيق', 'قريباً'],
      ['share', 'مشاركة التطبيق', 'قريباً']
    ].map(([i, t, badge]) => `<li class="row"${t.includes('عدم الإزعاج') ? ' data-dnd="1" role="button" tabindex="0"' : (t === 'النسخ الاحتياطي' ? ' data-backup="1" role="button" tabindex="0"' : (t === 'التحكم في الصوت' ? ' data-go="listen" role="button" tabindex="0"' : ''))}><span class="row__ic">${ic(i)}</span><span class="row__t">${t}</span>${badge ? `<span class="${badge === 'قريباً' ? 'badge--soon' : 'badge'}">${badge}</span>` : ''}<span class="row__chev">›</span></li>`).join('')}
    <li class="row row--switch">
      <span class="row__ic">${ic('notifications')}</span>
      <span class="row__t">الوضع الليلي</span>
      <button class="switch is-on" data-theme-toggle aria-label="الوضع الليلي"><i></i></button>
    </li>
  </ul>
</section>`;

window.S = S;
