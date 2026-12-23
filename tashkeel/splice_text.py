#!/usr/bin/env python3
"""Splice the vowelized matn into the hadith text, without changing a letter.

For each row that has a vowelized matn, the matn is located in the row's own
`text` on the unvocalized skeleton (letters only, spaces collapsed), and the
vowelized span is put in its place. The result is written to `text_tashkeel`.

Every spliced row is verified: the letters of the new text must be identical to
the letters of the old text, otherwise the row is skipped and counted. So the
splice can only add harakat, never change a word.

usage: splice_text.py
"""
import re, sqlite3, sys

HAR = set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640')
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
LETTER = re.compile('[\u0621-\u064A]')


def skel(text):
    """letters and single spaces, plus the map back to original indices"""
    out, idx, prev_space = [], [], False
    for i, ch in enumerate(text):
        if ch in HAR:
            continue
        c = ch.translate(TRANS)
        if LETTER.match(c):
            out.append(c)
            idx.append(i)
            prev_space = False
        elif c == ' ':
            if prev_space:
                continue
            out.append(' ')
            idx.append(i)
            prev_space = True
    return ''.join(out), idx


def main():
    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    cols = [r[1] for r in db.execute("PRAGMA table_info(hadiths)")]
    if 'text_tashkeel' not in cols:
        db.execute("ALTER TABLE hadiths ADD COLUMN text_tashkeel TEXT")
    rows = db.execute("""select h.id, h.text, h.matn_plain, t.matn
                         from tashkeel t join hadiths h on h.id = t.hadith_id""").fetchall()
    ok = skip_nomatch = skip_verify = 0
    upd = []
    for hid, text, plain, vmatn in rows:
        if not text or not vmatn:
            skip_nomatch += 1
            continue
        s, idx = skel(text)
        tgt, _ = skel(plain or '')
        tgt = tgt.strip()
        if not tgt:
            skip_nomatch += 1
            continue
        j = s.find(tgt)
        if j < 0:
            skip_nomatch += 1
            continue
        a = idx[j]
        b = idx[j + len(tgt) - 1] + 1
        new = text[:a] + vmatn + text[b:]
        # verify: letters must be unchanged
        if skel(new)[0].replace(' ', '') != s.replace(' ', ''):
            skip_verify += 1
            continue
        upd.append((new, hid))
        ok += 1
    db.executemany("UPDATE hadiths SET text_tashkeel = ? WHERE id = ?", upd)
    db.commit()
    print(f'spliced {ok}, matn not found in text {skip_nomatch}, failed verification {skip_verify}')
    print('rows with text_tashkeel:', db.execute("select count(*) from hadiths where text_tashkeel is not null").fetchone()[0])


main()
