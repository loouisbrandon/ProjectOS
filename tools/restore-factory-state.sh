#!/usr/bin/env bash
# Restaura apenas a associação HOME registrada antes da implantação.
set -euo pipefail
serial=${1:?Uso: restore-factory-state.sh SERIAL IDENTIDADE_BOOT MODELO HOME_ORIGINAL}
identity=${2:?Informe a identidade de boot}
model=${3:?Informe o modelo}
original=${4:?Informe o componente HOME original registrado}
ADB=${ADB:-adb}
"$(dirname "$0")/verify-device.sh" "$serial" "$identity" "$model"
"$ADB" -s "$serial" shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -F "$original" >/dev/null
"$ADB" -s "$serial" shell cmd package set-home-activity --user 0 "$original"
"$ADB" -s "$serial" shell am start -W -n "$original"
resolved=$("$ADB" -s "$serial" shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r' | tail -1)
[[ "$resolved" == "$original" ]] || { echo 'HOME original não confirmado.' >&2; exit 1; }
printf 'HOME restaurado: %s\n' "$resolved"
