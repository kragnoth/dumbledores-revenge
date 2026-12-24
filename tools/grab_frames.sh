#!/usr/bin/env bash
# usage: grab_frames.sh VIDEO_ID OUT_DIR SECONDS [SECONDS...]   (720p PNG stills, no full video download)
# New stream links can return 403 for a few seconds, so failed stills are retried after a 12 s wait.
id=$1; out=$2; shift 2; mkdir -p "$out"
u=$(timeout 40 yt-dlp --no-warnings -g -f "bv*[height<=720][ext=mp4]/bv*[height<=720]" "https://www.youtube.com/watch?v=$id") || { echo "no stream for $id"; exit 1; }
todo=("$@")
for try in 1 2 3; do
  left=()
  for t in "${todo[@]}"; do timeout 40 ffmpeg -nostdin -v error -ss "$t" -i "$u" -frames:v 1 -y "$out/$id-$t.png" 2>/dev/null && [ -s "$out/$id-$t.png" ] || left+=("$t"); done
  todo=("${left[@]}"); [ ${#todo[@]} -eq 0 ] && break
  [ $try -lt 3 ] && sleep 12
done
[ ${#todo[@]} -eq 0 ] || echo "failed $id at: ${todo[*]}"
ls "$out/$id"-*.png
