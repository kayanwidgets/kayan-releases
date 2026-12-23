# Next run — where this stands (22 Dec, 12:33)

Build: `cd /workspace/hadith/app && ANDROID_HOME=/tmp/sdk JAVA_HOME=/tmp/jdk-17.0.21.1+2 ./build.sh`
Renders: `cd /workspace/hadith/test && ANDROID_HOME=/tmp/sdk JAVA_HOME=/tmp/jdk-17.0.21.1+2 SHOTS_DIR=/tmp/shots bash run_shots.sh`
Shots land in /tmp/shots, copy the ones I need to /downloads/shots/ and look at them with `tools read`.

## Done and verified this run (0.1.4, signed, versionCode 4)
- Home rebuilt to his mockup: new `tools/gen_header.py` draws the arch header (cream page, gold double
  frame, violet sky inside the arch, crescent, mosque, lanterns outside the arch, foot melted into the
  page colour). Verified in light and dark renders.
- Display face: Aref Ruqaa rejected (illegible shaping for الأحاديث/الصحيحة, proven in PIL and Android).
  Amiri Bold bundled as `res/font/amiri_bold.ttf`; `Ui.display()` points at it.
- Title lines tightened (second line topMargin -14dp), search pill has the magnifier on the left.
- Notification system (new packages `prayer/` and `notify/`):
  - `prayer/PrayerTimes.java` + `prayer/Method.java` — on-device solar calculation, 8 methods.
    VERIFIED against api.aladhan.com for Cairo 22-12-2026 (method 5): identical to the minute.
  - `notify/Plan.java` — master, per-prayer switches, pre-adhan 0/5/10/15, method, place (location or
    24 Egyptian cities), extra reminders 1..10 with per-reminder time/type/switch, spread() defaults.
  - `notify/Scheduler.java` — one alarm per slot, exact when allowed, re-arms after each fire.
  - `notify/AlarmReceiver.java`, `notify/Notifier.java` (channel `reminders`, title per kind, hadith body,
    tap opens the hadith), `notify/UniqueHadith.java` (no repeat in a day, `notif_shown` table, UserDb v2).
  - BootReceiver now also handles MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED.
  - Settings screen has the full section; verified in light and dark renders.
- Not shipped on purpose: adhkar type (no sourced adhkar dataset — must not author religious text).

