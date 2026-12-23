"""The release build, as people get it, on a running phone: it opens, fetches its speech files, listens, floats over other apps, and saves a video. python3 tools/smoke.py <signed apk> [processor kind] [no-camera]"""
import re, subprocess, sys, time
A = "cc.yapcam.yapscroll"
def adb(*a): return subprocess.run(["adb", *a], capture_output=True, text=True).stdout
def sh(c): return adb("shell", c)
def screen():
    for _ in range(6):
        sh("rm -f /sdcard/w.xml; uiautomator dump /sdcard/w.xml"); x = sh("cat /sdcard/w.xml")
        if "<hierarchy" in x: return x
        time.sleep(1)
    raise SystemExit("the screen could not be read")
def node(tag):
    m = re.search(r'<node [^>]*resource-id="%s"[^>]*>' % tag, screen())
    return m and m.group(0)
def tap(tag):
    n = node(tag)
    if not n:
        # What lay there instead, so a failure says whether it was the app or the phone.
        x = screen(); print("on screen:", sorted(set(re.findall(r'package="([^"]+)"', x))), [w for w in re.findall(r' text="([^"]+)"', x)][:20], sh("dumpsys activity activities | grep -m1 ResumedActivity").strip()); print(adb("logcat", "-d", "-s", "AndroidRuntime:E", "ActivityManager:E", "YapScroll:E")[-1500:])
        raise SystemExit(f"no {tag} on screen")
    x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups()); sh(f"input tap {(x1+x2)//2} {(y1+y2)//2}")
def said():
    n = node("said"); return n and re.search(r'text="([^"]*)"', n).group(1)
print(adb("install", "-r", *(["--abi", sys.argv[2]] if len(sys.argv) > 2 else []), sys.argv[1]).strip())
for p in ("CAMERA", "RECORD_AUDIO"): sh(f"pm grant {A} android.permission.{p}")
sh(f"am start -W -n {A}/.MainActivity"); t = time.time()
def fetching(): s = said(); return bool(s and "Fetching" in s)
while not fetching() and time.time() - t < 20: time.sleep(1)
while fetching() and time.time() - t < 150: time.sleep(2)
print("files after", round(time.time() - t), "s"); tap("read"); t = time.time(); s = None
while time.time() - t < 90 and not (s and "Listening" in s): s = said()
print("after play:", s, round(time.time() - t), "s"); ok = bool(s and "Listening" in s)
tap("read"); time.sleep(2)
# The window over other apps: there on the home screen, gone in the app.
def floats(): return "YapScroll script" in sh("dumpsys window windows")
sh(f"appops set {A} SYSTEM_ALERT_WINDOW allow"); tap("float"); time.sleep(4); there = floats()
sh(f"am start -W -n {A}/.MainActivity"); time.sleep(3); back = floats()
print("floats over the home screen:", there, "- in the app:", back); ok &= there and not back
if "no-camera" not in sys.argv:
    tap("record"); time.sleep(14); tap("record"); time.sleep(4)
    files = sh("ls -l /sdcard/Movies/YapScroll"); print(files); ok &= ".mp4" in files
crash = adb("logcat", "-d", "-s", "AndroidRuntime:E", "YapScroll:E"); print(crash[-1500:]); ok &= "FATAL" not in crash
print("RELEASE BUILD WORKS" if ok else "RELEASE BUILD FAILS"); sys.exit(0 if ok else 1)
