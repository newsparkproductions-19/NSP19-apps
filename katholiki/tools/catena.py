#!/usr/bin/env python3
"""Builds KATHOLIKI's Catena Aurea asset from CrossWire's public-domain SWORD module (zCom, KJV versification).

Usage: python3 catena.py MODULE_DIR KJV_BOOKS_TSV OUTDIR
MODULE_DIR holds nt.czs/nt.czv/nt.czz. Writes OUTDIR/<CODE>.txt, one note per verse: "chapter:verse<TAB>text",
with U+2029 between paragraphs. A note shared by several verses is written once, at its first verse.
"""
import re, sys, os, struct, zlib, html

NT = "MAT MRK LUK JHN ACT ROM 1CO 2CO GAL EPH PHP COL 1TH 2TH 1TI 2TI TIT PHM HEB JAS 1PE 2PE 1JN 2JN 3JN JUD REV".split()
PARA = " "

def osis_to_text(s):
    s = re.sub(r"<note\b.*?</note>", "", s, flags=re.S)
    s = re.sub(r'<div[^>]*type="x-p"[^>]*sID[^>]*/>', PARA, s)
    s = re.sub(r"<lb\s*/>", PARA, s)
    s = re.sub(r"<[^>]+>", "", s)
    s = html.unescape(s)
    s = re.sub(r"[ \t\r\n]+", " ", s)
    parts = [p.strip() for p in s.split(PARA)]
    return PARA.join(p for p in parts if p)

def main(moddir, books_tsv, out):
    counts = {}
    for line in open(books_tsv, encoding="utf-8"):
        if line.startswith("#") or not line.strip(): continue
        code, first, vc = line.rstrip("\n").split("\t")
        counts[code] = [int(x) for x in vc.split(",")]
    czv = open(os.path.join(moddir, "nt.czv"), "rb").read()
    czs = open(os.path.join(moddir, "nt.czs"), "rb").read()
    czz = open(os.path.join(moddir, "nt.czz"), "rb").read()
    cache = {}
    def entry(i):
        blk, off, size = struct.unpack("<IIH", czv[i * 10:i * 10 + 10])
        if size == 0: return None
        if blk not in cache:
            o, s, _ = struct.unpack("<III", czs[blk * 12:blk * 12 + 12])
            cache[blk] = zlib.decompress(czz[o:o + s])
        return (blk, off, size), cache[blk][off:off + size].decode("utf-8")
    os.makedirs(out, exist_ok=True)
    idx = 2  # 0 = module heading, 1 = testament heading
    total = 0
    for code in NT:
        idx += 1  # book heading
        lines = []
        seen = set()
        for c, n in enumerate(counts[code], 1):
            idx += 1  # chapter heading
            for v in range(1, n + 1):
                e = entry(idx); idx += 1
                if e and e[0] not in seen:
                    seen.add(e[0])
                    t = osis_to_text(e[1])
                    if t: lines.append(f"{c}:{v}\t{t}")
        if lines:
            with open(os.path.join(out, code + ".txt"), "w", encoding="utf-8") as f:
                f.write("\n".join(lines) + "\n")
            total += len(lines)
    assert idx == len(czv) // 10, (idx, len(czv) // 10)
    print(total, "notes")

if __name__ == "__main__":
    main(*sys.argv[1:4])
