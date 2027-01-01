#!/usr/bin/env bash
set -euo pipefail

# Downloads and SHA-256 verifies the CC BY 4.0 Piper voice models directly into
# app/src/main/assets/piper/ for GitHub / F-Droid offline reproducible builds.
# When present in assets/, Gradle skips downloading automatically.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
STATIC_DIR="$ROOT_DIR/app/src/main/assets"
DEST_BASE="${PIPER_DEST_DIR:-$STATIC_DIR}"

fetch_and_verify() {
  local rel_path="$1"
  local url="$2"
  local expected_sha="$3"
  local static_file="$STATIC_DIR/$rel_path"
  local dest="$DEST_BASE/$rel_path"

  if [[ -f "$static_file" ]]; then
    local static_sha
    static_sha="$(sha256sum "$static_file" | awk '{print $1}')"
    if [[ "$static_sha" == "$expected_sha" ]]; then
      echo "OK (committed in assets): $rel_path"
      return 0
    fi
  fi

  mkdir -p "$(dirname "$dest")"
  if [[ -f "$dest" ]]; then
    local existing_sha
    existing_sha="$(sha256sum "$dest" | awk '{print $1}')"
    if [[ "$existing_sha" == "$expected_sha" ]]; then
      echo "OK (already cached): $rel_path"
      return 0
    fi
  fi

  echo "Downloading $rel_path..."
  curl -fL --retry 3 --retry-delay 2 --retry-all-errors --connect-timeout 30 "$url" -o "$dest.part"
  local actual_sha
  actual_sha="$(sha256sum "$dest.part" | awk '{print $1}')"
  if [[ "$actual_sha" != "$expected_sha" ]]; then
    rm -f "$dest.part"
    echo "ERROR: SHA-256 mismatch for $rel_path (expected $expected_sha, got $actual_sha)" >&2
    exit 1
  fi
  mv "$dest.part" "$dest"
  echo "Verified & saved: $rel_path"
}

fetch_and_verify \
  "piper/en_GB-alba-medium/en_GB-alba-medium.onnx" \
  "https://huggingface.co/csukuangfj/vits-piper-en_GB-alba-medium/resolve/main/en_GB-alba-medium.onnx" \
  "c904d007a8047ab13628b021351b983d0a2627c0d7a81c64a6fe9ad661adb1cf"

fetch_and_verify \
  "piper/en_GB-vctk-medium/en_GB-vctk-medium.onnx" \
  "https://huggingface.co/csukuangfj/vits-piper-en_GB-vctk-medium/resolve/main/en_GB-vctk-medium.onnx" \
  "589b35f4acb05410179f0e46f34c2749634dde801b1e2883717782b100b6e9d5"
