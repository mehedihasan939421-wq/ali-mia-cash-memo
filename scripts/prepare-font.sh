#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
git clone --depth 1 --branch master https://github.com/potasiyam/Kalpurush.git "$temp/upstream"
font="$(find "$temp/upstream/release" -type f -iname '*.ttf' ! -iname '*ansi*' | sort | head -n 1)"
if [[ -z "$font" ]]; then
  curl --fail --location --retry 3 https://www.omicronlab.com/download/fonts/kalpurush.ttf --output "$temp/kalpurush.ttf"
  font="$temp/kalpurush.ttf"
fi
test -s "$font"
if command -v fc-scan >/dev/null 2>&1; then
  fc-scan --format '%{family}\n' "$font" | grep -i 'kalpurush'
fi
mkdir -p "$root/app/src/main/assets/fonts"
cp "$font" "$root/app/src/main/assets/fonts/kalpurush.ttf"
cp "$temp/upstream/LICENSE" "$root/app/src/main/assets/fonts/LICENSE-Kalpurush.txt"
