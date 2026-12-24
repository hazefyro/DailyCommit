#!/usr/bin/env bash
# Checks the signed release APKs and copies them to a folder under the names they are published with.
# Usage: prepare-release-apks.sh <tag> <output folder>
set -euo pipefail

tag="$1"
dist_dir="$2"
apk_dir="app/androidApp/build/outputs/apk/release"

android_sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$android_sdk" ] || [ ! -d "$android_sdk/build-tools" ]; then
  echo "Error: Android SDK build-tools directory not found" >&2
  exit 1
fi
apksigner="$(find "$android_sdk/build-tools" -maxdepth 2 -name apksigner -type f | sort -V | tail -n 1)"
if [ -z "$apksigner" ] || [ ! -x "$apksigner" ]; then
  echo "Error: apksigner not found under $android_sdk/build-tools" >&2
  exit 1
fi

summary="${GITHUB_STEP_SUMMARY:-/dev/null}"
mkdir -p "$dist_dir"
printf '## Android Release %s\n\n| APK | SHA-256 |\n| --- | --- |\n' "$tag" >> "$summary"

for name in arm64-v8a universal; do
  apk_source="$apk_dir/androidApp-$name-release.apk"
  if [ ! -f "$apk_source" ]; then
    echo "Error: expected signed release APK at $apk_source" >&2
    exit 1
  fi
  "$apksigner" verify --verbose "$apk_source"

  if [ "$name" = universal ]; then
    expected_abis="arm64-v8a armeabi-v7a x86 x86_64"
    apk_name="DailyCommit-$tag-universal.apk"
  else
    expected_abis="$name"
    apk_name="DailyCommit-$tag.apk"
  fi
  abis="$(unzip -Z1 "$apk_source" 'lib/*' | cut -d/ -f2 | sort -u | xargs)"
  if [ "$abis" != "$expected_abis" ]; then
    echo "Error: $apk_source has native code for '$abis' instead of '$expected_abis'" >&2
    exit 1
  fi

  cp "$apk_source" "$dist_dir/$apk_name"
  printf '| `%s` | `%s` |\n' "$apk_name" "$(sha256sum "$dist_dir/$apk_name" | cut -d' ' -f1)" >> "$summary"
done
