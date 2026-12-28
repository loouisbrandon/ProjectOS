#!/usr/bin/env bash
# Ensaio local. A atualização oficial pertence ao deploy-projectos.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${SERIAL:?Informe o serial ADB}" "${BOOT_ID:?Informe a identidade de boot}" "${MODEL:?Informe o modelo}"
: "${AAPT:?Informe o caminho do aapt}" "${APKSIGNER:?Informe o caminho do apksigner}"
ADB=${ADB:-adb}
pkg=io.github.margantcovka.tvlauncher.projectos.cinema
apk=app/build/outputs/apk/cinema/app-cinema.apk
./gradlew -q assembleCinema
"$APKSIGNER" verify --print-certs "$apk"
badging=$("$AAPT" dump badging "$apk")
manifest=$("$AAPT" dump xmltree "$apk" AndroidManifest.xml)
[[ "$badging" == *"package: name='$pkg'"* && "$manifest" != *android.intent.category.HOME* ]] || {
    echo 'O artefato não está isolado.' >&2
    exit 1
}
tools/verify-device.sh "$SERIAL" "$BOOT_ID" "$MODEL"
"$ADB" -s "$SERIAL" install -r "$apk"
"$ADB" -s "$SERIAL" shell am start -W -n "$pkg/io.github.margantcovka.tvlauncher.MainActivity"
