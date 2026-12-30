#!/usr/bin/env bash
# Run from the project root after assembleRelease. Output is a single signed APK.
set -euo pipefail
bt="${ANDROID_HOME:?}/build-tools/37.0.0"
python3 bundle.py "${1:-pack}"
"$bt/zipalign" -f -P 16 4 bundled-unsigned.apk aligned.apk
"$bt/apksigner" sign --ks "${KEYSTORE:?}" --ks-pass "file:${PASSWORD_FILE:?}" --ks-key-alias sven --v4-signing-enabled false --out Parakeetype-SV-EN.apk aligned.apk
"$bt/zipalign" -c -P 16 4 Parakeetype-SV-EN.apk
"$bt/apksigner" verify --verbose --print-certs Parakeetype-SV-EN.apk
sha256sum Parakeetype-SV-EN.apk
