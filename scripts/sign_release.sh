#!/bin/bash
# Signs an APK built by CI with the release key, and checks the result.
# Usage: sign_release.sh <unsigned.apk> <signed.apk>
# DROIDPILOT_SIGNING_DIR holds droidpilot-release.p12 and password.txt (default: ~/droidpilot-signing).
set -euo pipefail
input=$1
output=$2
keys=${DROIDPILOT_SIGNING_DIR:-$HOME/droidpilot-signing}
root=$(dirname "$(dirname "$(realpath "$0")")")
tools=$(find "${ANDROID_HOME:-$HOME/Android/Sdk}/build-tools" -mindepth 1 -maxdepth 1 | sort -V | tail -1)
expected=$(grep -oE '[0-9a-f]{64}' "$root/docs/releasing.md" | head -1)

aligned=$(mktemp --suffix .apk)
trap 'rm -f "$aligned"' EXIT
"$tools/zipalign" -f -P 16 4 "$input" "$aligned"
"$tools/apksigner" sign --ks "$keys/droidpilot-release.p12" --ks-key-alias droidpilot \
  --ks-pass "file:$keys/password.txt" --v4-signing-enabled false --out "$output" "$aligned" 2>/dev/null

"$tools/zipalign" -c -P 16 4 "$output" || { echo "Not aligned" >&2; exit 1; }
actual=$("$tools/apksigner" verify --print-certs "$output" 2>/dev/null | sed -n 's/.*certificate SHA-256 digest: //p')
[ "$actual" = "$expected" ] || { echo "Unexpected certificate: $actual" >&2; exit 1; }
badging=$("$tools/aapt2" dump badging "$output")
if grep -qE 'application-debuggable|android.permission.INTERNET' <<< "$badging"; then
  echo "The APK is debuggable or requests INTERNET" >&2
  exit 1
fi
head -1 <<< "$badging"
sha256sum "$output"
