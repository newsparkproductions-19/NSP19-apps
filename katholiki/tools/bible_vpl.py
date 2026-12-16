#!/usr/bin/env python3
"""Converts a verse-per-line Bible ("Book c:v<TAB>text", e.g. JPS 1917 / Weymouth) into the app's format:
books.tsv (code, first chapter, verse counts) plus <CODE>.txt files with "c:v<TAB>text" lines.
Usage: bible_vpl.py input.txt output_dir"""
import re, sys, os, collections
NAMES = {"Genesis":"GEN","Exodus":"EXO","Leviticus":"LEV","Numbers":"NUM","Deuteronomy":"DEU","Joshua":"JOS","Judges":"JDG","Ruth":"RUT",
"1 Samuel":"1SA","2 Samuel":"2SA","1 Kings":"1KI","2 Kings":"2KI","1 Chronicles":"1CH","2 Chronicles":"2CH","Ezra":"EZR","Nehemiah":"NEH",
"Esther":"EST","Job":"JOB","Psalm":"PSA","Psalms":"PSA","Proverbs":"PRO","Ecclesiastes":"ECC","Song of Solomon":"SNG","Isaiah":"ISA",
"Jeremiah":"JER","Lamentations":"LAM","Ezekiel":"EZK","Daniel":"DAN","Hosea":"HOS","Joel":"JOL","Amos":"AMO","Obadiah":"OBA","Jonah":"JON",
"Micah":"MIC","Nahum":"NAM","Habakkuk":"HAB","Zephaniah":"ZEP","Haggai":"HAG","Zechariah":"ZEC","Malachi":"MAL","Matthew":"MAT","Mark":"MRK",
"Luke":"LUK","John":"JHN","Acts":"ACT","Romans":"ROM","1 Corinthians":"1CO","2 Corinthians":"2CO","Galatians":"GAL","Ephesians":"EPH",
"Philippians":"PHP","Colossians":"COL","1 Thessalonians":"1TH","2 Thessalonians":"2TH","1 Timothy":"1TI","2 Timothy":"2TI","Titus":"TIT",
"Philemon":"PHM","Hebrews":"HEB","James":"JAS","1 Peter":"1PE","2 Peter":"2PE","1 John":"1JN","2 John":"2JN","3 John":"3JN","Jude":"JUD","Revelation":"REV"}
def main():
    src, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    books = collections.OrderedDict()
    for line in open(src, encoding="utf-8-sig"):
        m = re.match(r"^(.+?) (\d+):(\d+)\t(.*)$", line.rstrip("\n"))
        if not m: continue
        code = NAMES[m.group(1)]
        books.setdefault(code, []).append((int(m.group(2)), int(m.group(3)), m.group(4).strip()))
    with open(os.path.join(out, "books.tsv"), "w", encoding="utf-8") as t:
        t.write("# code<TAB>first chapter<TAB>verses in each chapter\n")
        for code, verses in books.items():
            counts = collections.OrderedDict()
            for c, v, _ in verses: counts[c] = max(counts.get(c, 0), v)
            t.write(f"{code}\t{min(counts)}\t{','.join(str(counts.get(c, 0)) for c in range(min(counts), max(counts) + 1))}\n")
            with open(os.path.join(out, code + ".txt"), "w", encoding="utf-8") as f:
                for c, v, text in verses: f.write(f"{c}:{v}\t{text}\n")
    print(len(books), "books,", sum(len(v) for v in books.values()), "verses")

if __name__ == "__main__":
    main()
