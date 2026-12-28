#!/usr/bin/env python3
"""Aproximação supervisionada no Gourmet. Sem --apply, só consulta."""
from pathlib import Path
import argparse
import json
import os
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[2]
CONFIG = ROOT / ".local/projector-gourmet/focus/device.json"
COMPONENT = "io.github.margantcovka.tvlauncher.projectos.focus/.TargetActivity"
SYS = "/sys/devices/platform/motor0/"
# O par de 85 ms deslocou 42 e 36 unidades. Um pulso curto chegou a deslocar 30.
# Não perseguir diferenças pequenas, não fazer busca de limites e não inverter.
MIN_DISTANCE = 42
MAX_DISTANCE = 120
MAX_TAPS = 2


class Stop(Exception):
    pass


class Projector:
    def __init__(self, config):
        self.config = config
        self.adb = [os.environ.get("ADB", "adb"), "-s", config["serial"], "shell"]
        self.reference = config.get("reference")
        if (type(self.reference) is not int or self.reference < MAX_DISTANCE or
                config["model"] != "t950s_be311" or not config.get("boot") or not config.get("build")):
            raise Stop("Referência, aparelho ou firmware sem validação.")

    def read(self, command):
        return subprocess.check_output(self.adb + [command], text=True, timeout=10).strip()

    def position(self):
        fields = self.read(
            "getprop ro.boot.serialno; getprop ro.product.model; getprop ro.build.display.id; "
            "getprop persist.cus.motor.current.step; "
            f"cat {SYS}motor_step {SYS}motor_limiter {SYS}motor_limiter1; "
            "dumpsys activity activities | grep topResumedActivity"
        ).splitlines()
        if len(fields) != 8 or fields[:3] != [self.config[x] for x in ("boot","model","build")]:
            raise Stop("Não foi possível confirmar identidade, firmware e telemetria.")
        if not fields[3].isdecimal() or fields[3] != fields[4] or fields[5:7] != ["1","1"]:
            raise Stop("Contadores divergentes ou limitadores diferentes da referência.")
        if " u0 " not in fields[7] or fields[7].split(" u0 ", 1)[1].split("}", 1)[0].split(" ", 1)[0] != COMPONENT:
            raise Stop("Abra ProjectOS Foco e deixe o alvo visível.")
        return int(fields[4])

    def stable(self):
        first = self.position()
        time.sleep(.42)
        if self.position() != first:
            raise Stop("A lente ainda está se movendo. Nenhum novo comando enviado.")
        return first

    def pulse(self, direction, expected):
        if self.position() != expected:
            raise Stop("Posição mudou antes do comando.")
        # O aplicativo consome o modificador inerte do comando de duração do Android 13.
        key = "MOTOR_FF" if direction > 0 else "MOTOR_FR"
        self.read("input dpad keycombination -t 85 KEYCODE_" + key + " KEYCODE_SHIFT_LEFT")
        time.sleep(1.25)
        return self.stable()


def approach(device, apply=False, confirm=input):
    current = device.stable()
    target = device.reference
    delta = target - current
    print(f"Posição atual {current}  ·  referência local {target}  ·  diferença {abs(delta)}")
    if abs(delta) < MIN_DISTANCE:
        print("Posição dentro da margem de proteção. A lente não será movida.")
        return current
    if abs(delta) > MAX_DISTANCE:
        raise Stop("Diferença acima do limite. Use o controle com o mapa visível.")
    if not apply:
        print("Somente leitura. Nenhuma tecla enviada.")
        return current
    print("O retorno é aproximado. Confira a parede e mantenha o controle em repouso.")
    if confirm("Digite AJUSTAR para autorizar até dois toques, ou Enter para sair. ").strip() != "AJUSTAR":
        return current
    direction = 1 if delta > 0 else -1
    for _ in range(MAX_TAPS):
        if (target - current) * direction < MIN_DISTANCE:
            break
        measured = device.pulse(direction, current)
        print(f"Contador após toque {measured}")
        moved = (measured - current) * direction
        if moved <= 0 or moved > 55 or abs(target - measured) >= abs(target - current):
            raise Stop("Resposta inesperada. Confira a projeção e faça o ajuste fino pelo controle.")
        current = measured
    print(f"Parada em {current}. Diferença restante {abs(target-current)}. Confira a parede.")
    return current


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true", help="oferece confirmação para uma aproximação")
    args = parser.parse_args()
    try:
        if not CONFIG.is_file():
            raise Stop("Sem o perfil privado deste Gourmet. Nenhum movimento.")
        approach(Projector(json.loads(CONFIG.read_text())), args.apply)
    except (KeyError, ValueError, OSError, Stop, EOFError, subprocess.SubprocessError) as exc:
        sys.exit("Interrompido. " + str(exc))
