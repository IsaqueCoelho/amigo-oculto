"""Scratch de QA (TASK-020): dirige o emulador por adb. Nao e codigo de produto.

Uso: python -I ui.py <cmd> [args]
  dump                 lista nos com texto/desc e limites
  tap <texto>          toca o 1o no cujo texto ou content-desc contem <texto> (ignora caixa)
  tapx <texto>         idem, mas exige igualdade exata
  xy <x> <y>           toca coordenada
  text <s>             digita (input text)
  shot <nome>          screencap em docs/qa/W2/<nome>.png
  eshot <nome>         screenshot via console do emulador (ve tela SECURE)
  has <texto>          imprime YES/NO se o texto aparece na tela
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

ADB = os.path.expandvars(r"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe")
SER = "emulator-5554"
OUT = os.path.dirname(os.path.abspath(__file__))


def adb(*a, raw=False):
    r = subprocess.run([ADB, "-s", SER, *a], capture_output=True)
    return r.stdout if raw else r.stdout.decode("utf-8", "replace")


def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
    x = adb("exec-out", "cat", "/sdcard/u.xml", raw=True).decode("utf-8", "replace")
    return ET.fromstring(x[x.index("<"):])


def nodes():
    out = []
    for n in dump().iter("node"):
        t = n.get("text") or ""
        d = n.get("content-desc") or ""
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds"))
        b = tuple(map(int, m.groups()))
        out.append((t, d, b, n.get("clickable"), n.get("enabled"), n.get("class"), n.get("focused")))
    return out


def center(b):
    return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)


def find(s, exact=False):
    s = s.lower()
    for t, d, b, *_ in nodes():
        for v in (t, d):
            if v and ((v.lower() == s) if exact else (s in v.lower())):
                return b
    return None


def main():
    c = sys.argv[1]
    if c == "dump":
        for t, d, b, cl, en, cls, fo in nodes():
            if t or d or cl == "true":
                print(f"{b} t={t!r} d={d!r} click={cl} en={en} foc={fo} {cls.split('.')[-1]}")
    elif c in ("tap", "tapx"):
        b = find(sys.argv[2], c == "tapx")
        if not b:
            print("NOT FOUND", sys.argv[2])
            sys.exit(1)
        x, y = center(b)
        adb("shell", "input", "tap", str(x), str(y))
        print("tap", x, y)
    elif c == "xy":
        adb("shell", "input", "tap", sys.argv[2], sys.argv[3])
    elif c == "text":
        adb("shell", "input", "text", sys.argv[2])
    elif c == "shot":
        data = adb("exec-out", "screencap", "-p", raw=True)
        p = os.path.join(OUT, sys.argv[2] + ".png")
        open(p, "wb").write(data)
        print(p, len(data))
    elif c == "eshot":
        # screenshot pelo console do emulador: enxerga tambem janelas FLAG_SECURE (so p/ o QA olhar)
        import glob, shutil, tempfile
        d = tempfile.mkdtemp()
        subprocess.run([ADB, "-s", SER, "emu", "screenrecord", "screenshot", d], capture_output=True)
        f = glob.glob(os.path.join(d, "*.png"))[0]
        dst = os.path.join(OUT, sys.argv[2] + ".png")
        shutil.move(f, dst)
        print(dst)
    elif c == "has":
        print("YES" if find(sys.argv[2]) else "NO")


main()
