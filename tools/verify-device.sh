#!/usr/bin/env bash
# Verifica identidade e requisitos antes de qualquer operação de implantação.
set -euo pipefail
serial=${1:?Uso: verify-device.sh SERIAL IDENTIDADE_BOOT MODELO}
identity=${2:?Informe a identidade de boot previamente confirmada}
model=${3:?Informe o modelo previamente confirmado}
ADB=${ADB:-adb}
prop() { "$ADB" -s "$serial" shell getprop "$1" | tr -d '\r'; }
[[ $("$ADB" -s "$serial" get-state) == device ]]
[[ $(prop ro.boot.serialno) == "$identity" && $(prop ro.product.model) == "$model" ]] || { echo 'Identidade do aparelho divergente.' >&2; exit 1; }
sdk=$(prop ro.build.version.sdk)
[[ "$sdk" =~ ^[0-9]+$ && "$sdk" -ge 26 ]] || { echo 'API incompatível.' >&2; exit 1; }
"$ADB" -s "$serial" shell pm list features | grep -q 'feature:android.software.leanback'
printf 'Dispositivo validado: %s, API %s\n' "$model" "$sdk"
