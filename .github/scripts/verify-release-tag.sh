#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 || $# -gt 2 ]]; then
  echo "Usage: $0 <tag> [gradle.properties path]" >&2
  exit 2
fi

tag="$1"
props_file="${2:-gradle.properties}"

if [[ ! -f "$props_file" ]]; then
  echo "Error: properties file not found: $props_file" >&2
  exit 1
fi

read_property() {
  local key="$1"
  local value=""
  local count=0
  local line raw_key raw_val

  while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%$'\r'}"
    if [[ "$line" =~ ^[[:space:]]*(#.*|!.*)?$ ]]; then
      continue
    fi
    if [[ "$line" =~ ^[[:space:]]*([^[:space:]=:]+)[[:space:]]*[=:][[:space:]]*(.*)$ ]]; then
      raw_key="${BASH_REMATCH[1]}"
      raw_val="${BASH_REMATCH[2]}"
    elif [[ "$line" =~ ^[[:space:]]*([^[:space:]=:]+)[[:space:]]+(.*)$ ]]; then
      raw_key="${BASH_REMATCH[1]}"
      raw_val="${BASH_REMATCH[2]}"
    elif [[ "$line" =~ ^[[:space:]]*([^[:space:]=:]+)[[:space:]]*$ ]]; then
      raw_key="${BASH_REMATCH[1]}"
      raw_val=""
    else
      continue
    fi
    if [[ "$raw_key" == "$key" ]]; then
      raw_val="${raw_val%"${raw_val##*[![:space:]]}"}"
      value="$raw_val"
      count=$((count + 1))
    fi
  done < "$props_file"

  if [[ "$count" -eq 0 ]]; then
    echo "Error: property '$key' not found in $props_file" >&2
    return 1
  fi
  if [[ "$count" -gt 1 ]]; then
    echo "Error: property '$key' defined multiple times in $props_file" >&2
    return 1
  fi

  printf '%s' "$value"
}

version_name="$(read_property "app.versionName")"
version_code="$(read_property "app.versionCode")"

if [[ -z "$version_name" ]]; then
  echo "Error: app.versionName in $props_file is empty" >&2
  exit 1
fi

if [[ ! "$version_code" =~ ^[1-9][0-9]*$ ]]; then
  echo "Error: app.versionCode in $props_file must be a positive integer, got '$version_code'" >&2
  exit 1
fi

expected_tag="v${version_name}"
if [[ "$tag" != "$expected_tag" ]]; then
  echo "Error: tag '$tag' does not match app.versionName '$version_name' in $props_file (expected '$expected_tag')" >&2
  exit 1
fi

echo "Verified tag '$tag' matches app.versionName '$version_name' (versionCode $version_code)."
