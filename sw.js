'use strict';
/* ارفع الرقم مع كل تغيير في المحتوى ليُحدَّث المخزون على الأجهزة */
const CACHE = 'hadith-v6';
const SHELL = [
  './',
  './index.html',
  './app.css',
  './app.js',
  './share-card.js',
  './manifest.webmanifest',
  './fonts/cairo.ttf',
  './fonts/noto_naskh.ttf',
  './fonts/amiri_bold.ttf',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/apple-touch-icon.png',
  './icons/bukhari.png',
  './icons/muslim.png',
  './icons/header.jpg',
  './icons/art_divider.png',
  './icons/i3_home.png',
  './icons/i3_search.png',
  './icons/i3_bookmark.png',
  './icons/i3_settings.png',
  './icons/i3_quran_book.png',
  './icons/i3_quill.png',
  './icons/i3_book_open.png',
  './icons/i3_scroll.png',
  './icons/i3_misbaha.png',
  './icons/i3_star.png',
  './icons/i3_share.png',
  './icons/i3_copy.png',
  './icons/i3_lantern.png',
  './icons/i3_moon.png',
  './icons/i3_calendar_clock.png',
  './icons/i3_plus.png',
  './icons/i3_refresh.png',
  './icons/i3_trending.png',
  './icons/i3_trash.png',
  './icons/i3_check.png',
  './icons/i3_bell.png',
  './icons/i3_location.png',
  './icons/i3_volume_on.png',
  './icons/i3_volume_off.png',
  './icons/i3_vibrate.png',
  './icons/i3_palette.png',
  './icons/i3_brightness.png',
  './icons/i3_eye.png',
  './icons/i3_pause.png',
  './icons/i3_play.png',
  './icons/i3_stop.png',
  './icons/i3_repeat.png',
  './icons/i3_resize.png',
  './icons/i3_expand.png',
  './icons/i3_minus.png',
  './icons/i3_user.png',
  './icons/i3_info.png',
  './icons/i3_shield_check.png',
  './icons/i3_tasbih_counter.png',
  './icons/i3_mosque.png',
  './icons/i3_weather.png',
  './icons/i3_badge.png',
  './icons/i3_close.png',
  './icons/header.webp',
  './icons/light/ic_search.webp',
  './icons/light/ic_back.webp',
  './icons/light/ic_bell.webp',
  './icons/light/ic_book.webp',
  './icons/light/ic_books.webp',
  './icons/light/ic_copy.webp',
  './icons/light/ic_fav.webp',
  './icons/light/ic_gear.webp',
  './icons/light/ic_info.webp',
  './icons/light/ic_moon.webp',
  './icons/light/ic_narrator.webp',
  './icons/light/ic_share.webp',
  './icons/light/ic_today.webp',
  './icons/light/ic_close.webp',
  './icons/light/ic_logo.webp',
  './icons/light/art_divider.png',
  './icons/light/art_splash.png'
];
/* بيانات الكتب ~٦٨ ميجابايت: تُخزَّن بعد تركيب الـSW، وفشلها لا يمنع التثبيت */
const DATA = [
  './data/bukhari.json', './data/muslim.json', './data/sharh_bukhari.json',
  './data/sharh_muslim.json', './data/sharh2_bukhari.json', './data/asbab.json', './data/sharh3_bukhari.json', './data/sharh4_bukhari.json', './data/sharh5_muslim.json', './data/narrations.json', './data/kitabs.json',
  './data/takhrij.json', './data/extras.json', './data/cities.json'
];
self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(async c => {
    await c.addAll(SHELL);
    c.addAll(DATA).catch(() => {});
  }).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET') return;
  e.respondWith(caches.match(e.request).then(hit => hit || fetch(e.request).then(res => {
    const copy = res.clone();
    caches.open(CACHE).then(c => c.put(e.request, copy)).catch(() => {});
    return res;
  }).catch(() => caches.match('./index.html'))));
});
