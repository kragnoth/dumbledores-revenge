#!/usr/bin/env bash
# usage: fetch_captions.sh SERIES  (reads research/index/SERIES.tsv; resumable)
cd "$(dirname "$0")/.."; s=$1; d=research/transcripts/$s; mkdir -p "$d"
while IFS=$'\t' read -r n id dur title; do
  ls "$d/$n-$id".*.json3 >/dev/null 2>&1 && continue
  echo "https://www.youtube.com/watch?v=$id" 
done < research/index/$s.tsv > "$d/.todo"
[ -s "$d/.todo" ] || { echo "$s complete"; exit 0; }
yt-dlp --ignore-errors --no-warnings --socket-timeout 15 --retries 2 --sleep-subtitles 1 \
  --skip-download --write-subs --write-auto-subs --sub-langs en-orig,en --sub-format json3 \
  -o "$d/%(id)s.%(ext)s" -a "$d/.todo" 2>&1 | grep -E "ERROR|429" > "$d/.errors"
while IFS=$'\t' read -r n id dur title; do
  for f in "$d/$id".*.json3; do [ -e "$f" ] && mv "$f" "$d/$n-$(basename "$f")"; done
done < research/index/$s.tsv
echo "$s: $(ls $d/*.json3 2>/dev/null | wc -l) caption files; errors: $(wc -l < $d/.errors)"
