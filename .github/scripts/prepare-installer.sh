#!/usr/bin/env bash
# Copies the desktop installer built on this system to a folder under the name it is published with.
# Usage: prepare-installer.sh <tag> <output folder>
set -euo pipefail

tag="$1"
dist_dir="$2"

shopt -s nullglob
installers=(app/desktopApp/build/compose/binaries/main/{dmg,msi,deb}/*.{dmg,msi,deb})
if [ "${#installers[@]}" -ne 1 ]; then
  echo "Error: expected one installer, found ${#installers[@]}: ${installers[*]}" >&2
  exit 1
fi

name="DailyCommit-$tag.${installers[0]##*.}"
mkdir -p "$dist_dir"
cp "${installers[0]}" "$dist_dir/$name"
checksum="$(shasum -a 256 "$dist_dir/$name" | cut -d' ' -f1)"
printf '| Installer | SHA-256 |\n| --- | --- |\n| `%s` | `%s` |\n' "$name" "$checksum" >> "${GITHUB_STEP_SUMMARY:-/dev/stdout}"
