# تطبيق الأحاديث الصحيحة — موسوعة الحديث الصحيح

A standalone Android app for صحيح البخاري and صحيح مسلم: offline, Arabic RTL,
light and dark, local full-text search, favourites, hadith of the day.

## Technology, and why

**Java + the Android framework views, no external libraries, no Gradle.**

- No AndroidX/Material dependency: the APK carries only the app's own code, so it
  starts fast, has no dependency churn, and stays small. The whole UI is built
  from `LinearLayout`/`ListView`/`TextView` plus a small view kit (`ui/Ui.java`).
- The build is a plain script (`build.sh`) over the SDK's own tools
  (`aapt2` → `javac` → `d8` → `zipalign` → `apksigner`), so the project builds
  from a clean machine with a JDK and the Android SDK, with no network and no
  plugin upgrades to chase.
- minSdk 26 (Android 8), targetSdk 34.

## Build

```bash
# JDK 17, Android SDK platform 34 + build-tools 34.0.0
export ANDROID_HOME=/path/to/sdk
export JAVA_HOME=/path/to/jdk-17
./build.sh          # -> build/hadith.apk (signed)
```

The signing key is **not** in the project. Its canonical record is the vault
entry "Hadith app signing key (com.elaraby.hadith)"; the build box keeps a copy
outside the project at `/workspace/hadith-keys/` (keystore + `store.pass`, mode
600). Override with `HADITH_KEYS`, `HADITH_STORE_PASS`. Keep that key: every
future build must be signed with it or Android refuses to update an installed copy.

## Project layout

```
app/src/main/java/com/elaraby/hadith/
  SplashActivity, MainActivity, SearchActivity, HadithDetailActivity,
  FavouritesActivity, SettingsActivity,
  BooksActivity, ChaptersActivity, HadithListActivity
  data/      ContentDb, UserDb, HadithRepository, Hadith, ArabicText, Highlighter
  daily/     DailyPicker, DailyScheduler, DailyReceiver, BootReceiver
  ui/        ThemeManager, Ui, Cards, Bars, ListRow, BottomNav, BaseActivity
app/src/main/res/
  values/colors.xml + values-night/colors.xml   the whole colour system
  values/themes.xml + values-night/themes.xml
  drawable-nodpi/ 3D icons (light) + mono silhouettes
  drawable-night-nodpi/ 3D icons (dark)
  font/ cairo.ttf (UI), noto_naskh.ttf (hadith text)
app/src/main/assets/hadith.db                  the content database (45.6 MB)
data/                                          how that database is produced
test/src/shot/                                 JVM harness (see "Testing")
```

## The database

Built by `data/build_db.py` (delivered with the data package) from
open-hadith-data v0.1.0, then extended by `data/tools_extend_db.py` with the
lookup tables the app queries:

| table | purpose |
|---|---|
| `hadiths` | one row per record: `id`, `coll`, `number`, `abd_baqi`, `numbers_json`, `kitab_n/title`, `bab_n/title`, `text`, `text_plain`, `matn_plain`, `narrators` |
| `fts` | FTS5 over `text_plain` + `matn_plain` |
| `numbers` | derived: every printed number → hadith id (fast number search) |
| `kitabs`, `babs` | derived: the browse tree, pre-aggregated, with normalised titles |
| `narr_fts` | derived: FTS5 over narrator names |
| `app_meta` | schema version, record count |

15,221 records: 7,488 Bukhari (7,481 + 7 patched numbers) and 7,733 Muslim.

**Query normalisation must match the index.** `ArabicText.normalize()` is a
character-for-character port of the `norm()` used to build `text_plain`:
drop harakat and tatweel, unify `أ إ آ ٱ → ا`, `ى → ي`, `ة → ه`, keep Arabic
letters and spaces, collapse whitespace.

## Testing

What is verified: the project compiles, links, dexes, signs and installs as a
valid APK; the resource table resolves; every search path was run against the
real database (body FTS, narrator FTS, number lookup, book/chapter lookup,
browse tree) and timed. `test/` runs the app under Robolectric on the JVM (no emulator, no device):
`./test/run_shots.sh` renders every screen at 1080x2280 in light and dark into
`/tmp/shots`. It needs JDK 17, the SDK, and `app/build/base.apk` from a build.
The resource wiring lives in `test/config/com/android/tools/test_config.properties`.

What is verified at runtime: every activity is created, the database opens,
search returns real results, favourites persist, and each screen renders — all
under Robolectric. What is **not** verified: a real device. There is no
emulator here (no KVM), so notification delivery, reboot survival, battery
behaviour and actual touch interaction are untested until the APK is installed.

## Content rules

- Text is unvocalised on purpose: the source edition is unvocalised, and a
  vocalised join covered only ~79% of Bukhari and ~84% of Muslim word for word.
- No شرح, no تخريج, no فوائد, no سبب ورود: no open licensed dataset carries
  them, so the screen says غير متوفر rather than inventing them.
- Narrations are never merged; each record keeps its own number and position.
- Attribution (CC BY 4.0) is shown in «عن التطبيق».
