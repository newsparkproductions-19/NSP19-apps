#!/usr/bin/env python3
"""Turns the Berean Standard Bible book outlines (public domain since 30 April 2023) into
assets/outlines/bsb.tsv: CODE<TAB>level<TAB>start c:v<TAB>end c:v<TAB>title.
Usage: pdftotext -layout bsb_book_outlines.pdf - | outlines_bsb.py > bsb.tsv"""
import re, sys
sys.path.insert(0, __file__.rsplit('/', 1)[0])
from bible_vpl import NAMES  # noqa
NAMES = dict(NAMES, **{"Song of Solomon": "SNG", "Songs": "SNG"})
lines = [l.replace("⁠", "").rstrip() for l in sys.stdin]
out, book = [], None

def roman(n):
    vals = [(50, "l"), (40, "xl"), (10, "x"), (9, "ix"), (5, "v"), (4, "iv"), (1, "i")]
    r = ""
    for v, sy in vals:
        while n >= v: r += sy; n -= v
    return r
ROMANS = [roman(n) for n in range(1, 60)]

def follows(prev, mk):
    if prev.isdigit(): return mk.isdigit() and int(mk) == int(prev) + 1
    if prev in ROMANS and mk in ROMANS and ROMANS.index(mk) == ROMANS.index(prev) + 1 and (len(prev) > 1 or len(mk) > 1):
        return True
    return len(prev) == 1 and len(mk) == 1 and ord(mk) == ord(prev) + 1 and not (prev == "i" and mk == "j" and False)

stack = []  # last marker at each open level
i = 0
while i < len(lines):
    l = lines[i]
    if i + 1 < len(lines) and lines[i + 1].strip() == "Outline" and l.strip() in NAMES:
        book, stack = NAMES[l.strip()], []; i += 2; continue
    m = re.match(r"^\s*([0-9]+|[a-z]+)\.\s+(.*)$", l)
    if book and m:
        text = m.group(2)
        while "(" not in text and i + 1 < len(lines):  # wrapped title
            i += 1; text += " " + lines[i].strip()
        r = re.match(r"^(.*?)\s*\(\s*([0-9:]+)\s*(?:[–—-]\s*([0-9:]*))?\s*\)\s*$", text)
        if not r: i += 1; continue
        mk = m.group(1)
        level = None
        indent = len(l) - len(l.lstrip())
        # continue the open level whose last marker mk follows; if several, the one indented most alike
        cands = [lv for lv in range(1, len(stack) + 1) if follows(stack[lv - 1][0], mk)]
        if cands:
            level = min(cands, key=lambda lv: (abs(stack[lv - 1][1] - indent), -lv))
        # "i" after "h" (or "1"...) can also start a new child list: indentation decides
        if level is not None and mk in ("i", "a", "1") and indent > stack[level - 1][1] + 1:
            level = None
        if level is None:
            level = len(stack) + 1
        stack = stack[:level - 1] + [(mk, indent)]
        start = r.group(2); end = r.group(3) or start
        if ":" not in start: start = (start + ":1") if end and ":" in end else "1:" + start
        if ":" not in end: end = start.split(":")[0] + ":" + end if ":" in r.group(2) else "1:" + end
        out.append(f"{book}\t{level}\t{start}\t{end}\t{r.group(1).strip()}")
    i += 1
# Fix typos in the source where a section starts outside its parent (e.g. "24:19" under 25:19-34).
def key(r): c, v = r.split(":"); return int(c), int(v)
rows = [o.split("\t") for o in out]
orig = [r[:] for r in rows]
fixed = 0
for i, r in enumerate(rows):
    lv = int(r[1])
    parent = next((p for p in reversed(orig[:i]) if p[0] == r[0] and int(p[1]) < lv), None)
    if parent and key(r[2]) < key(parent[2]) and key(r[2])[0] < key(parent[2])[0]:
        cc = r[2].split(":")[0]
        pcs = [parent[2].split(":")[0], parent[3].split(":")[0]]
        pc = next((c for c in pcs if c.endswith(cc)), pcs[0])
        r[2] = pc + ":" + r[2].split(":")[1]; r[3] = pc + ":" + r[3].split(":")[1]
        fixed += 1
out = ["\t".join(r) for r in rows]
print(f"fixed {fixed} ranges", file=sys.stderr)
print("# BSB book outlines (Berean Standard Bible, public domain). code<TAB>level<TAB>start<TAB>end<TAB>title")
print("\n".join(out))
