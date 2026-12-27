#!/usr/bin/env bash
# Instala um APK previamente verificado, preservando dados de instalações existentes.
set -euo pipefail
serial=${1:?Uso: deploy-projectos.sh SERIAL IDENTIDADE_BOOT MODELO APK SHA256}
identity=${2:?Informe a identidade de boot}
model=${3:?Informe o modelo}
apk=${4:?Informe o APK}
expected=${5:?Informe o SHA-256 de referência}
: "${APKSIGNER:?Informe o caminho do apksigner do Android SDK}"
: "${AAPT:?Informe o caminho do aapt do Android SDK}"
ADB=${ADB:-adb}
"$(dirname "$0")/verify-device.sh" "$serial" "$identity" "$model"
printf '%s  %s\n' "$expected" "$apk" | shasum -a 256 -c
"$APKSIGNER" verify "$apk"
pkg=io.github.margantcovka.tvlauncher.projectos
badging=$("$AAPT" dump badging "$apk")
[[ "$badging" == *"package: name='$pkg'"* ]] || { echo 'Pacote inesperado.' >&2; exit 1; }
cert() { "$APKSIGNER" verify --print-certs "$1" | awk '/certificate SHA-256 digest:/ {print $NF}'; }
installed=$("$ADB" -s "$serial" shell pm path "$pkg" | tr -d '\r' | sed -n 's/^package://p' | head -1)
if [[ -n "$installed" ]]; then
  temp=$(mktemp -d); trap 'rm -rf "$temp"' EXIT
  "$ADB" -s "$serial" pull "$installed" "$temp/base.apk" >/dev/null
  [[ $(cert "$temp/base.apk") == "$(cert "$apk")" ]] || { echo 'Assinatura incompatível; instalação preservada.' >&2; exit 1; }
  if cmp -s "$temp/base.apk" "$apk"; then echo 'APK já instalado.'; exit 0; fi
fi
"$ADB" -s "$serial" install -r "$apk"
