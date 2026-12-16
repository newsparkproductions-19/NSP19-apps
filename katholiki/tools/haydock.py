#!/usr/bin/env python3
"""Builds KATHOLIKI's Haydock commentary asset from the text of the public-domain 1859 Haydock notes.

Usage: pdftotext Haydock_Catholic_Bible_Commentary.pdf hay.txt; python3 haydock.py hay.txt OUTDIR
Writes OUTDIR/<USFM code>.txt with one note per line: "chapter:verse<TAB>text" (verse 0 = chapter
introduction). Chapters use the Hebrew (KJV) psalm numbers; the note keeps Haydock's own "Ver. n".
"""
import re, sys, os, collections

DOUAY = {
 "GENESIS":"GEN","EXODUS":"EXO","LEVITICUS":"LEV","NUMBERS":"NUM","DEUTERONOMY":"DEU","JOSUE":"JOS","JUDGES":"JDG","RUTH":"RUT",
 "1 KINGS":"1SA","2 KINGS":"2SA","3 KINGS":"1KI","4 KINGS":"2KI","1 PARALIPOMENON":"1CH","2 PARALIPOMENON":"2CH","1 ESDRAS":"EZR",
 "2 ESDRAS":"NEH","TOBIAS":"TOB","JUDITH":"JDT","ESTHER":"EST","JOB":"JOB","PSALM":"PSA","PSALMS":"PSA","PROVERBS":"PRO",
 "ECCLESIASTES":"ECC","CANTICLE OF CANTICLES":"SNG","WISDOM":"WIS","ECCLESIASTICUS":"SIR","ISAIAS":"ISA","JEREMIAS":"JER",
 "LAMENTATIONS":"LAM","BARUCH":"BAR","EZECHIEL":"EZK","DANIEL":"DAN","OSEE":"HOS","JOEL":"JOL","AMOS":"AMO","ABDIAS":"OBA",
 "JONAS":"JON","MICHEAS":"MIC","NAHUM":"NAM","HABACUC":"HAB","SOPHONIAS":"ZEP","AGGEUS":"HAG","ZACHARIAS":"ZEC","MALACHIAS":"MAL",
 "1 MACHABEES":"1MA","2 MACHABEES":"2MA","MATTHEW":"MAT","MARK":"MRK","LUKE":"LUK","JOHN":"JHN","ACTS":"ACT","ROMANS":"ROM",
 "1 CORINTHIANS":"1CO","2 CORINTHIANS":"2CO","GALATIANS":"GAL","EPHESIANS":"EPH","PHILIPPIANS":"PHP","COLOSSIANS":"COL",
 "1 THESSALONIANS":"1TH","2 THESSALONIANS":"2TH","1 TIMOTHY":"1TI","2 TIMOTHY":"2TI","TITUS":"TIT","PHILEMON":"PHM","HEBREWS":"HEB",
 "JAMES":"JAS","1 PETER":"1PE","2 PETER":"2PE","1 JOHN":"1JN","2 JOHN":"2JN","3 JOHN":"3JN","JUDE":"JUD","APOCALYPSE":"REV",
}

def hebrew_psalm(v):
    if v <= 8: return v
    if v == 9: return 9
    if v <= 112: return v + 1
    if v == 113: return 114
    if v in (114, 115): return 116
    if v <= 145: return v + 1
    if v in (146, 147): return 147
    return v

HEADING = re.compile(r"^(" + "|".join(sorted(map(re.escape, DOUAY), key=len, reverse=True)) + r") (\d{1,3})$")
VERSE = re.compile(r"^Ver\. (\d+)\.\s*(.*)$")
LIG = {"ﬁ": "fi", "ﬂ": "fl", "ﬀ": "ff", "ﬃ": "ffi", "ﬄ": "ffl", "­": ""}

def clean(s):
    for a, b in LIG.items(): s = s.replace(a, b)
    return s.replace("\f", "").rstrip()

def main(src, out):
    os.makedirs(out, exist_ok=True)
    notes = collections.defaultdict(list)  # code -> [(ch, v, text)]
    book = ch = None
    verse = None
    buf = []
    def flush():
        if book and buf:
            text = " ".join(buf)
            text = re.sub(r"(\w)- (\w)", r"\1-\2", text)  # joined hyphenated line ends
            text = re.sub(r"\s+", " ", text).strip()
            if text:
                v = verse if verse is not None else 0
                label = f"Ver. {verse}. " if verse is not None else ""
                notes[book].append((ch, v, label + text))
        buf.clear()
    for raw in open(src, encoding="utf-8"):
        line = clean(raw)
        m = HEADING.match(line.strip())
        if m:
            flush()
            book = DOUAY[m.group(1)]
            n = int(m.group(2))
            ch = hebrew_psalm(n) if book == "PSA" else n
            verse = None
            continue
        if book is None or not line.strip():
            continue
        vm = VERSE.match(line.strip())
        if vm:
            flush()
            verse = int(vm.group(1))
            buf.append(vm.group(2))
        else:
            buf.append(line.strip())
    flush()
    total = 0
    for code, items in notes.items():
        with open(os.path.join(out, code + ".txt"), "w", encoding="utf-8") as f:
            for c, v, t in items:
                f.write(f"{c}:{v}\t{t}\n")
                total += 1
    print(f"{len(notes)} books, {total} notes")

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
