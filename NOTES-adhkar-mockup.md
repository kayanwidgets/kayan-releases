# إعادة بناء شاشات الأذكار على ماكيت المالك (قرار 2026-12-23)

The owner rejected the first adhkar renders («ولا فيها شكل من دي خالص»). The mockup is now the
design. Reproduce it; do not reinterpret. Decisions taken with Main:

- Real counts from the dataset, inside the mockup's own pill form «( ٣٣ ذكرا )». The mockup's
  33 / 78 / 17 are placeholders and are never printed.
- Two cards for الصباح and المساء, as drawn, both opening chapter 27 (the book keeps them as one
  chapter, 28 records, 27 of them dhikr). Each screen is titled with its own time. Say this
  plainly in every report: the two cards lead to the same adhkar; the wording is what changes
  (dhikr-093's reference carries «وإذا أمسى قال...»).
- «استماع» stays visible as the mockup has it, wired to nothing; Main explains it to the owner.
- Three thumbnails must be sourced with a licence and photographer named: sunrise over a green
  field, prayer beads, a bed with a warm lamp. /downloads has only the Istanbul mosque.
  Never use the mockup's own artwork as a thumbnail.
- Carried over inside his design: Arabic number agreement (ArabicText.babs/adhkar), a readable
  source line (13sp), and a filter strip that shows all four chips with no cut edge.

## Cards (screen 1)
| card | subtitle | source | real count |
| --- | --- | --- | --- |
| أذكار الصباح | للبداية الطيبة والنشاط | ch.27 | 27 |
| أذكار المساء | للسكينة والطمأنينة | ch.27 | 27 |
| أذكار متنوعة | لكل وقت وحين | all chapters except ch.27 | 259 |
| أذكار النوم | لنوم هادئ وراحة كبيرة | theme النوم (5 أبواب) | 26 |

Filter chips: الكل، الصباح، المساء، متنوعة — one row, no cut edge, «الكل» selected.

## Screen 2 (one dhikr)
Arch frame holding the dhikr on the photo; reference under it as «(رواه ابن ماجه)» from the
record's own reference; ring counter with «من ٣٣» inside; استماع / مشاركة round buttons;
«تم التسبيح» pill; السابق / التالي pager.

## Done already (committed)
- Dataset parsed by a testable JSON reader (no org.json: the harness only has stubs).
  shot.AdhkarDataTest: 132 chapters, 293 records, 286 dhikr, 20 with a count, 19 with a target
  (dhikr-107 states two counts, so no target), every chapter in exactly one theme.
- Prayer notifications now carry adhkar: Fajr and Maghrib → ch.27, Dhuhr/Asr/Isha → ch.25
  without dhikr-082/083. shot.NotifAdhkarTest covers all five slots. PrayerTimes.NAMES order is
  Fajr, Dhuhr, Asr, Maghrib, Isha — Maghrib is index 3.
- ArabicText.babs/adhkar + shot.ArabicCountTest.

## Not done
- The mockup layout itself (Ornaments.java is written: arch panel, ornament rule, thumbnail ring).
- Sourcing the three photos.
- Web parity for all of this.
