#!/usr/bin/env bash
# Volta ao ProjectOS oficial usando apenas a tecla HOME.
set -euo pipefail
if [[ $# -ne 3 ]]; then
    echo "Uso: $0 SERIAL IDENTIDADE_BOOT MODELO" >&2
    exit 2
fi

serial=$1
adb_bin=${ADB:-adb}
stable=io.github.margantcovka.tvlauncher.projectos/io.github.margantcovka.tvlauncher.MainActivity
"$(dirname "$0")/verify-device.sh" "$@"
resolved=$("$adb_bin" -s "$serial" shell cmd package resolve-activity --brief \
    -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r' | tail -n 1)
if [[ "$resolved" != "$stable" ]]; then
    echo 'O HOME atual diverge do ProjectOS oficial. Confira a associação antes de prosseguir.' >&2
    exit 1
fi

"$adb_bin" -s "$serial" shell input keyevent HOME
for attempt in {1..20}; do
    top=$("$adb_bin" -s "$serial" shell dumpsys activity activities | awk '/topResumedActivity=/ {print}')
    if [[ "$top" == *" $stable}"* || "$top" == *" $stable "* ]]; then
        echo 'ProjectOS oficial em primeiro plano.'
        exit 0
    fi
    sleep 0.5
done
echo 'O Android não confirmou o retorno à atividade oficial em primeiro plano.' >&2
exit 1
