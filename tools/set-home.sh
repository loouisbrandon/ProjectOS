#!/usr/bin/env bash
set -euo pipefail
serial=${1:?Uso: set-home.sh SERIAL IDENTIDADE_BOOT MODELO}
identity=${2:?Informe a identidade de boot}
model=${3:?Informe o modelo}
ADB=${ADB:-adb}
"$(dirname "$0")/verify-device.sh" "$serial" "$identity" "$model"
component='io.github.margantcovka.tvlauncher.projectos/io.github.margantcovka.tvlauncher.MainActivity'
resolve() { "$ADB" -s "$serial" shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r' | tail -1; }
"$ADB" -s "$serial" shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -F "$component" >/dev/null
before=$(resolve)
printf 'HOME anterior: %s\n' "$before"
if [[ "$before" != "$component" ]]; then
  "$ADB" -s "$serial" shell cmd package set-home-activity --user 0 "$component"
fi
[[ $(resolve) == "$component" ]] || { echo 'HOME não confirmado; examine o estado e use o script de recuperação.' >&2; exit 1; }
printf 'HOME confirmado: %s\n' "$component"