## Done after the 83 MB DB arrived (checksum verified b3538273…)
- `assets/hadith.db` replaced with the 83 MB DB (APK now 19.4 MB, still signed with the same key).
- `data/HadithExtras.java`: takhrij / extras / parallels readers, ALWAYS `status = 'accepted'` for extras.
- Detail page: التخريج card (collections + متّفق عليه + the source's caveat + credit), الشرح card
  (grade pill, explanation, الفوائد, معاني الكلمات, reference, HadeethEnc credit link), «رواية أخرى»
  card (collection + other id + wording). Cards are omitted entirely when there is no data.
- Verified in renders: bukhari:3902 shows all three blocks; bukhari:1 (no extras) hides the sharh card.
- Test harness now renders scrolled detail shots (`shotAt`, ids 08c/08d/08e) for the lower cards.

## Still to do
1. Results + detail restyle to the mockup (navy rows with 3D icons; ivory detail with double gold frame,
   quill, labelled rows with purple icons, «صحيح» chip, hide معلومات إضافية when empty).
3. Wire the 16 verified icon crops (/downloads/shots/crops/L1-8, D1-8) into the bottom bar and home tiles.
   Mapping from my eye check: L1 search, L2 book, L3 heart, L4 calendar, L5 crescent, L6 star-gear,
   L7 bell, L8 paper-plane. The mockup's own bottom bar is cropped out of the mock image, so which four
   belong in the bar is a decision to confirm with the parent rather than guess.
4. The numbered master-prompt checklist (parent wants it with the next APK).

## 12:56 — real header art wired, reported to parent
- Parent sent /downloads/header-art-real-9bf5ab6e.png (1920x1400) and -short (1920x1000). Used the SHORT one, full-bleed, no scrim, status-bar padding removed. Alpha of last 14% extended smoothly to 0 in `res/drawable-nodpi/header_real.png` (colour untouched) so it meets page bg with no seam (measured: page colour exactly at the seam both modes).
- Old art_header.png deleted; no drawn vector header remains.
- Tiles: icon_l2 book (البخاري), icon_l6 medallion (مسلم), icon_l3 heart (المفضلة), icon_l4 calendar (حديث اليوم).
- Icon captions: light tiles had Arabic baked in. Now icon_l*/icon_d* keep only the largest connected alpha component -> letters gone. A small grey contact-shadow dot remains under the book at 46dp.
- Detail bottom: one wide purple «إضافة إلى المفضلة» button; copy+share moved to the top bar.
- Build 0.1.5 (code 5), 27,316,376 bytes, sha256 5efe5a5e5deaa3c3ee6b754e5e0d40036daaa9de22891eb1d0785dda521ba1a4, copied to /downloads/hadith-0.1.5-real-art.apk. NOT sent yet (parent holds APK until final).
- Reported 12:55 with 5 renders + font sheet.
OPEN: (a) which four icons in the bottom bar; (b) whether to build real sort/filter behind «ترتيب»/«تصفية» pills; (c) vary row icons per collection; (d) trim the shadow dot under the book; (e) refresh the checklist file; (f) bump version before the next APK.

## 13:05 — icons wired, sort/filter real, reported
- 42 icons in res/drawable-nodpi as i3_*.png (from /downloads/icons-3d-42-3361988a.zip, unzipped /tmp/icons3d).
- BottomNav: i3_home/search/bookmark/settings 26dp, no tint, alpha .62 when unselected.
- Tiles (mockup order): row1 star=المفضلة, quran_book=البخاري; row2 lantern=حديث اليوم, quill=مسلم. Tiles fixed 150dp tall (MATCH_PARENT collapsed to 0 before).
- Cards.daily now compact horizontal (icon 56 + title/2 lines/meta).
- Result rows: rowMark() picks scroll/bookmark/misbaha/lantern by id hash.
- Repository: SORT_* constants, Hit.rid (rowid appended to bodySearch select only), sortHits(); search(q,coll,sort,limit,offset).
- SearchActivity: header row (lens right / title / back left), sort+filter pills at bottom, AlertDialog single-choice, bab filter in memory from current results.
- Build 0.1.6 file /downloads/hadith-0.1.6-icons.apk (31.1MB, sha256 32e6c8e7...). CANNOT be attached: 20MB message limit. Ask parent how to move it.
- Renders + mockup side-by-side: /downloads/shots/compare-1.png, mock-home/results/detail.png (crops of 93826).
- Reported 13:04. Open: row preview line vs mockup's none; daily card icon side; detail corner art + bottom wave; measurement pass 320/360/393/412.

## NEXT: tasbih (todo-01MAEPB97RRMH623TRCBBAGQ31)
Design: /downloads/93845-a880d6b3-4fa76c59.jpg (normal screen, 9 blocks top->bottom) and /downloads/93843-50f4bee9-0f1d6803.jpg (floating bubble + expanded panel).
Build order: Dhikr model + TasbihStore (SharedPreferences: count, target, dhikr index, sessions list, total) -> TasbihActivity (his 9 blocks, measured in dp) -> TasbihSettings -> floating bubble overlay service (SYSTEM_ALERT_WINDOW + foreground service, draggable, expandable panel, pause/reset/change dhikr/close, colour+size+alpha+show-count) -> renders both modes + honest list of Android limits.

## 13:20 — normal tasbih built and reported
- New files: tasbih/Dhikr.java (12 defaults + custom via JSON), tasbih/TasbihStore.java (SharedPreferences: count/target/dhikr/custom/total/lastSession/sessions/bubble x/y/colour/size/alpha/showCount/paused; synchronized tap() and reset() that banks the session), tasbih/BeadRing.java (drawn 33-bead ring + tassel), TasbihActivity.java (his 9 blocks), manifest entry, home row entry under the tiles.
- Test harness: Shots.java now reads -Dshot.w / -Dshot.h so widths can be rendered; adds 30/31-tasbih shots.
- Reported 13:20 with both modes.
- NEXT for tasbih: floating bubble (SYSTEM_ALERT_WINDOW + foreground service, drag, expand panel per 93843), bubble settings (colour/size/alpha/show count), click sound, skyline background, lift «من N» a few dp, width pass, then the test list he wrote.
- Also pending: APK upload link when final (31MB, cannot attach).

## Run 13:20-13:36 — tasbih visual pass (his nine fixes)
Done and seen in renders (393 dp, 1080x2340):
1. Misbaha rebuilt: glossy 3D purple beads, gold rim per bead, radial gloss, evenly spaced so
   they touch, 3 larger gold separator beads, gold cap + purple tassel skirt off the lower right.
2. Big count (84sp, Noto Naskh bold) centred in the ring with «من N» under it and clear air
   above the tap button. NOTE: Cairo 900 has no Arabic-Indic digits in this build — U+0660
   rendered as tofu boxes, so the count/total switched to Noto Naskh bold.
3. Tap button: thick gold rim + deep purple face + drawn tap-hand glyph + «تسبيح».
4. Pills right-to-left now: إضافة ذكر, تحديد هدف, إعادة التصفير (was reversed).
5. «تحديد هدف» uses a drawn bullseye (gold ring, purple ring, gold dot) instead of the badge.
6. Percentage pill moved to the right end of the progress row.
7. «سجل التسبيحات» pill carries the bar-chart icon as a compound drawable (no overlap).
8. Background: crops of HIS OWN sheet (art_skyline_left/right.png, alpha-faded at the inner
   edge and top) at the two bottom corners + the 3D lantern top corners, subtle in both modes.
9. Night gold lifted: values-night gold_edge #99E8C25E / gold_edge_soft #66F2D98A; BeadRing
   uses #F2CB55 in night. Gold now reads gold on the dark surface.
Also: goal chips reordered to 33/100/1000 (33 right, gold, check to its right) to match the
sheet, and every number on the screen is Arabic-Indic.
Harness: Shots.tapTasbih() finds the «تسبيح» button and taps 33 times before the shot, so the
renders show a real count (dark shows 66 because the store persists between the two shots).

Still open: the tassel is a drawn approximation (gold cap + skirt), not the flowing strand art
of his sheet; the count glyph sits high in its box because of Naskh line metrics.
Next: floating bubble + panel (his second sheet), bubble settings, click sound, then the test
list, then the final APK upload + sha256.

## Run 13:57 (22 Dec)
- Sent the two clean 393 dp tasbih renders after removing the lanterns (agentmsg-01MAESDTE26PJEQ3J2399DE0T2).
- Dhikr list built as its own screen: `DhikrPickerActivity` (grouped, search box, source line, default target chip,
  selected row tinted, "أضف ذكرك" footer with the same custom-entry dialog). `TasbihActivity.pickDhikr()` now opens it;
  `onResume` reloads the list so the tasbih screen picks up the choice.
- `tasbih/Dhikr.java` rewritten: text + source + group + target. 8 entries, all Bukhari, each wording sliced
  character-exact out of `matn` in the shipped DB (so no retyped Arabic):
  6405, 6406, 6682, 3293, 6307, 3370, 4564, 1154. Targets: 100 where the hadith itself names 100 (6405, 3293), else 33 (Ibrahimiyya 10).
- DB finding that blocks the Muslim entries: for `coll='muslim'`, `matn` holds only the first matn of a chapter block and
  `text_plain` holds the whole block, so the row's `number` is the block's, not the dhikr's. Example: `muslim 1` matn =
  "لا تكذبوا علي..." while text_plain carries "الحمد لله تملأ الميزان". So an exact Muslim number cannot be read from this
  table; the list ships Bukhari only until that is fixed (no invented numbering).
- Renders: `/downloads/shots/32-dhikr-list-light.png`, `33-dhikr-list-dark.png` (393 dp).
- Next: floating bubble (SYSTEM_ALERT_WINDOW + foreground service, draggable, tap to count, expand panel per 93843),
  bubble settings, click sound, then his test list, then version bump + one-tap download link + sha256.

## Run 14:00 (22 Dec) — parent follow-ups
- Back button in the tasbih flow moved to the RIGHT on TasbihActivity (gear now left). DhikrPicker already right.
- "التهييل" was a font artefact, not a typo: file said التهليل; Noto Naskh renders lam-lam like yaa. Group headers
  now use Ui.display() (Cairo 900). All labels I authored proofread and correct.
- Matn check against sunnah.com: 6406 order (العظيم then وبحمده) matches the source; 6682 is the reversed one; 4564 is
  «حسبي الله ونعم الوكيل» (not حسبنا). All 8 entries kept. Raw matns printed in the report.
- Muslim: waiting on the DB owner to fix the matn column. No bab numbers as hadith numbers.
- Next: floating bubble first piece = bubble visible over another app (SYSTEM_ALERT_WINDOW + foreground service),
  then tap-to-count, then the expandable panel per /downloads/93843-…jpg, then settings + click sound.

## Run 14:03 (22 Dec)
- Muslim adhkar added using the DB rule from main: key on `id`, display `CAST(abd_baqi AS INTEGER)` for muslim,
  `number` for bukhari. 5 entries: 2694, 223, 2693, 2712, 2726 (raw matn printed in the report). List now 13 entries,
  new section «التحميد», `Dhikr.GROUP_ORDER` keeps sections in a fixed order via a stable sort in `all()`.
- Thumb-zone request measured and answered with arithmetic, waiting on main's decision:
  button centre is at 356 dp of 832 (43%); lower stack below it takes 411 dp; 63% needs the lower stack in ~250 dp
  (free ~160 dp). Shrinking the ring does NOT move the button down, because the button is anchored to the bottom of the
  ring block and the block sits between header and lower stack. Options sent: (أ) drop سجل التسبيحات + record panel
  (−170 dp, hits 63% with everything else visible); (ج) compact rows + ring −40 dp → ~50% (415 dp). 120 dp button is
  easy either way.
- Next: apply the chosen option, 120 dp tap button, render 393 + 360 both modes. Then the bubble (first piece = visible
  over another app).

## Run 14:16 (22 Dec) — new DB + number legibility
- Switched asset DB to the corrected one (sha256 d8e2085f...afe5, 15,221 rows, 93,323,264 bytes). Old copy at /tmp/hadith-old.db.
- Code: every SELECT returns `ref_number AS number`; ordering `... ref_number IS NULL, ref_number`; card body
  `COALESCE(NULLIF(matn_display,''), text) AS matn`; number search now queries `hadiths.ref_number` (the old path joined a
  `numbers` table that exists in neither database - it was dead code).
- Re-verified all 13 adhkar against the new columns: Bukhari 6405/6406/6682/3293/6307/3370/4564/1154,
  Muslim 2694/223/2693/2712/2726 - unchanged, matn_display identical to matn on those rows.
- Number legibility: new colour token `num_ink` (light #2B1745 = 16.02:1 on white surface, 15.12:1 on badge fill;
  night #F5D98F = 12.35:1 on #141B31, 13.71:1 on #0B1020). Old dark value brand #8A6BC0 = 4.02:1, below 4.5 - the defect.
  Badge digits 13->15 sp; hadith number bold, num_ink, 1.15x the words around it.
- Tasbih layout: log panel removed from the page, «سجل التسبيحات» opens it as a dialog (verified dialog shows).
  Tap button 120 dp; button centre 58% at 393 dp (was 43%) and 57% at 360 dp; everything visible, no scrolling.
  60% not reachable without cramping further - reported with numbers.
- Harness: width passes need BOTH the @Config qualifier AND -Dshot.w/-Dshot.h, or the image is identical to 393.

## Run 14:25 (22 Dec) — moving bead + bubble
- BeadRing: `setState(beads, count, target)`. Goal is a marker, not a ceiling: full ring only at count == target;
  otherwise `filled = count % beads` (0 -> full lap). The current bead is gold with a halo, separators stay separators.
  Verified by render: 33/33 dark = whole ring gold + glow; 1000/1000 light = whole ring gold; 1017/1000 = lapped, marker
  bead at 1017%33=27 with halo; number keeps counting past the goal.
- TasbihStore: `goalShown()` flag cleared on setCount(0) and setDhikrIndex, so the completion mark fires once per section.
- BUG OPEN: «تم بفضل الله» (doneView in the ring column) does not appear in the render even when count >= target.
  Code path looks right (visible when c>=t && goalShown). Investigate next run: print doneView.getVisibility() from the
  harness with an ASCII marker, or move the mark out of the `inside` column to its own view in the counter.
- Floating bubble written but NOT device-verified: tasbih/BubbleView.java (gold rim, purple face, count), 
  tasbih/BubbleService.java (TYPE_APPLICATION_OVERLAY, drag, tap-to-count, foreground notification with stop,
  START_STICKY), manifest permissions SYSTEM_ALERT_WINDOW + FOREGROUND_SERVICE(+SPECIAL_USE) and the service entry,
  and a «الفقاعة العائمة» pill next to «سجل التسبيحات» that asks for overlay permission then starts/stops the service.
  APK builds and signs (34,172,670 bytes). No emulator here, so "visible over another app" needs his phone.

## Run 14:34 (22 Dec) — numbers inside the ring
- Numbers moved INTO BeadRing.onDraw: count, «من X» and the completion pill are drawn by the ring, sized to its
  own inner diameter (count 84->34sp min, target 19->11sp min, inner = (radius - beadR*1.6)*1.85), stacked and centred
  on the ring's cy. No more collision at any digit count. TextViews countView/targetView/doneView are created but
  permanently GONE (doneView visibility toggle removed — it was drawing the mark twice).
- Verified by render: 33, 1000, 10000 light; 10000 dark. 10000 (five digits) fits in both modes above the minimum.
- Completion mark: once per section (goalShown flag), only at count >= target, drawn as a gold pill inside the ring.
- APK built with everything: 34,176,766 bytes, sha256 782521d8105f162964f6ec47fb2689ced0cbc2083acfba887bdfd53df47e2ec9.
  Version still 0.1.5 / versionCode 5 — bump to 0.1.6 / 6 before delivery.
- BLOCKER: delivery. APK is 34 MB, message attachment limit is 20 MB. Asked main for the route.
- Next: bubble settings (colour/size/alpha/show count), click sound, his test list, version bump, upload + link.

## Run 14:36 (22 Dec) — APK 0.1.6 delivered as a link
- Version bumped: manifest + build.sh -> versionCode 6 / versionName 0.1.6 (verified inside the APK with aapt2 badging).
- Signature verified with apksigner: SHA-256 6D700D71...3EDE, identical to 0.1.2 / 0.1.3 / 0.1.5 / 0.1.5-real-art /
  0.1.6-icons, so it installs over whatever he has.
- APK: 34,176,766 bytes, sha256 53b23c6662ec5958270885115b04cb78bebe61f7ef73befb385a06e32aeb9b8f.
- Uploaded to gofile: https://gofile.io/d/r2E8Pv82 (upload md5 c2ff751f... matches the local file). Free storage:
  10 days of inactivity, longer while it keeps being downloaded; not guaranteed forever.
- Next: bubble settings screen (colour/size/alpha/show count), click sound, his test list, then the checklist refresh.

## Run 14:50
Font-scale work (his 0.1.6 screenshot broke the tasbih page; parent set it as top priority).
- Measured his system font scale from the screenshot: pill text block 1.54x, title 1.28x my 1.0 render -> ~1.3. Inferred, not read off the device.
- Decision: cap app font scale at 1.3 (ThemeManager.MAX_FONT_SCALE + wrap() on every activity via App.attachBaseContext).
- Tasbih: page in ScrollView; ring slot min 300dp + weight 1; ring size from addOnLayoutChangeListener = clamp(min(w, h-132dp), 200dp, ..); count/target/mark drawn inside the ring sized off its inner diameter.
- Tiles: label MATCH_PARENT + single line + ellipsize + autosize 7..12, base 10sp above 1.15 scale. This was the last clip: at 360dp x 1.3 «إعادة التصفير» / «إضافة ذكر» lost their first letters because the TextView was wrap_content so autosize had no bound.
- Pills compact above 1.15: «السجل» / «الفقاعة».
- New runner: test/run_scale.sh + src/shot/ScaleShots.java renders detail/results/settings/dhikr/tasbih at 1.3 and 1.5, any width via JAVA_TOOL_OPTIONS="-Dshot.w= -Dshot.h= -Dshot.tag= -Dshot.qualifiers=". ~27s.
- Verified by eye: tasbih 393 & 360 at 1.3 and 1.5, home 1.5, dhikr 1.3/1.5, detail light+dark 360@1.3, results 360@1.3, settings 1.3.
- APK rebuilt with the fixes but NOT uploaded (parent gate: no upload until he sees 1.3/1.5 renders). Built file is still versionCode 6 / 0.1.6 -> bump to 0.1.7 / versionCode 7 for the next upload because he already installed 0.1.6.
- Still open after this: floating bubble, bubble settings, click sound, his test list.

## Run 14:56
- Root cause of "a tap takes me out of the page": no android.permission.VIBRATE in the manifest. getSystemService(VIBRATOR_SERVICE) is non-null without it, vibrate() threw SecurityException inside the click handler AFTER the count was saved (hence ١ on screen then app closed). Fixed: permission declared, haptics wrapped in try/catch in TasbihActivity.tapOnce and BubbleService.tap. Verified inside the APK with aapt2 dump permissions.
- TapTest.java + run_tap.sh: taps the «تسبيح» button 20x, asserts count 20 and !isFinishing. Passes.
- Bold: his font size is near default; «خط عريض» is on. Test harness now emulates bold (BOLD typeface + textScaleX 1.08 on every TextView, -Dshot.bold=true) — an emulation, not Samsung's exact face.
- Pills: no renaming. Above 1.15 the two pills stack full-width, one per line, full wording (maxLines 2, autosize 10..14).
- Count block centred on real ink (getTextBounds per line) instead of the font line box.
- Reading text: ThemeManager.MAX_READING_SCALE 2.0 + readingFactor() (raw/capped); applied to detail matn, Cards daily body + card title, dhikr card text. Chrome stays capped at 1.3.
- Built 0.1.7 / versionCode 7, signer unchanged, uploaded https://gofile.io/d/ETFeu91E sha256 09b045363de2ee67b896cf8b2f1185d2def9a7737b3536cacd0710e8b60a13ed.
- Still open: floating bubble + bubble settings, click sound, his test list, checklist.

## Run 15:05
- Parent compared his screenshot with the render. Root cause of the size gap: the ring slot had layout weight 1 inside a ScrollView, so on a phone whose page is taller (bold text) the slot collapsed to its 300dp minimum and the ring fell to its 200dp floor; the count was a fixed 84dp so it did not follow the ring down.
- Fixed: ring size = round(screenWidthDp * 0.74) clamped 220..300dp, slot height = ringDp + 132dp (no weight, no listener). Count/target/mark now sized from the ring's inner diameter: 0.56 / 0.135 / 0.085, block centred on real ink bounds.
- Measured (bead bbox, % of window width): his 0.1.6 63.0%, old render 67.5%, new 393 bold 1.0 65.8%, new 360 bold 1.3 65.0%. Block height as % of ring: his 61%, old render 54%, new 65%/64%.
- Built 0.1.8 / versionCode 8 (signer unchanged, sha256 073513e3e5296e3c6e611239ddaf48187e164a1038018349c4ceac39ee9453a0, md5 e7b8373db28998dc12ad88d7ed44eeec). NOT uploaded: the upload step did not go through this run.
- Next: upload 0.1.8 (same gofile route as 0.1.7), then floating bubble + settings, click sound, test list, checklist.

## Run 15:26 (this run)

STATE
- 0.1.8 UPLOADED and delivered by main: https://gofile.io/d/nTjMjiLb, sha256 2023062281e2987639e8fcf71946a8715126ba91ce7c3003acb11a9b61045ec4, md5 f9b62973f1d46467609a089d041d7d20, 34,291,518 bytes, versionCode 8. Contains: collections fix, home fix, tasbih log clear, goal alert (page + bubble service), ring block, header inset, GeoNames city list (8355, no رأس البر).
- Working tree is AHEAD of the uploaded APK: manifest now 9 / 0.1.9, cities.json has 8358 places (31 OSM entries, 3 new: رأس البر، سهل حشيش، أطفيح). APK built here reports versionCode 8 because the manifest used to say 8 — FIXED in the manifest, next build must be verified with `aapt2 dump badging`.
- Bubble floors: MIN_DP 64, MAX_DP 84, MIN_CAPSULE_W 140, MIN_CAPSULE_H 58. Approved by main.

DONE THIS RUN
- Collections root cause: no kitabs/babs tables; lists derived from hadiths. Proven with shot.BooksShots (96/97/97b/98).
- Home: حديث اليوم tile and المفضلة tile removed; tiles wrap-content, min 148dp, single-line name+subtitle with ellipsis, real counts 7488/7733. shot.HomeShots renders light/dark, fs 1.0/1.3, plus a "-bottom" shot that scrolls the page.
- Tasbih log clear: clearSessions() commits, resets total/last/flag; record dialog rebuilt after clearing.
- Goal alert: Notifier.tasbihGoal (channel "tasbih") + once-per-lap flag; TasbihActivity.tapOnce and BubbleService.tap.
- Header: OnApplyWindowInsetsListener on TasbihActivity root adds systemWindowInsetTop to the bar.
- Cities: assets/cities.json built from GeoNames EG dump + OSM Nominatim supplement; SettingsActivity loads it, Arabic-normalised search, «استخدم موقعي» first row, requestSingleUpdate fallback, nearest() naming, applyFix().
- New test classes: shot.HomeShots, shot.TasbihShots, shot.CitiesDiag, shot.BooksShots.

NEXT
1. Bubble: build only after his shape. Shape 3 (capsule-chevron) is main's recommendation.
2. Verify the two flagged OSM entries (سهل حشيش hotel coords, سانت كاترين monastery coords) — replace with town polygons or drop.
3. 0.1.9 = رأس البر + bubble; verify badging says 9 before uploading.
4. Still open from earlier: pinch-resize + persistence, drag-snap, bubble settings panel (~half day), click sound, his test list, checklist refresh (بند بند).

## Run 15:31 additions
- 0.1.9 (versionCode 9, manifest fixed) BUILT, HELD: cities 8358 (رأس البر, GeoNames rows 11054346 سهل حشيش 27.0737/33.886 and 8521413 سانت كاترين 28.5619/33.9493), widget v1.
- Widget: widget/HadithWidget.java, widget/DailyAlarm.java, res/layout/widget_hadith.xml, res/xml/widget_hadith_info.xml, manifest receiver, strings widget_desc. Follows ThemeManager mode, fonts via @font in layout, midnight exact alarm, tap opens HadithDetailActivity.
- New test: shot.WidgetShots (renders 2x2 148dp, 4x2 300dp, light+dark) → /tmp/shots/9b-widget-*.png.
- OPEN DEFECTS: (a) U+FDFA ﷺ renders as a box in the widget body — check the detail page too; if it is there as well it is app-wide. (b) 2x2 small branch needs widget options forced in the harness; shorten small meta to source only.
- NEXT: close (a) and (b), then the بند بند checklist from ingressevent-01MAEJCA63T41F4EFDK04QE229, then bubble on his shape.

## Run 15:33
- Widget PARKED by the user («مش مهم ويدجت»): code in widget/ stays, unreferenced, NOT in 0.1.9. Do not resume unless he asks.
- Corpus glyph scan done: 20 chars outside U+0600-06FF. Noto Naskh covers all 20; Cairo covers only ﴿ ﴾ … – and lacks RLM + every honourific ligature; Amiri lacks the رضي الله عنه family.
- 2,041 kitab/bab/narrator strings carry ﷺ and were drawn in Cairo (ListRow) = box in the أبواب list. FIXED in Ui.text: any string with a char Cairo cannot draw is drawn in Naskh. Proven: /downloads/shots/9c-glyph-title.png (shot.GlyphShots).
- 0.1.9 held pending his bubble shape answer; source and APK in sync.

## Run 15:34 — PANEL IS THE ANSWER (his pick)
- He chose the floating PANEL from the reference (93843-50f4bee9.jpg): card with dhikr name on top, bead ring with count + «من X», إيقاف left, تصفير right, progress bar + %, tassel hanging below, × on the top corner, "the big one in the middle and a bit smaller".
- Build it in the existing overlay service (tasbih/BubbleService + BubbleView + BubbleArt). Requirements: ring tap counts with haptic + goal alert (already in service), one-finger drag, two-finger resize with floor/ceiling, size+position persist (store has bubbleX/Y/size), × stops service + clears notification WITHOUT opening the app, default smaller than the mockup on 393dp. Report both sizes in dp and why the default.
- Renders first, his approval before it goes in a build: smallest/default/largest × light/dark × busy light/busy dark × ٣٣ and ١٠٠٠٠, plus one near the end of the progress. Not in 0.1.9; if late, it becomes 0.2.0.
- Verified this run: باب counts are real (diag: bukhari k2 41 babs 1/1/1/1, k10 156 2/2/1/1, k78 124 1/1/1/1, muslim k2 95 4/2/1/2, k44 60 18/25/8/13, k10 10 4/4/6/3). The «7 حديث» in the glyph render was a hardcoded test string, not app data.
- 0.1.9 HELD: رأس البر + GeoNames rows + font fallback (Ui.text → Naskh when Cairo lacks a glyph). APK built, versionCode 9, sha256 ae45032903f04c1aa0d79bf2…

## 0.1.9 SHIPPED 15:35
- https://gofile.io/d/imhRqYzb · sha256 5c91a108050cf569c21a636ab6fbc7b0f76b1372ce7feb0bff4bd3469365ea88 · md5 f7385bfc2fd9a5fc4958b9e3b07b3c65 · 34,295,764 bytes · versionCode 9 / 0.1.9.
- Contains: cities 8358 (رأس البر, GeoNames 11054346/8521413), Ui.text font fallback for honourifics, everything from 0.1.8.
- Widget: provider REMOVED from the manifest (not in the build, not in the launcher list); code stays in widget/ unshipped.
- NEXT RUN = the floating PANEL (see the 15:34 entry): renders first at smallest/default/largest, light+dark, busy backgrounds, ٣٣ and ١٠٠٠٠, plus progress near the end; report dp sizes and the reason for the default; no build until he approves.

## Run 17:38 — archive delivered + panel renders sent
- Source archive (0.1.9) delivered to main as three attachments: hadith-0.1.9-src.zip (926,816 B), hadith-0.1.9-art.zip (19,700,534 B), hadith-0.1.9-db.zip (14,350,610 B, db sha256 d8e2085f…). Builders live in /tmp/arch (scratch, may be gone) — regenerate from /workspace/hadith if needed.
- Panel: tasbih/PanelView.java written (self-drawing card: name, bead ring + count + «من X», إيقاف/تصفير in the gutters, progress + %, tassel, × badge, touch map + drag/resize listener interface). Renders: test/src/shot/PanelShots.java → /downloads/shots/9d-panel-<min|default|max>-<light|dark>-<33|10000|near-end>.png.
- SIZES: min 200×232dp, default 260×300dp, max 340×392dp (reported to main, awaiting his approval).
- NOT WIRED YET: BubbleService still shows BubbleView. Next: swap to PanelView, tap ring = count (haptic + goal alert), pause/reset, one-finger drag, two-finger resize with the 3 floors/ceilings, persist size+position (store has bubbleSize/bubbleX/bubbleY), × stops service + clears notification without opening the app. Then 0.2.0.
## Run 17:48 — panel wired, updater answered, misbaha mockups sent

- Panel: floor 240x280dp (was 200x232). Pill only where the inner circle fits it (largest 340x392);
  everywhere else the bead ring lights gold at the goal. Count is the largest element; dhikr name
  now shrinks then ellipsizes to 76% of the card width so it clears the x badge.
- PanelView wired into BubbleService: listener (onCount/onPauseToggle/onReset/onClose/onDragBy/
  onDragEnd/onResize), pinch-to-resize inside 240..340dp persisted via TasbihStore.setBubbleSize,
  drag persisted via setBubbleX/Y, x stops the service and clears notification 4711.
  Builds clean; apk still versionCode 9 / 0.1.9 until the next bump.
- Updater: five answers sent to main (GitHub account usable but no credential in memory; static
  JSON on GitHub Pages with no personal data; versionCode comparison; DownloadManager resume +
  sha256 check; once-a-day silent check, in-app card, system installer, silent failure).
  No updater code written yet.
- Tasbih shape: his voice note asks for a real misbaha worn on the hand, in our colours.
  Mockups drawn by /workspace/hadith/design/misbaha.py -> /downloads/shots/misbaha-{hanging,
  hanging-dark,light,dark}.png. Awaiting his pick (hanging strand vs loop). No app code touched.
## Run 18:06 — floating misbaha mockups + بند بند checklist

- His correction: the voice note was about the FLOATING tasbih, not the normal screen; the normal screen stays
  as is («شكلها حلو ومظبوط»). The two full-screen misbaha mockups are not wanted.
- Floating misbaha drawn by /workspace/hadith/design/float_misbaha.py over a mock chat-app screen:
  cream/purple disc, 33 gold beads on a purple cord, count inside, imam + tassel hanging.
  Sizes: loop 120dp, disc 139dp, total height 178dp (~140x180dp window). Files:
  /downloads/shots/float-misbaha-{light,dark,detail}.png. Sent to main, awaiting his approval.
- بند بند checklist sent in two messages (sections 1-9 and 10-17). Open gaps: favourites section on home,
  سبب الورود (no source), daily-notification delivery unconfirmed on device.
- Still to build after approval: the misbaha bubble view + its drag/tap/close behaviour in BubbleService,
  then 0.2.0 (panel + misbaha bubble + updater).

## Run 18:09 — زرين العائمة (طلب 18:08)
- طلب: زر إلغاء + زر تغيير الذكر على شكل العائمة، ورندر قبل البناء.
- جربت جنب الدايرة (حلقتين ٣٤dp على الخرز السفلي) → راكبين على الخرز، مرفوض.
- المعتمد في الرندر: شريطين تحت الشرابة، «تغيير الذكر» ٨٤×٣٠dp + «إلغاء» ٤٨×٣٠dp.
- المقاس: عرض ١٣٩dp زي ما هو، طول ٢١٢dp (كان ١٧٨).
- الملفات: /downloads/shots/float-misbaha-final-{light,dark,detail}.png + float-misbaha-side-light.png (البديل المرفوض).
- اتبعت للوالد 18:09. مستني اختياره قبل ما أبني.

## Run 18:13 — MisbahaView مبنية في الكود
- `tasbih/MisbahaView.java` (جديدة): المسبحة كاملة (٣٣ خرزة دهبي + خيط بنفسجي + إمامة + شرابة + العدد + الزرين)، كل المقاسات من الرندر المعتمد بالـ dp، مقياس واحد k = width/139.2.
- `BubbleService`: PanelView اتشالت من الفقاعة (الملف لسه موجود للـ harness)، بقى MisbahaView. MIN_W 130 / MAX_W 200 / DEFAULT 140، RATIO = 215.5/139.2.
- «تغيير الذكر» → DhikrPickerActivity بـ NEW_TASK؛ الفقاعة بتتحدّث عبر SharedPreferences listener على مفاتيح tasbih (register في addBubble، unregister في onDestroy).
- «إلغاء» → stopSelf. الدوسة على الخرز/العدد → tap() زي الأول.
- string جديد: bubble_change_dhikr = تغيير الذكر.
- رندر حقيقي من الـ View: `test/src/shot/MisbahaShots.java` → /downloads/shots/misbaha-{default,min,max}-{light,dark}-{47,10000}.png.
- البناء نجح 18:12 (34,308,052 B) — لسه versionCode 9 / 0.1.9.
- مفتوح: أرضية الحجم ١٣٠ ولا ١٧٠ (العدد ١٠٠٠٠ صغير في ١٣٠) — سألت الوالد 18:13.
- كمان: العائمة مبقى فيها اسم الذكر/شريط التقدم/إيقاف/تصفير (كانوا في اللوحة القديمة) — أبلغته.

## Run 18:24 — المستخدم غيّر الاتجاه: دايرة بالشكل الأول
- قرار المستخدم (عبر الوالد 18:21): «الشكل الأول الكبير» — يرجع شكل اللوحة (الرقم + من ١٠٠٠٠ + الحلقة الدهبي اللي بتنوّر عند الهدف)، **دايرة بالظبط**، بالمقاس الكبير، والزرين يفضلوا موجودين جوه الدايرة.
- الرندر: `design/circle_panel.py` (بيستخدم misbaha.py + float_misbaha.py). المخرجات:
  circle-panel-{light,dark}.png (340dp)، circle-panel-280-{light,dark}.png (280dp)، circle-panel-detail.png.
- الشكل: ٣٣ خرزة على حرف الدايرة (المتعدّد دهبي لامع، الباقي فاتح نهار/بنفسجي ليل)، اسم الذكر فوق، الرقم 0.27D، «من X» 0.055D، زرين جوه الدايرة عند cy+0.46R.
- اتبعت للوالد 18:24 + سألته عن المقاس (340 = ٨٧٪ من العرض، 280 = ٧١٪).
- الكود: MisbahaView لسه هي اللي في BubbleService — هتتبدل بـ CirclePanelView لما يوافق على المقاس.
- 18:25: `CirclePanelView.java` مكتوبة وموصولة في BubbleService (بدل MisbahaView). النافذة بقت مربعة (width = height = sizeW)، MIN 240 / MAX 340 / DEFAULT 340. refresh() بتبعت اسم الذكر + العدد + الهدف + «من X» (string جديد bubble_target = «من %1$s»).
- رندر حقيقي من الـ View: `test/src/shot/CirclePanelShots.java` → /downloads/shots/circle-real-{340,280}-{light,dark}.png. اتأكدت بالعين إن «من ١٠٠٠٠» ظاهر (كان بيقع ورا الأزرار قبل تصليح حساب الـ baseline بـ getTextBounds).
- الأبك اتبنى 18:25 (34,308,052 B) — لسه 0.1.9 في المانيفست.
- مستني قرار المقاس (340 ولا 280) قبل ما أزوّد النسخة وأبعت 0.2.0.

## Run 18:42 — share card fixed
- footer moved up (was colliding with the frame bottom line), source line lifted, body starts at 104px instead of 74px so short hadiths fill the card, and fit_body now refuses to leave one word alone on the last line.
- re-rendered all five and looked at each: light / night / short / long / story all clean.
- sent renders to parent for the user's pick.

## Run 18:46 — wird screen built + rendered
- daily/Wird.java: five ids per day from the date (seed = epochDay, step = total/5), pool restricted to rows with a clean matn (`matn IS NOT NULL AND length(matn)>40`, 12,910 rows), read set + streak in SharedPreferences "wird".
- WirdActivity.java: hero (gold card, count من ٥, five segments, hint line), streak card (purple, gold star, best), list of five rows (number badge, source line, 2-line matn, drawn gold tick when read).
- strings wird_* added (12).
- Renders: shot.WirdShots → wird-light-fresh / wird-light-3of5 / wird-light-3of5-bold130 / wird-dark-3of5 / wird-dark-done. All inspected.
- NOT yet: entry point from home, and the activity is not in the manifest (needs adding before it can open in the app).

## Run 18:46b — waiting on parent
- WirdActivity declared in AndroidManifest.xml (exported=false); entry point still open (home card vs 5th tab).
- Topics proposal sent with the real counts (97+56 books, 4,544 titled chapters, word frequency from bab titles) and three options; recommended option 2 (topic words taken from existing chapter titles only).
- Open questions with the parent: share-card theme (light/night) + story size, wird entry point, topics option.
- Next build must carry all four features; 0.2.1 stays unsent.

## Run 18:49 — fixes + taller share cards
- Share cards now 1080x1620 (light/night/short/long); story stays 1080x1920. Renders sent.
- Wird: first day shows «ابدأ» and «فاضل خمسة أحاديث» (the digit ٥ renders as a circle and reads as zero); date drops the weekday at fontScale >= 1.15 so nothing is cut; segments RTL with outlined empty slots; baselineAligned(false) fixed the 1.3 bold clipping.
- Parent approved topics option (2); (3) parked as a separate project (Wensinck «مفتاح كنوز السنة», 1978, alukah.net scan, rights + OCR).
- OWED: the full topic-word list for review before wiring it into the app.
- OWED: share-card theme/size answer and wird entry-point answer from the user.

## Run 18:53 — home card, short card, topic list
- Home: «ورد اليوم» card (gold frame, i3_calendar_clock, subtitle by state) right under حديث اليوم; opens WirdActivity. Screen title renamed to «ورد اليوم» (string wird_title).
- Wird hint is now spelled for every count (خمسة/أربعة/تلاتة/حديثين/حديث واحد) — the Arabic-Indic ٥ renders as a ring and reads as a zero.
- Share card: fit_body start raised to 196 so a short hadith fills the card; short render sent.
- Topic list (option 2) computed with word-start regex on normalized bab titles: 85 topics >= 4 chapters, sent to parent for review. Script logic: strip harakat + hamza forms, prefix group (ال/و/ب/ل/ك), require word start, root >= 3 chars.
- HomeShots now also has homeLight() → 98-home-light.png.

## Run 18:53b — final topic list sent
- Matching now runs over kitab_title + bab_title (word-start regex on normalized text, prefixes ال/و/ب/ل/ك), which is what surfaces التوحيد، الرقاق، الأشربة، الأدب (book-level topics).
- الإيمان and الأيمان separated by matching the raw hamza form (إ vs أ) plus الحلف.
- Dropped: الهدي (mixes Prophet's guidance / gift / sacrifice), النار (mixed chapters), الطب (1 chapter only).
- الطهارة kept as a parent topic with الوضوء/الغسل/التيمم/الحيض/الخلاء shown as its sub-chapters.
- Final: 87 topics + الطهارة, with chapter and hadith counts, sent to parent for approval.
- Build plan once approved: TopicsActivity (list) → chapters for a topic → existing HadithListActivity. The screen must say it is topic browsing by chapter title, not full-text search.

## Run 19:00-19:30 (topics entry points + sharh source switch)

**UI shipped this run (unbuilt, code only):**
- Topics count line: `sub` in `TopicsActivity.tile()` now `setMaxLines(1)` + autosize 8..12sp (was 2 lines/ellipsis). Verified one line at 320/360/393/412 bold.
- Wird date: `WirdActivity` no longer shortens the date; `date` is weight-1, `gravity END`, autosize 8..13sp, and the spacer that stole half the row was removed. «الثلاثاء ٢٢ ديسمبر» full at 320 plain / 320 bold / 393 bold.
- New «المواضيع» entry points: pill in `SearchActivity` bar after the search box (gold frame, 48dp, opens TopicsActivity); small card in `MainActivity` under the library tiles (icon `i3_scroll`, title «المواضيع», sub «تصفح بالأبواب اللي عنوانها فيه», above the tasbih card).
- Shot class `shot.TopicsEntryShots` (T-search-{light,dark}, T-home-{light,dark}) added.

**Sharh — source decision (parent approved):**
- mishkat-data package REJECTED: only 54% of Bukhari hadiths have real Fath al-Bari commentary, 21% for Muslim (rest just restate the hadith).
- Using turath.io API instead: book **1673** = فتح الباري (ط السلفية), book **1711** = المنهاج شرح صحيح مسلم.
  - page: `https://api.turath.io/page?book_id=<id>&pg=<n>` -> `{meta:{page_id,page,vol,headings},text}`
  - search: `https://api.turath.io/search?q=<phrase>&book_id=<id>` -> hits with meta page_id (supports book filter)
- Downloader: `sharh/fetch.py <book> <seconds-budget> <start> <end>` writes `sharh/pages/<book>/<pg>.json`, skips existing, retries 3x, 10 workers (~3.5 pages/s, ~20% failures that a later pass picks up).
- Progress at end of run: book 1673 pages saved ~1,260 of ~8,500 (pages 1-6200 partially covered; 9000 returned empty so the book ends before that). Book 1711 not started (~4,200 pages).
- Numbering: Fath al-Bari entry N = our bukhari hadith N (verified entries 1-5 by hand + 5,264 quote matches at offset 0). Nawawi uses Abd al-Baqi numbering = our `abd_baqi` column (74% quote match).
- Sample extractor WIP: `sharh/snip2.py` finds a hadith's page via search then cuts from marker «٥٠٢٧ -» to «٥٠٢٨ -». Works for bukhari 1 (page 495). Needs: better page choice (earliest page_id of hits), and Muslim marker format is not «N -» (Nawawi text runs on; numbers appear as «[N]» only sometimes) — handle by cutting on the next «قوله» block that quotes the next hadith.

**Next run:** finish 1673, fetch 1711, build `sharh/commentary.json` (hadith_id -> {text, entry, method}), produce the 3+3 sample (bukhari 1, 2, 5027 / muslim abd_baqi 45, 55, 101) as a PDF via pandoc+wkhtmltopdf with the app fonts, send to parent.

### Open at end of run (19:22)
- SEARCH HINT still clipped: `SearchActivity` line ~121. `input.setLayoutDirection(RTL)` + `setPadding(40,0,56,0)` did NOT move the text; hint «ابحث عن حديث…» still loses «اب» under the lens. Next try: wrap the EditText in a LinearLayout with a fixed 34dp spacer at START for the lens instead of padding, or shorten `search_hint` to «ابحث…». Verify with `shot.TopicsEntryShots` + a 1.8x crop of the field.
- Search count pill: fixed (GONE until a count exists; background restored for when it shows).
- Turath download throttled hard at ~1410 pages of book 1673 (last run: 0 ok / 150 fail). Next: raise the sleep between requests (e.g. 0.4-0.8s per request, 3-4 workers), or spread over longer windows.

## Run 19:30-19:40

- Search field: «×» now hidden at creation (`clear.setVisibility(View.GONE)` right after `clearBtn = clear` in SearchActivity). Verified empty light/dark.
- Icons: 4 concepts rendered (design/icons/*.png + notif-*.png), sheet at /downloads/shots/icons-sheet.png, sent to parent.
- Name «هدي النبي ﷺ»: Cairo has NO U+FDFA (tofu), Noto Naskh's ligature is a squashed smudge, Amiri Bold's is clean.
  Added `Ui.title()` = R.font.amiri_bold; used for MainActivity header name + SplashActivity name.
  Share card badge: design/share_card2.py now draws NAME_MAIN + NAME_SAL separately (sal at 1.33x) in NASKH->switch to AMIRI if needed; plate width auto-fits text.
  Verified: shot.NameShots -> N-home-{light,dark}, N-splash-{light,dark}. All four good.
- SHARH BLOCKED: api.turath.io/page returns 429 rate_limit_exceeded even at 6-8s spacing (fetch.py rewritten: sequential, 5-8s gap, backoff 20/60/150s, stops after 3 refusals). 1410/1673 Bukhari pages on disk.
- turath PDF route works and is NOT rate limited: https://files.turath.io/pdf/<root>/<file>
  (root from api.turath.io/book?id=N -> meta.pdf_links.root). BUT the PDFs are SCANS: 21 MB volume, pdftotext gives 600 chars total. No text layer -> useless without OCR.
- BEST NEXT LEAD: shamela.ws/book/<id>/<page> serves full page TEXT as HTML, and the ids match turath
  (1673 = فتح الباري ط السلفية, 1711 = شرح النووي). Confirmed live: /book/1673/5844 returns the page text.
  So the downloader can switch to shamela with the same page numbering, then strip HTML.
