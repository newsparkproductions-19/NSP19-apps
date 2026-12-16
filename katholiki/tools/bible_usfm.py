#!/usr/bin/env python3
"""Builds a KATHOLIKI Bible asset from a folder of USFM files (e.g. eBible.org's public-domain KJV with Apocrypha).

Usage: python3 bible_usfm.py USFM_DIR OUTDIR
Writes OUTDIR/books.tsv (code, name, verse count per chapter) and OUTDIR/<CODE>.txt, one verse per line:
"chapter:verse<TAB>text". Verse 0 is a psalm title. Inside the text, U+E000…U+E001 mark words of Jesus
and U+E002…U+E003 the translators' added (italic) words.
"""
import re, sys, os, glob

WJ_ON, WJ_OFF, ADD_ON, ADD_OFF = "\ue000", "\ue001", "\ue002", "\ue003"

def clean_markup(s):
    s = re.sub(r"\\f .*?\\f\*", "", s)                 # footnotes
    s = re.sub(r"\\x .*?\\x\*", "", s)                 # cross references
    s = re.sub(r"\\\+?w ([^|\\]*)\|[^\\]*\\\+?w\*", r"\1", s)  # \w word|strong="…"\w*
    s = re.sub(r"\\\+?w ([^\\]*)\\\+?w\*", r"\1", s)
    s = s.replace("\\wj*", WJ_OFF).replace("\\wj ", WJ_ON)
    s = re.sub(r"\\\+?add\*", ADD_OFF, s)
    s = re.sub(r"\\\+?add ", ADD_ON, s)
    s = re.sub(r"\\\+?(nd|tl|qs|sc|bk|k|em|it|bd|no)\*", "", s)
    s = re.sub(r"\\\+?(nd|tl|qs|sc|bk|k|em|it|bd|no) ", "", s)
    s = re.sub(r"\\[a-z0-9]+\*?", "", s)                # any other marker
    return re.sub(r"\s+", " ", s).strip()

def parse(path):
    text = open(path, encoding="utf-8").read()
    code = re.search(r"\\id (\w+)", text).group(1)
    chapters = {}   # c -> {v: text}
    c = 0; v = None; title_buf = None
    # tokenise by paragraph/verse/chapter markers while keeping order
    for tok in re.split(r"(?=\\(?:c|v|d|p|q\d?|m|b|s\d?|ms\d?|mt\d?|ip|is\d?|imt\d?|ide|h|toc\d|id)\b)", text):
        tok = tok.strip()
        if not tok: continue
        m = re.match(r"\\c (\d+)", tok)
        if m:
            c = int(m.group(1)); chapters.setdefault(c, {}); v = None; continue
        m = re.match(r"\\v (\d+)[\-\d]*\s?(.*)", tok, re.S)
        if m and c:
            v = int(m.group(1)); chapters[c][v] = clean_markup(m.group(2)); continue
        m = re.match(r"\\d\s(.*)", tok, re.S)
        if m and c:
            chapters[c][0] = clean_markup(m.group(1)); v = None; continue
        m = re.match(r"\\(?:p|q\d?|m|b)\b\s?(.*)", tok, re.S)
        if m and c and v is not None and m.group(1).strip():
            chapters[c][v] = (chapters[c][v] + " " + clean_markup(m.group(1))).strip()
    return code, chapters

def main(src, out):
    os.makedirs(out, exist_ok=True)
    rows = []
    for path in sorted(glob.glob(os.path.join(src, "*.usfm")) + glob.glob(os.path.join(src, "*.SFM"))):
        code, chapters = parse(path)
        if not chapters: continue
        with open(os.path.join(out, code + ".txt"), "w", encoding="utf-8") as f:
            for c in sorted(chapters):
                for v in sorted(chapters[c]):
                    f.write(f"{c}:{v}\t{chapters[c][v]}\n")
        counts = ",".join(str(max([v for v in chapters[c] if v > 0], default=0)) for c in sorted(chapters))
        first = min(chapters)
        rows.append(f"{code}\t{first}\t{counts}")
    with open(os.path.join(out, "books.tsv"), "w", encoding="utf-8") as f:
        f.write("# code<TAB>first chapter<TAB>verses in each chapter\n")
        f.write("\n".join(rows) + "\n")
    print(len(rows), "books")

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
