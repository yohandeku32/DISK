#!/usr/bin/env bash
set -euo pipefail
tmp=$(mktemp -d)
dest="$PWD/src/main/assets"
mkdir -p "$dest"
cd "$tmp"
npm pack dseg --ignore-scripts --silent
tar -xzf *.tgz
for variant in DSEG14Classic-BoldItalic DSEG14Classic-Italic DSEG7Classic-Italic; do
  file=$(find package -iname "$variant.ttf" | head -1)
  if [[ -z "$file" ]]; then find package -iname '*.ttf'; exit 1; fi
  cp "$file" "$dest/$variant.ttf"
done
license=$(find package -iname 'license*' -o -iname 'ofl*' | head -1)
if [[ -n "$license" ]]; then cp "$license" "$dest/DSEG-LICENSE.txt"; else
  curl -fsSL https://raw.githubusercontent.com/keshikan/DSEG/master/DSEG-LICENSE.txt -o "$dest/DSEG-LICENSE.txt"
fi
grep -i 'open font license' "$dest/DSEG-LICENSE.txt"
