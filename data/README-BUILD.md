# README for the build agent — صحيح البخاري وصحيح مسلم

Everything needed to produce and query the hadith database. No dependency on any other machine.

## Rebuild in one command

```bash
python3 build_arabic_hadith_db.py --workdir ./hadith-data
```

Downloads the source release (225 MB, verified against sha256), extracts the two collections, builds the SQLite database with its FTS5 index, applies the 7-number Bukhari patch, and prints a verification summary that ends in `RESULT: PASS`. About 5 seconds on a fast link; standard library only (needs a Python whose `sqlite3` has FTS5, which is the norm on CPython 3.11+).

Optional flags: `--patch-file bukhari-missing-7.json` (uses the attached patch instead of re-downloading it from fawazahmed0), `--keep-patch-vowels` (keeps harakat on the 7 patched hadiths; default strips them so the corpus reads uniformly).

Deterministic: two runs produce byte-identical databases (`sha256 e253c8ea9c5af2fc…`).

## What you get

`hadith-data/hadith-bukhari-muslim.sqlite` — 41 MB, one file, no server:

| table | what it holds |
|---|---|
| `hadiths` | one row per hadith: `id` (`bukhari:1`, `muslim:339`, `muslim:u8` for the unnumbered), `coll`, `number` (first printed number), `abd_baqi` (Abd al-Baqi number as text; Muslim only, `NULL` otherwise), `numbers_json` (every printed number the record covers), `kitab_n`, `kitab_title`, `bab_n`, `bab_title` (`bab_n = 0` and `NULL` title when the hadith sits directly under the كتاب), `text`, `text_plain` (normalised for search), `matn_plain` (normalised body only, without the chain), `narrators` (JSON array, chain order, last element is the صحابي) |
| `fts` | FTS5 index over `text_plain` and `matn_plain` (external content, `unicode61 remove_diacritics 2`) |
| `patches` | the 7 Bukhari records that were absent from the base edition, with their source and caveat |
| index `i_coll_kitab` | browse order: `(coll, kitab_n, bab_n, number)` |

Counts: Bukhari 7,488 rows (7,481 from the edition + 7 patched), 97 كتب, 3,212 بابًا. Muslim 7,733 rows, 56 كتابًا, 1,332 بابًا.

## Query normalisation — mandatory

`text_plain` and `matn_plain` are normalised; **the query must be normalised the same way** or it will miss:

1. drop harakat and tatweel: `[\u064B-\u0652\u0670\u0640]`
2. `أ إ آ ٱ → ا`, `ى → ي`, `ة → ه`
3. keep Arabic letters and spaces only, collapse whitespace

The exact function is `norm()` at the top of `build_arabic_hadith_db.py` — copy it into the app rather than re-deriving it.

## Two example queries

Browse a book (the tree):

```sql
SELECT kitab_n, kitab_title, count(*) AS n
FROM hadiths WHERE coll = 'bukhari'
GROUP BY kitab_n ORDER BY kitab_n;

SELECT bab_n, bab_title, count(*) AS n, min(number) AS first_number
FROM hadiths WHERE coll = 'bukhari' AND kitab_n = 2
GROUP BY bab_n ORDER BY bab_n;
```

Search with a highlighted snippet (query already normalised to `الدين النصيحه`):

```sql
SELECT h.id, h.kitab_title, h.bab_title, h.number, h.abd_baqi,
       snippet(fts, 0, '[', ']', '…', 12) AS hit
FROM fts JOIN hadiths h ON h.rowid = fts.rowid
WHERE fts MATCH '"الدين النصيحه"'
LIMIT 20;
```

Look a hadith up by a number a reader quotes (any printed number, not just the first):

```sql
SELECT id, kitab_title, bab_title, number, abd_baqi
FROM hadiths
WHERE coll = 'bukhari'
  AND EXISTS (SELECT 1 FROM json_each(json_extract(numbers_json,'$.printed')) WHERE value = 7123);
```

(For a hot path, build a small `(coll, number, hadith_id)` lookup table once at build time instead of using `json_each` per query.)

## Things the app must handle

- **Ligature glyphs**: the text contains `ﷺ` (10,931 times in Bukhari), `﵁`, `﵂`, `﵄` — private-use KFGQPC codepoints for «صلى الله عليه وسلم» and «رضي الله عنه/عنها». They render as boxes without the **KFGQPC Uthman Taha Naskh** font, so bundle it. Do not expand them to spelled-out words: that changes how the text reads.
- **No tashkeel.** The source release is deliberately unvocalised (the harakat belong to the print editors). See the note at the bottom.
- **No sharh/tafsir.** The source excludes it; the hadith page shows «الشرح: غير متوفر».
- **Titles**: some `kitab_title` values end with a full stop («كتاب الإيمان.») — trim for display.
- **Two records** (Muslim) carry a stray `(^*)` footnote marker in the text; strip on ingest if it bothers the display.
- **Numbering**: Bukhari `number` is the Abd al-Baqi number readers expect (1–7,563). Muslim's `number` is the printed number *inside each كتاب* and repeats; show `abd_baqi` as the citation number and keep `number` for the edition's own order.

## Licence and attribution (must ship in the app)

- Hadith texts: public domain.
- Structured records: **CC BY 4.0** — attribution required, commercial use allowed.
- Put this in «عن التطبيق»:

> بيانات الأحاديث من open-hadith-data (samt-qa) — https://github.com/samt-qa/open-hadith-data — رخصة البيانات CC BY 4.0. المتون والأسانيد نصوص تراثية ملك عام.

> Hadith data: open-hadith-data by samt-qa — https://github.com/samt-qa/open-hadith-data — CC BY 4.0.

- The 7 patched hadiths come from fawazahmed0/hadith-api (The Unlicense); they are flagged in the `patches` table.

## On tashkeel (measured, not assumed)

The vocalised text of fawazahmed0 was joined to these records by number and compared after normalisation (7,472 Bukhari and 7,553 Muslim records joined):

| | Bukhari | Muslim |
|---|---|---|
| identical words | 78.7% | 83.9% |
| one text contained in the other (different split/join) | 8.1% | 4.4% |
| 1–2 words differ | 5.4% | 2.9% |
| a few words differ | 4.0% | 2.1% |
| different text at that number | 3.6% | 4.3% |
| no matching record in the other collection | 0.1% | 2.3% |

So roughly one record in five cannot be vocalised from that source without per-record work, and the vocalisation would be another edition's reading laid onto these letters. The shipped database is unvocalised on purpose. If tashkeel is ever added, it should be a reviewed project, not a merge.
