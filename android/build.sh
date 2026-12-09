#!/usr/bin/env bash
set -euo pipefail
android="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$android/.."
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${sdk:?Define ANDROID_HOME con la ubicación del SDK de Android}"
tools="$sdk/build-tools/35.0.0"
platform="$sdk/platforms/android-35/android.jar"
output="$android/build"
mkdir -p "$output"/{classes,dex}
python3 "$android/prepare_assets.py"
"$tools/aapt2" compile --dir "$android/res" -o "$output/resources.zip"
"$tools/aapt2" link -I "$platform" --manifest "$android/AndroidManifest.xml" -A "$output/assets" \
    -o "$output/unsigned.apk" "$output/resources.zip"

mapfile -t sources < <(find "$android/src" -name '*.java' -print)
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -classpath "$platform" -d "$output/classes" "${sources[@]}"
mapfile -t classes < <(find "$output/classes" -name '*.class' -print)
"$tools/d8" --release --min-api 26 --lib "$platform" --output "$output/dex" "${classes[@]}"
zip -q -j "$output/unsigned.apk" "$output/dex/classes.dex"
"$tools/zipalign" -p -f 4 "$output/unsigned.apk" "$output/aligned.apk"

key_dir="$(mktemp -d "${RUNNER_TEMP:-$output}/mibolsillo-key.XXXXXXXX")"
trap 'rm -rf "$key_dir"' EXIT
if [[ -n "${MIBOLSILLO_KEYSTORE_BASE64:-}" && -n "${MIBOLSILLO_KEYSTORE_PASSWORD:-}" ]]; then
    printf '%s' "$MIBOLSILLO_KEYSTORE_BASE64" | base64 --decode > "$key_dir/signing.p12"
    export APK_SIGNING_PASSWORD="$MIBOLSILLO_KEYSTORE_PASSWORD"
elif [[ -n "${MIBOLSILLO_KEYSTORE_BASE64:-}${MIBOLSILLO_KEYSTORE_PASSWORD:-}" ]]; then
    printf '%s\n' 'Configura ambos secretos de firma o deja ambos vacíos.' >&2
    exit 1
else
    APK_SIGNING_PASSWORD="$(openssl rand -hex 24)"
    export APK_SIGNING_PASSWORD
    keytool -genkeypair -keystore "$key_dir/signing.p12" -storetype PKCS12 \
        -storepass:env APK_SIGNING_PASSWORD -alias mibolsillo -keyalg RSA \
        -keysize 2048 -validity 10000 -dname 'CN=Mi Bolsillo Android prueba'
fi
"$tools/apksigner" sign --ks "$key_dir/signing.p12" --ks-pass env:APK_SIGNING_PASSWORD \
    --ks-key-alias mibolsillo --v4-signing-enabled false --out "$output/MiBolsillo.apk" "$output/aligned.apk"
"$tools/apksigner" verify --verbose "$output/MiBolsillo.apk"
"$tools/zipalign" -c -p 4 "$output/MiBolsillo.apk"
unzip -tq "$output/MiBolsillo.apk"
