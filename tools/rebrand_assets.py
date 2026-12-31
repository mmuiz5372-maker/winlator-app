#!/usr/bin/env python3
"""Rewrite the data path baked into the bundled archives: com.winlator -> com.sampgame.
Both names are 12 bytes, so binaries keep their layout."""
import io, lzma, pathlib, sys, tarfile
import zstandard

OLD, NEW = b'com.winlator', b'com.sampgame'
assert len(OLD) == len(NEW)

def rebrand(path):
    raw = path.read_bytes()
    zst = path.suffix == '.tzst'
    data = zstandard.ZstdDecompressor().stream_reader(io.BytesIO(raw)).read() if zst else lzma.decompress(raw)
    if OLD not in data:
        return
    out = io.BytesIO()
    with tarfile.open(fileobj=io.BytesIO(data), mode='r:') as src, \
         tarfile.open(fileobj=out, mode='w', format=tarfile.GNU_FORMAT) as dst:
        for m in src:
            m.linkname = m.linkname.replace(OLD.decode(), NEW.decode())
            m.name = m.name.replace(OLD.decode(), NEW.decode())
            m.pax_headers = {}
            body = None
            if m.isreg():
                blob = src.extractfile(m).read().replace(OLD, NEW)
                m.size = len(blob)
                body = io.BytesIO(blob)
            dst.addfile(m, body)
    result = out.getvalue()
    assert OLD not in result, path
    packed = zstandard.ZstdCompressor(level=19, threads=-1).compress(result) if zst else lzma.compress(result)
    path.write_bytes(packed)
    print('rebranded', path)

for f in sorted(pathlib.Path(sys.argv[1]).rglob('*')):
    if f.suffix in ('.tzst', '.txz'):
        rebrand(f)
