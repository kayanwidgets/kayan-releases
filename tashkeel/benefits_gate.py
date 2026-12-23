#!/usr/bin/env python3
"""Settle the 687 review-grade HadeethEnc rows with a rule that can be stated.

Two mechanical outcomes only:
  accept  - at least 80% of the hadith's distinctive words appear in the entry's
            own text (explanation + benefits + word meanings). The entry is
            demonstrably about this hadith, so the attribution is safe.
  reject  - under 20%: the entry is about a different hadith.
Everything in between stays 'review' and is counted, not guessed.

Writes work/benefits_decision.json and prints the counts.
"""
import json, re, sqlite3

HAR = '\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640'
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
STOP = set('''من في على عن الى الي ان انه انها قال قالت قالوا رسول الله النبي صلى عليه وسلم هذا هذه ذلك تلك
التي الذي الذين ما لا هل ثم قد كان كانت يكون كل بعض بين عند حتى اذا او و ثم هو هي هم انا انت نحن باب كتاب
حدثنا اخبرنا حدثني اخبرني ابن ابي رضي عنه عنها عنهم تعالى عز وجل وقال فقال فقالت وقد ولا وما وهو وهي'''.split())


def norm(s):
    out = []
    for ch in s or '':
        if ch in HAR:
            continue
        ch = ch.translate(TRANS)
        if '\u0621' <= ch <= '\u064A':
            out.append(ch)
        elif ch == ' ':
            out.append(' ')
    return re.sub(r'\s+', ' ', ''.join(out)).strip()


def toks(s):
    return {w for w in norm(s).split() if len(w) >= 4 and w not in STOP}


db = sqlite3.connect('/workspace/hadith/work/hadith.db')
rows = db.execute("""select e.hadith_id, e.he_id, e.benefits, e.explanation, e.words_meanings, e.score, h.matn_plain
                     from extras e join hadiths h on h.id = e.hadith_id
                     where e.status='review'""").fetchall()
dec = {'accept': [], 'reject': [], 'review': []}
for hid, he, ben, exp, wm, score, matn in rows:
    mt = toks(matn)
    if not mt:
        dec['review'].append({'hadith': hid, 'he': he, 'why': 'no matn words'})
        continue
    entry = toks((exp or '') + ' ' + (ben or '') + ' ' + (wm or ''))
    hit = len(mt & entry) / len(mt)
    rec = {'hadith': hid, 'he': he, 'overlap': round(hit, 3), 'score': round(score, 3)}
    if hit >= 0.80:
        dec['accept'].append(rec)
    elif hit < 0.20:
        dec['reject'].append(rec)
    else:
        dec['review'].append(rec)
json.dump(dec, open('/workspace/hadith/work/benefits_decision.json', 'w'), ensure_ascii=False, indent=1)
print('accept', len(dec['accept']), 'reject', len(dec['reject']), 'still review', len(dec['review']))
