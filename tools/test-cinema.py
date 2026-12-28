#!/usr/bin/env python3
"""Teste de navegação por D-pad para o APK .cinema em PT-BR, com retorno ao HOME oficial."""

import argparse
import os
from pathlib import Path
import subprocess
import sys
import time
import xml.etree.ElementTree as ET


TOOLS = Path(__file__).resolve().parent
PACKAGE = "io.github.margantcovka.tvlauncher.projectos"
ACTIVITY = "io.github.margantcovka.tvlauncher.MainActivity"
STABLE = PACKAGE + "/" + ACTIVITY
CINEMA = PACKAGE + ".cinema"
COMPONENT = CINEMA + "/" + ACTIVITY
MAIN = ("-a", "android.intent.action.MAIN", "-c", "android.intent.category.HOME")


def require(condition, message):
    if not condition:
        raise RuntimeError(message)


def labels(node):
    return {
        label.strip()
        for child in node.iter("node")
        for field in ("text", "content-desc")
        for label in child.get(field, "").splitlines()
        if label.strip()
    }


def focused(root):
    nodes = [node for node in root.iter("node") if node.get("focused") == "true"]
    require(len(nodes) == 1, "O foco da Cinema não foi identificado de forma única.")
    return nodes[0]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    parser.add_argument("identidade_boot")
    parser.add_argument("modelo")
    parser.add_argument("destino", type=Path, help="diretório novo para as capturas privadas")
    args = parser.parse_args()
    identity = (args.serial, args.identidade_boot, args.modelo)
    adb = (os.environ.get("ADB", "adb"), "-s", args.serial)
    os.umask(0o077)
    destination = args.destino.resolve()
    if TOOLS.parent in destination.parents and TOOLS.parent / ".local" not in destination.parents:
        parser.error("No repositório, grave evidências em .local/.")

    def shell(*command):
        return subprocess.check_output([*adb, "shell", *command], text=True, timeout=30).strip()

    def check_foreground():
        tasks = shell("dumpsys", "activity", "activities")
        require(any("topResumedActivity=" in line and COMPONENT in line for line in tasks.splitlines()),
                "A Cinema saiu do primeiro plano. Teste interrompido.")

    def press(key, long=False):
        check_foreground()
        options = ["--longpress"] if long else []
        shell("input", "keyevent", *options, key)
        time.sleep(0.4)

    def capture(name, *expected, focus=None):
        check_foreground()
        png = subprocess.check_output([*adb, "exec-out", "screencap", "-p"], timeout=20)
        require(png.startswith(b"\x89PNG\r\n\x1a\n") and png.endswith(b"IEND\xae\x42\x60\x82"),
                "Captura PNG inválida.")
        (destination / (name + ".png")).write_bytes(png)
        # O XML pode conter informação local. Só as capturas ficam no diretório privado.
        raw = shell("-tt", "uiautomator", "dump", "/dev/tty")
        start = raw.find("<hierarchy")
        end = raw.find("</hierarchy>", start)
        require(start >= 0 and end > start, f"{name}: UIAutomator indisponível. Validação inconclusiva.")
        root = ET.fromstring(raw[start:end + len("</hierarchy>")])
        require(any(node.get("package") == CINEMA for node in root.iter("node")),
                f"{name}: hierarquia alheia à Cinema.")
        missing = set(expected) - labels(root)
        require(not missing, f"{name}: rótulos ausentes {sorted(missing)}.")
        if focus:
            require(focus in labels(focused(root)), f"{name}: foco esperado em {focus!r}.")
        print(f"OK {name}", flush=True)
        return root

    def run():
        launch = shell("am", "start", "-W", "-S", "-n", COMPONENT)
        require("Status: ok" in launch, "O Android não confirmou a abertura da Cinema.")
        time.sleep(3)
        home = capture("01-home", "ProjectOS", "cineminha pai fideliza", "Configurações")
        initial = focused(home)
        require(initial.get("long-clickable") == "true", "Foco inicial fora de um cartão.")
        press("DPAD_RIGHT")
        other = focused(capture("02-direita", "ProjectOS"))
        require(other.get("bounds") != initial.get("bounds"), "O D-pad não moveu o foco.")
        press("DPAD_LEFT")
        restored = focused(capture("03-esquerda", "ProjectOS"))
        require(labels(restored) == labels(initial) and restored.get("long-clickable") == "true",
                "O foco não voltou ao cartão inicial.")
        press("DPAD_CENTER", long=True)
        capture("04-opcoes", "Mover", "Cancelar", focus="Mover")
        press("BACK")
        press("MENU")
        capture("05-controle", "Controle rápido", "Perfil", "Aparência", "Configurações")
        press("BACK")
        home = capture("06-voltar", "ProjectOS")
        require("Perfil" not in labels(home) and labels(focused(home)) == labels(initial),
                "Voltar não fechou a central com foco no cartão original.")
        press("DPAD_UP")
        capture("07-atalho", focus="Configurações")
        press("DPAD_CENTER")
        capture("08-ajustes", "Configurações", "Projeção", "Aparência", focus="Projeção")
        for _ in range(8):
            press("DPAD_DOWN")
        capture("09-sistema", "Manutenção e diagnóstico", focus="Sistema")
        press("DPAD_RIGHT")
        capture("10-diagnostico", focus="Manutenção e diagnóstico")
        press("DPAD_CENTER")
        time.sleep(1)
        capture("11-manutencao", "Manutenção", "Dispositivo e CPU", "Hardware", "Android / ABI")
        press("BACK")
        capture("12-retorno", "Configurações", "Projeção", "Aparência")

    subprocess.run([str(TOOLS / "verify-device.sh"), *identity], check=True)
    resolved = shell("cmd", "package", "resolve-activity", "--brief", *MAIN)
    require(resolved.endswith("\n" + STABLE) or resolved == STABLE, "HOME oficial ausente.")
    candidates = shell("cmd", "package", "query-activities", "--brief", *MAIN)
    require(STABLE in candidates and CINEMA + "/" not in candidates,
            "Lista de candidatos HOME incompatível com o teste.")
    require(shell("pm", "path", CINEMA).startswith("package:"), "Instale o APK .cinema.")
    destination.mkdir(parents=True, mode=0o700, exist_ok=False)
    try:
        run()
    finally:
        subprocess.run([str(TOOLS / "return-to-stable.sh"), *identity], check=True)
    print("Teste concluído. Capturas privadas em", destination)


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, subprocess.SubprocessError, OSError, ET.ParseError) as error:
        sys.exit(f"Falha no teste Cinema: {error}")
