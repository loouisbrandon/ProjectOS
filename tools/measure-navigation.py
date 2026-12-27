"""PJ-07 • navegação real. Salve apenas em diretório privado."""
import argparse
import csv
import json
import re
import statistics
import subprocess
import time
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("serial")
parser.add_argument("identity")
parser.add_argument("model")
parser.add_argument("device_app", choices=["stock", "official", "cinema"])
parser.add_argument("dest", type=Path)
parser.add_argument("--rounds", type=int, default=5)
args = parser.parse_args()
subprocess.run(["tools/verify-device.sh", args.serial, args.identity, args.model], check=True)
base = "io.github.margantcovka.tvlauncher"
pkg = {"stock": "com.master.t972", "official": base+".projectos", "cinema": base+".projectos.cinema"}[args.device_app]
activity = pkg + "/" + ("" if args.device_app == "stock" else base) + ".MainActivity"
args.dest.mkdir(parents=True, exist_ok=False)
adb = ["adb", "-s", args.serial]
keys = "RIGHT RIGHT RIGHT LEFT LEFT LEFT DOWN UP RIGHT RIGHT RIGHT LEFT LEFT LEFT DOWN UP"

def shell(cmd):
    return subprocess.check_output(adb + ["shell", cmd], text=True, timeout=40).strip()

def check_focus():
    focus = shell("dumpsys activity activities | grep topResumedActivity")
    if activity not in focus:
        raise RuntimeError(f"Foco fora do alvo {activity}")

def capture(name):
    shot = subprocess.check_output(adb + ["exec-out", "screencap", "-p"], timeout=12)
    (args.dest / (name+".png")).write_bytes(shot)

def reset_position():
    # O launcher de fábrica tem quatro itens na primeira fila e pode mudar de coluna.
    shell("for k in LEFT LEFT LEFT LEFT; do input keyevent DPAD_$k; sleep .16; done")
    # LEFT a partir do primeiro app de fábrica salta para a faixa inferior.
    if args.device_app == "stock":
        shell("input keyevent DPAD_UP")
    time.sleep(.7)
    time.sleep(1)

def nav():
    shell(f"for k in {keys}; do input keyevent DPAD_$k; sleep .25; done")

def stats(gfx):
    result = {}
    for key, name in [("frames", "Total frames rendered"), ("janky", "Janky frames"),
                      ("p50", "50th percentile"), ("p90", "90th percentile"), ("p95", "95th percentile")]:
        result[key] = int(re.search(name+r": (\d+)", gfx)[1])
    events = {}
    for block in gfx.split("---PROFILEDATA---")[1::2]:
        for row in csv.DictReader(block.strip().splitlines()):
            if row["Flags"] != "0":
                continue
            event = int(row.get("InputEventId", 0))
            delta = int(row.get("DisplayPresentTime",0)) - int(row["HandleInputStart"])
            if event not in (0, -1, 2147483647) and 0 < delta < 10**9:
                events.setdefault(event, delta/1e6)
    result["input_ms"] = round(statistics.median(events.values()), 1) if events else None
    result["events"] = len(events)
    return result

def sample():
    pid = shell("pidof "+pkg).split()[0]
    data = shell(f"cat /proc/{pid}/stat; cat /proc/uptime; sleep 2; cat /proc/{pid}/stat; cat /proc/uptime")
    before,t0,after,t1 = data.splitlines()
    def ticks(line):
        return sum(map(int,line.rsplit(")",1)[1].split()[11:13]))
    cpu = (ticks(after)-ticks(before))*100 / (int(shell("getconf CLK_TCK"))*(float(t1.split()[0])-float(t0.split()[0])))
    memory = shell("dumpsys meminfo "+pkg)
    free = dict(re.findall(r'(\w+):\s+(\d+) kB',shell("cat /proc/meminfo")))
    temp = shell("cat /sys/class/thermal/thermal_zone0/temp 2>/dev/null || true")
    return dict(pss_kb=int(re.search(r"TOTAL PSS:\s+(\d+)",memory)[1]),cpu=round(cpu,2),
                ram_kb=int(free["MemAvailable"]),swap_kb=int(free["SwapTotal"])-int(free["SwapFree"]),
                temp_c=int(temp)/1000 if temp.isdigit() else None)

start = shell("am start -W -S -n "+activity)
(args.dest/"start.txt").write_text(start)
print(start, flush=True)
time.sleep(6)
check_focus()
capture("start")
nav()
time.sleep(1)
check_focus()
reset_position()
capture("warm")
results = []
for n in range(1, args.rounds+1):
    if n > 1:
        reset_position()
    check_focus()
    capture(f"position-{n}")
    time.sleep(.5)
    shell(f"dumpsys gfxinfo {pkg} reset")
    nav()
    time.sleep(.8)
    check_focus()
    frames = shell(f"dumpsys gfxinfo {pkg} framestats")
    (args.dest/f"{n}.txt").write_text(frames)
    time.sleep(1.5)
    row = dict(run=n,**stats(frames),**sample())
    results.append(row)
    print(row,flush=True)
    (args.dest/"results.json").write_text(json.dumps(results,indent=2))
capture("end")
(args.dest/"top.txt").write_text(shell(f"top -b -n 2 -d 1 -p $(pidof {pkg})"))
