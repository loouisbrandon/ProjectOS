#!/usr/bin/env python3
"""Tempo até o primeiro desenho de atividade com processo frio, sem apagar dados."""
import argparse
import json
import re
import subprocess
import time
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("serial")
parser.add_argument("identity")
parser.add_argument("model")
parser.add_argument("dest", type=Path)
parser.add_argument("--rounds", type=int, default=5)
args = parser.parse_args()
identity = [args.serial, args.identity, args.model]
tools = Path(__file__).resolve().parent
subprocess.run([tools / "verify-device.sh", *identity], check=True)
adb = ["adb", "-s", args.serial, "shell"]
base = "io.github.margantcovka.tvlauncher"
names = {
    "official": base + ".projectos/" + base + ".MainActivity",
    "cinema": base + ".projectos.cinema/" + base + ".MainActivity",
    "stock": "com.master.t972/.MainActivity",
}
home = subprocess.check_output(adb + ["cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME"], text=True)
if names["official"] not in home:
    parser.error("O HOME não corresponde à versão oficial.")
args.dest.mkdir(parents=True, exist_ok=False)
rows = []
order = list(names)
try:
    for i in range(args.rounds):
        for name in order:
            info = subprocess.check_output(adb + ["am", "start", "-W", "-S", "-n", names[name]], text=True, timeout=35)
            if "Status: ok" not in info or "LaunchState: COLD" not in info:
                raise RuntimeError("Abertura sem confirmação de processo frio em " + name)
            time.sleep(5)
            front = subprocess.check_output(adb + ["dumpsys activity activities | grep topResumedActivity"], text=True)
            if names[name] not in front:
                raise RuntimeError("Atividade inesperada em " + name)
            row = dict(run=i + 1, app=name, total_ms=int(re.search(r"TotalTime: (\d+)", info)[1]))
            rows.append(row)
            print(row, flush=True)
            (args.dest / "startup.json").write_text(json.dumps(rows, indent=2))
        order = order[1:] + order[:1]
finally:
    subprocess.run([tools / "return-to-stable.sh", *identity], check=True)
