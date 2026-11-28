import subprocess, sys, time, re, os
sys.path.insert(0, r"C:\Users\Isaque\Projects\amigo-b\docs\qa\W2")
import ui
pin = sys.argv[1]
ui.adb("shell","input","text",pin[:-1]); time.sleep(0.5)
t0=time.time(); ui.adb("shell","input","text",pin[-1])
while time.time()-t0<30:
    ns=[n[0] or n[1] for n in ui.nodes()]
    if any(("Você tirou" in x) or ("Faltam" in x) or ("Muitas" in x) for x in ns):
        print("resultado apos %.1f s" % (time.time()-t0)); print([x for x in ns if x][:8]); break
else: print("timeout")
