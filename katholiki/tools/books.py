#!/usr/bin/env python3
"""Builds the books that ship with KATHOLIKI into content/books/<id>/ (sections.txt + meta.txt).
Sources (all public domain):
  imitation  The Imitation of Christ, tr. William Benham (1886)       Project Gutenberg #1653 (pg1653.txt)
  exercises  The Spiritual Exercises of St Ignatius, tr. Elder Mullan SJ (1914)   CCEL exercises.txt
  piusx      Catechism of St Pius X, tr. Msgr John Hagan (1910)       archive.org catechism-of-pope-saint-pius-x
Editorial notes added to the catechism by a later editor (in [square brackets]) are removed.
Usage: books.py <pg1653.txt> <exercises.txt> <piusx_djvu.txt>"""
import os, re, sys
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "content", "books")

def paras(lines):
    out, cur = [], []
    for l in lines:
        if l.strip(): cur.append(l.strip())
        elif cur: out.append(" ".join(cur)); cur = []
    if cur: out.append(" ".join(cur))
    return [re.sub(r"\s+", " ", p) for p in out]

def write(book_id, title, shelf, about, sections):
    d = os.path.join(root, book_id); os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, "sections.txt"), "w", encoding="utf-8") as f:
        for t, body in sections:
            f.write("\u001e" + t.replace("\n", " ") + "\n" + body.replace("\u001e", " ") + "\n")
    with open(os.path.join(d, "meta.txt"), "w", encoding="utf-8") as f:
        f.write(title + "\n" + shelf + "\n" + about + "\n")
    print(book_id, len(sections), "sections,", sum(len(b) for _, b in sections), "chars")

ROMAN = {"I": 1, "V": 5, "X": 10, "L": 50}
def roman(s):
    n = 0
    for i, c in enumerate(s):
        v = ROMAN[c]; n += -v if i + 1 < len(s) and ROMAN[s[i + 1]] > v else v
    return n

def imitation(path):
    t = open(path, encoding="utf-8-sig").read()
    t = t.split("*** START OF")[1].split("\n", 1)[1].split("*** END OF")[0]
    lines = t.split("\n")
    start = next(i for i, l in enumerate(lines) if l.strip() == "INTRODUCTORY NOTE" and i > 60)
    secs, book, cur_t, cur = [], 0, "Introductory note", []
    books = {"FIRST": "I", "SECOND": "II", "THIRD": "III", "FOURTH": "IV"}
    i = start + 1
    while i < len(lines):
        l = lines[i].strip()
        m = re.match(r"^THE (FIRST|SECOND|THIRD|FOURTH) BOOK$", l)
        c = re.match(r"^CHAPTER ([IVXL]+)$", l)
        if m or c:
            if cur_t and paras(cur): secs.append((cur_t, "\n".join(paras(cur))))
            cur = []
            if m:
                book = books[m.group(1)]; cur_t = None
                i += 1; continue
            # chapter title: following non-empty lines until a blank line
            j = i + 1
            while j < len(lines) and not lines[j].strip(): j += 1
            tl = []
            while j < len(lines) and lines[j].strip(): tl.append(lines[j].strip()); j += 1
            cur_t = f"Book {book}, chapter {roman(c.group(1))}: " + " ".join(tl).rstrip(".")
            i = j; continue
        if l == "THE IMITATION OF CHRIST": i += 1; continue
        cur.append(lines[i]); i += 1
    if cur_t and paras(cur): secs.append((cur_t, "\n".join(paras(cur))))
    write("imitation", "The Imitation of Christ", "book",
          "Thomas à Kempis. Translated by William Benham (1886). Public domain, from Project Gutenberg (#1653).", secs)

def exercises(path):
    t = open(path, encoding="utf-8-sig").read()
    blocks = re.split(r"\n\s*_{10,}\s*\n", t)
    secs = []
    for b in blocks:
        lines = b.split("\n")
        ps = [p for p in paras(lines) if not re.fullmatch(r"[_\s]+", p)]
        if not ps: continue
        title = ps[0].strip()
        if title.startswith("["):  # footnotes belong to the section before
            if secs: secs[-1] = (secs[-1][0], secs[-1][1] + "\nNotes: " + "\n".join(ps))
            continue
        if title.startswith("Title:") or title in ("CONTENTS",): continue
        body = ps[1:]
        if not body: continue
        nice = title.title() if title.isupper() else title
        secs.append((nice[:90], "\n".join(body)))
    # drop the approbations before the Preface
    k = next((i for i, (tt, _) in enumerate(secs) if tt.lower().startswith("preface")), 0)
    write("exercises", "The Spiritual Exercises", "book",
          "St Ignatius of Loyola. Translated from the autograph by Father Elder Mullan, S.J. (New York: P.J. Kenedy & Sons, 1914). Public domain, from the Christian Classics Ethereal Library.", secs[k:])

def piusx(path):
    t = open(path, encoding="utf-8-sig").read()
    t = t[t.index("Introduction to A Compendium"):]
    t = t.split("END OF CATECHISM OF PIUS X")[0]
    # later editorial notes in [brackets]: long ones are removed, one- or two-word insertions kept
    def br(m):
        inner = m.group(1)
        return "" if len(inner.split()) > 4 else "\u2063" + inner + "\u2064"
    # short insertions first, then the long notes that contained them
    for _ in range(3): t = re.sub(r"\[([^\[\]]*)\]", br, t, flags=re.S)
    t = t.replace("\u2063", "[").replace("\u2064", "]")
    t = re.sub(r"\[([^\[\]]{0,40})\]", lambda m: m.group(1) if len(m.group(1).split()) <= 4 else m.group(0), t)
    t = re.sub(r"\[[^\[\]]*\]", "", t, flags=re.S)
    ps = paras(t.split("\n"))
    def heading(p):
        w = p.split()
        return (len(w) <= 10 and not re.search(r"[.?,;:!\"”)]$", p) and p[0].isupper() and not p[0].isdigit()
                and not p.startswith(("(", "-")) and not re.match(r"^(Yes|No|Amen)\b", p))
    secs, title, cur = [], "Introduction", []
    i = 0
    while i < len(ps):
        p = ps[i]
        if p.startswith("Introduction to A Compendium"): i += 1; continue
        if heading(p) and i + 1 < len(ps):
            hs = [p]
            while i + 1 < len(ps) and heading(ps[i + 1]): i += 1; hs.append(ps[i])
            if cur: secs.append((title, "\n".join(cur)))
            title, cur = " · ".join(hs), []
            i += 1; continue
        if p.endswith("?"): cur.append("Q. " + p)
        else: cur.append(p)
        i += 1
    if cur: secs.append((title, "\n".join(cur)))
    # join very short sections with the next one so each day has a worthwhile portion
    merged = []
    for tt, b in secs:
        if merged and len(merged[-1][1]) < 600:
            merged[-1] = (merged[-1][0] + " · " + tt, merged[-1][1] + "\n" + tt.upper() + "\n" + b)
        else: merged.append((tt, b))
    write("piusx", "Catechism of St Pius X", "book",
          "Catechism of Christian Doctrine published by order of Pope St Pius X. Translated by Msgr John Hagan, Irish College, Rome (1910–11). Public domain; text from the Internet Archive, with later editors' notes removed.", merged)

imitation(sys.argv[1]); exercises(sys.argv[2]); piusx(sys.argv[3])
