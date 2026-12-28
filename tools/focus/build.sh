#!/usr/bin/env bash
# Compila o alvo sem Gradle, sem rede e sem gerar chaves ou instalar no aparelho.
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}
tools="$sdk/build-tools/${BUILD_TOOLS:-37.0.0}"
platform="$sdk/platforms/${ANDROID_PLATFORM:-android-37.0}/android.jar"
if [[ ! -f "$platform" && -z ${ANDROID_PLATFORM:-} ]]; then
    platform="$sdk/platforms/android-37/android.jar"
fi
keystore=${DEBUG_KEYSTORE:-$HOME/.android/debug.keystore}
[[ -r "$platform" ]] || { echo "Informe uma plataforma SDK instalada em ANDROID_PLATFORM." >&2; exit 1; }
[[ -r "$keystore" ]] || { echo "Informe uma chave de desenvolvimento existente em DEBUG_KEYSTORE." >&2; exit 1; }
mkdir -p build
scratch=$(mktemp -d "$PWD/build/temp.XXXXXXXX")
trap 'rm -rf -- "$scratch"' EXIT
mkdir -p "$scratch/classes"
javac -encoding UTF-8 --release 17 -classpath "$platform" -d "$scratch/classes" src/*.java
"$tools/d8" --release --min-api 26 --lib "$platform" --output "$scratch" \
    "$scratch/classes/io/github/margantcovka/tvlauncher/projectos/focus/"*.class
"$tools/aapt2" compile --dir res -o "$scratch/resources.zip"
"$tools/aapt2" link -I "$platform" --manifest AndroidManifest.xml -o "$scratch/raw.apk" "$scratch/resources.zip"
(cd "$scratch" && zip -q -0 raw.apk classes.dex)
"$tools/zipalign" -f 4 "$scratch/raw.apk" "$scratch/aligned.apk"
# Senha padrão pública de debug do Android. Use DEBUG_STORE_PASS se a instalação for personalizada.
export DEBUG_STORE_PASS=${DEBUG_STORE_PASS:-android}
export DEBUG_KEY_PASS=${DEBUG_KEY_PASS:-$DEBUG_STORE_PASS}
"$tools/apksigner" sign --ks "$keystore" --ks-key-alias "${DEBUG_KEY_ALIAS:-androiddebugkey}" \
    --ks-pass env:DEBUG_STORE_PASS --key-pass env:DEBUG_KEY_PASS --v4-signing-enabled false \
    --out "$scratch/target.apk" "$scratch/aligned.apk"
"$tools/apksigner" verify "$scratch/target.apk"
"$tools/zipalign" -c 4 "$scratch/target.apk"
mv "$scratch/target.apk" build/ProjectOS-Foco.apk
echo "APK verificado em $PWD/build/ProjectOS-Foco.apk"
