/* مصادر التلاوة — mp3quran.net للسورة كاملة، islamic.network للآية الواحدة.
   البنا متاح سورة كاملة فقط، فما ينفعش يكون قارئ المراجعة. */
window.AUDIO = {
  order: ['husary', 'minshawi', 'banna'],
  default: 'husary',
  reciters: {
    husary: { name: 'الشيخ محمود خليل الحصري', short: 'الحصري', riwayah: 'رواية حفص عن عاصم',
      full: 'https://cdn.mp3quran.net/audio/mahmoud-husary/r1/', ayah: 'ar.husary',
      fullSource: 'mp3quran.net (id 118)', ayahSource: 'islamic.network / ar.husary' },
    minshawi: { name: 'الشيخ محمد صديق المنشاوي', short: 'المنشاوي', riwayah: 'رواية حفص عن عاصم',
      full: 'https://cdn.mp3quran.net/audio/muhammad-minshawi/r1/', ayah: 'ar.minshawi',
      fullSource: 'mp3quran.net (id 112)', ayahSource: 'islamic.network / ar.minshawi' },
    banna: { name: 'الشيخ محمود علي البنا', short: 'البنا', riwayah: 'رواية حفص عن عاصم',
      full: 'https://cdn.mp3quran.net/audio/mahmoud-banna/r1/', ayah: null,
      fullSource: 'mp3quran.net (id 121)', ayahSource: null }
  },
  surahUrl: function (rec, n) {
    const r = AUDIO.reciters[rec] || AUDIO.reciters[AUDIO.default];
    return r.full + String(n).padStart(3, '0') + '.mp3';
  },
  ayahUrl: function (rec, global) {
    const r = AUDIO.reciters[rec] || AUDIO.reciters[AUDIO.default];
    const ed = r.ayah || AUDIO.reciters[AUDIO.default].ayah;
    return 'https://cdn.islamic.network/quran/audio/128/' + ed + '/' + global + '.mp3';
  },
  canAyah: function (rec) { const r = AUDIO.reciters[rec]; return !!(r && r.ayah); }
};
