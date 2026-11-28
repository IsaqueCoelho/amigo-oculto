"""Cronometra Rever: toque na linha -> campo -> 4 digitos -> nome na tela. Scratch de QA."""
import subprocess, sys, time, os
ADB = os.path.expandvars(r"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe")
def sh(*a): return subprocess.run([ADB,"-s","emulator-5554",*a],capture_output=True).stdout.decode("utf-8","replace")
def texts():
    sh("shell","uiautomator","dump","/sdcard/u.xml")
    return sh("exec-out","cat","/sdcard/u.xml")
t0=time.time()
sh("shell","input","tap","540","1317")
time.sleep(1.2)
sh("shell","input","text",sys.argv[1])
t1=time.time()
while time.time()-t0<40:
    x=texts()
    if "Você tirou" in x or "Falt" in x or "Muitas" in x:
        print("tap->resultado %.1f s ; digitos->resultado %.1f s (polling 2,2 s/dump)"%(time.time()-t0,time.time()-t1)); break
