#!/usr/bin/env sh
set -eu

# Generates a disposable upload keystore for testing the hardened R8 release APK
# without committing secrets or modifying app/build.gradle.kts signingConfigs.
OUT_KEYSTORE="${1:-/tmp/telefam-disposable-upload.jks}"
PASS="${DISPOSABLE_KEYSTORE_PASS:-$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)}"

if [ -z "${DISPOSABLE_KEYSTORE_PASS:-}" ]; then
  rm -f "$OUT_KEYSTORE"
fi

if [ ! -f "$OUT_KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$OUT_KEYSTORE" \
    -alias upload \
    -keyalg RSA -keysize 2048 -validity 30 \
    -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Telefam Disposable, OU=Dev, O=Telefam, L=Nairobi, S=Nairobi, C=KE"
fi

KEYSTORE_PATH="$OUT_KEYSTORE" STORE_PASSWORD="$PASS" KEY_PASSWORD="$PASS" \
  ./gradlew :app:assembleRelease
echo "Release APK built with R8 shrinking/obfuscation at: app/build/outputs/apk/release/app-release.apk"
