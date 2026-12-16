#!/usr/bin/env python3
"""Packs the bundled texts in content/ into xz files in app/src/main/assets/packs/ (about 28% smaller
than the APK's own zip compression). Each pack is a sequence of entries: name, '\n', byte length,
'\n', bytes. The app unpacks a pack the first time it is needed.
Usage (from the katholiki folder): python3 tools/pack_texts.py"""
import lzma, os, sys
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
src = os.path.join(root, "content")
dst = os.path.join(root, "app", "src", "main", "assets", "packs")
os.makedirs(dst, exist_ok=True)
for kind in sorted(os.listdir(src)):
    kdir = os.path.join(src, kind)
    if not os.path.isdir(kdir): continue
    for name in sorted(os.listdir(kdir)):
        d = os.path.join(kdir, name)
        if not os.path.isdir(d): continue
        out = bytearray()
        for f in sorted(os.listdir(d)):
            data = open(os.path.join(d, f), "rb").read()
            out += f.encode() + b"\n" + str(len(data)).encode() + b"\n" + data
        packed = lzma.compress(bytes(out), format=lzma.FORMAT_XZ, check=lzma.CHECK_CRC32, preset=9 | lzma.PRESET_EXTREME)
        open(os.path.join(dst, f"{kind}-{name}.xz"), "wb").write(packed)
        print(f"{kind}/{name}: {len(out)} -> {len(packed)}")
