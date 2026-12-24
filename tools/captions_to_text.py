#!/usr/bin/env python3
"""json3 captions -> timestamped plain text, one line per ~30 s. Usage: captions_to_text.py [series...]"""
import json, sys, pathlib
root = pathlib.Path(__file__).resolve().parent.parent / "research"
series = sys.argv[1:] or [p.name for p in (root / "transcripts").iterdir() if p.is_dir()]
for s in series:
    titles = {}
    for l in open(root / "index" / f"{s}.tsv"):
        n, vid, dur, title = l.rstrip("\n").split("\t", 3); titles[f"{n}-{vid}"] = title
    out = root / "text" / s; out.mkdir(parents=True, exist_ok=True); done = 0
    for key, title in titles.items():
        d = root / "transcripts" / s
        src = next((p for p in (d / f"{k}.{l}.json3" for l in ("en-orig", "en") for k in (key, key.split("-", 1)[1])) if p.exists()), None)
        if not src: continue
        b = {}
        for e in json.loads(src.read_text()).get("events", []):
            t = "".join(x.get("utf8", "") for x in e.get("segs", [])).strip()
            if t: b.setdefault(e["tStartMs"] // 30000, []).append(t.replace("\n", " "))
        (out / f"{key}.txt").write_text(f"# {title}\n# https://www.youtube.com/watch?v={key.split('-',1)[1]}\n" +
            "".join(f"[{k//2:02d}:{k%2*30:02d}] {' '.join(v)}\n" for k, v in sorted(b.items())))
        done += 1
    print(f"{s}: {done}/{len(titles)} transcripts")
