#!/usr/bin/env python3
"""Builds Sonet, installs it on the emulator and opens it, or runs a test there.

  scripts/device.py                 build, install and open
  scripts/device.py test.py         build and install, then run test.py
  scripts/device.py --no-build ...  with the last build

Uses the emulator named Big_phone (or $SONET_AVD) if it's running, and else starts it. It's left
running. If someone else is using it, this waits until they haven't touched it for 20 seconds.

test.py can use the functions below, such as tap("About") and shot("about"). Screenshots go to
build/device. Sonet's settings are put back afterwards if the test changed them, and so is its
language, unless the test calls reset(): then Sonet stays as the test leaves it. See CLAUDE.md.
What runs inside "with without_animations():" is as for someone who has turned them off in Android.

The tests to run before a release are in scripts/release_tests.py.
"""
import contextlib
import io
import json
import os
import pathlib
import re
import subprocess
import sys
import tarfile
import time
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "build/device"
APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
APP = "com.lateralnord.sonetlauncher"
AVD = os.environ.get("SONET_AVD", "Big_phone")
SDK = pathlib.Path(os.environ.get("ANDROID_HOME", pathlib.Path.home() / "Library/Android/sdk"))
ADB = str(SDK / "platform-tools/adb")
STUDIO_JAVA = "/Applications/Android Studio.app/Contents/jbr/Contents/Home"
# See ScreenReader.java. On the emulator, and what it's built from here.
READER = "/data/local/tmp/sonet_reader"
READER_SOURCE = pathlib.Path(__file__).resolve().parent / "ScreenReader.java"
# Nothing on the screen may have changed for this long when it's read. Compose tells what changed at
# most every 0.1 seconds.
QUIET_SECONDS = 0.25
# When this last touched the emulator, in its own uptime: that's not someone else using it.
TOUCHED = OUT / "touched"
IDLE_SECONDS = 20
WAIT_SECONDS = 180
# How long Android's own animations take, as in its developer options. "Remove animations" in its
# accessibility settings sets them all to 0. Sonet's follow the first.
ANIMATION_SCALES = ("animator_duration_scale", "transition_animation_scale", "window_animation_scale")
# What they were before [without_animations], until they're put back.
SCALES_BACKUP = OUT / f"animations-{AVD}.bak"
# Enough for Sonet to show what changed, when nothing moves. Reading the screen waits for more by itself.
STILL_SECONDS = 0.12

device = None
was_reset = False
animated = True
reader = None


def adb(*args):
    """The output, as bytes."""
    return subprocess.run([ADB, "-s", device, *args], capture_output=True, stdin=subprocess.DEVNULL).stdout


def sh(command):
    return adb("shell", command).decode(errors="replace").strip()


def find_device():
    listed = subprocess.run([ADB, "devices"], capture_output=True, text=True).stdout
    for name in re.findall(r"^(emulator-\d+)\s+device", listed, re.M):
        avd = subprocess.run([ADB, "-s", name, "emu", "avd", "name"], capture_output=True, text=True).stdout.split()
        if avd and avd[0] == AVD:
            return name
    return None


def connect():
    global device
    device = find_device()
    if device is None:
        print(f"starting {AVD}")
        subprocess.Popen([str(SDK / "emulator/emulator"), "-avd", AVD], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
        for _ in range(60):
            time.sleep(2)
            device = find_device()
            if device and sh("getprop sys.boot_completed") == "1":
                break
        else:
            sys.exit(f"error: {AVD} didn't start")
        time.sleep(5)


def last_touch():
    """When the emulator was last touched, and the time now, in seconds of its uptime."""
    found = re.search(r" lastUserActivityTime=(\d+) \((\d+) ms ago", sh("dumpsys power"))
    if not found:
        return 0, float("inf")
    at, ago = int(found[1]) / 1000, int(found[2]) / 1000
    return at, at + ago


def wait_until_free():
    for waited in range(WAIT_SECONDS):
        at, now = last_touch()
        ours = float(TOUCHED.read_text()) if TOUCHED.exists() else 0
        # A restart sets the uptime back: then what was saved says nothing.
        if now - at > IDLE_SECONDS or (ours <= now and at <= ours):
            return
        if waited == 0:
            print("someone is using the emulator: waiting")
        time.sleep(1)
    sys.exit("error: the emulator is in use; nothing was changed")


def java_home():
    """Whatever is set, or else Android Studio's own."""
    return os.environ.get("JAVA_HOME") or (STUDIO_JAVA if os.path.isdir(STUDIO_JAVA) else None)


def newest(folder):
    """The path of the highest version in this [folder] of the Android SDK."""
    return max((SDK / folder).iterdir(), key=lambda path: [int(part) for part in re.findall(r"\d+", path.name)])


def build_reader():
    """What runs on the emulator. Only built again when it has changed."""
    built = OUT / "reader"
    dex = built / "classes.dex"
    if dex.exists() and dex.stat().st_mtime > READER_SOURCE.stat().st_mtime:
        return dex
    built.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ)
    if java_home():
        env["JAVA_HOME"] = java_home()
        env["PATH"] = f"{java_home()}/bin:{env['PATH']}"
    android = newest("platforms") / "android.jar"
    for command in (
        ["javac", "-nowarn", "--release", "11", "-cp", android, "-d", built, READER_SOURCE],
        [newest("build-tools") / "d8", "--lib", android, "--min-api", "33", "--output", built, built / "ScreenReader.class"],
    ):
        done = subprocess.run(command, env=env, capture_output=True, text=True)
        if done.returncode:
            sys.exit(f"error: couldn't build {READER_SOURCE.name}: {done.stdout}{done.stderr}")
    return dex


def start_reader():
    global reader
    stop_reader()
    adb("push", str(build_reader()), f"{READER}.dex")
    reader = subprocess.Popen(
        [ADB, "-s", device, "shell", f"CLASSPATH=/system/framework/uiautomator.jar:{READER}.dex exec app_process /system/bin ScreenReader {READER}.xml 2>/dev/null"],
        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
    )


def stop_reader():
    global reader
    if reader:
        # It ends by itself then.
        with contextlib.suppress(OSError):
            reader.stdin.close()
        try:
            reader.wait(5)
        except subprocess.TimeoutExpired:
            reader.kill()
    reader = None


def read_screen():
    """What's on the screen, as "uiautomator dump" gives it, once nothing moves."""
    for _ in range(10):
        if reader is None or reader.poll() is not None:
            start_reader()
        try:
            reader.stdin.write(f"{int(QUIET_SECONDS * 1000)}\n".encode())
            reader.stdin.flush()
            length = int(reader.stdout.readline())
            if length:
                return ET.fromstring(reader.stdout.read(length))
        except (OSError, ValueError, ET.ParseError):
            # It ended, such as when something else reads the screen: Android only lets one at a time.
            stop_reader()
            time.sleep(0.4)
        time.sleep(0.1)
    raise RuntimeError("couldn't read the screen")


def settings():
    """Sonet's own files with settings, by name."""
    for last in (False, False, True):
        packed = adb("exec-out", "run-as", APP, "tar", "c", "shared_prefs")
        try:
            with tarfile.open(fileobj=io.BytesIO(packed)) as files:
                return {f.name: files.extractfile(f).read() for f in files if f.isfile()}
        except tarfile.ReadError:
            # Sonet was saving one of them just then.
            if last:
                raise
            time.sleep(0.2)


def write_settings(files):
    """All at once, and each file in one step, so none is ever half written."""
    if not files:
        return
    packed = io.BytesIO()
    with tarfile.open(fileobj=packed, mode="w") as new:
        for name, body in files.items():
            entry = tarfile.TarInfo(f"{name}.new")
            entry.size = len(body)
            entry.mode = 0o660
            new.addfile(entry, io.BytesIO(body))
    renames = " && ".join(f"mv {name}.new {name}" for name in files)
    subprocess.run([ADB, "-s", device, "shell", f"run-as {APP} sh -c 'mkdir -p shared_prefs && tar x && {renames}'"], input=packed.getvalue())


def put_back(before):
    """Only then a restart: Sonet would overwrite them while it runs."""
    now = settings()
    changed = [name for name in before if now.get(name) != before[name]]
    write_settings({name: before[name] for name in changed})
    if changed:
        sh(f"am force-stop {APP}")
    if any(settings().get(name) != before[name] for name in before):
        sys.exit(f"error: couldn't put back Sonet's settings: they're in {OUT}/settings.bak")
    print("put back: " + ", ".join(changed) if changed else "settings unchanged")


def write_scales(scales):
    # "null" is one that was never set.
    sh("; ".join(f"settings delete global {name}" if value == "null" else f"settings put global {name} {value}" for name, value in scales.items()))


def put_back_animations():
    """Also after a run that was stopped half way."""
    global animated
    if SCALES_BACKUP.exists():
        write_scales(json.loads(SCALES_BACKUP.read_text()))
        SCALES_BACKUP.unlink()
    animated = True


@contextlib.contextmanager
def without_animations():
    """Turns off animations in all of Android meanwhile, and shortens the waits for them: see [settle]."""
    global animated
    SCALES_BACKUP.write_text(json.dumps({name: sh(f"settings get global {name}") for name in ANIMATION_SCALES}))
    try:
        write_scales(dict.fromkeys(ANIMATION_SCALES, 0))
        animated = False
        yield
    finally:
        put_back_animations()


# For tests.


def settle(seconds):
    """Waits for an animation that takes less than [seconds], or hardly at all without animations. For
    anything else that takes time, such as another app opening, use time.sleep."""
    time.sleep(seconds if animated else min(seconds, STILL_SECONDS))


def wait_until_open(seconds=5):
    """Until Sonet shows something that can be tapped, such as its apps."""
    end = time.time() + seconds
    while time.time() < end:
        if any(n.get("package") == APP and n.get("clickable") == "true" for n in read_screen().iter("node")):
            return
        time.sleep(0.1)


def open_app():
    sh(f"am start -W -n {APP}/.MainActivity")
    wait_until_open()


def open_preferences():
    # From the home screen Android itself would show. The one from open_app can be a second one, if Sonet
    # wasn't running: it would open the sheet, only to be replaced by the real one, without it.
    sh(f"am start -a android.intent.action.MAIN -c android.intent.category.HOME -p {APP}")
    time.sleep(1)
    sh(f"am start -n {APP}/.PreferencesActivity")
    time.sleep(2)


def restart():
    sh(f"am force-stop {APP}")
    open_app()


def reset(tag=""):
    """Clears all of Sonet's data and opens it as if new, with its welcome, in the language [tag]."""
    global was_reset
    was_reset = True
    cleared = sh(f"pm clear {APP}")
    if cleared != "Success":
        raise RuntimeError(f"couldn't clear Sonet's data: {cleared}")
    language(tag)
    restart()


def nodes():
    """What's on the screen: the text or description of each element, and its left, top, right and bottom."""
    return [
        (n.get("content-desc") or n.get("text"), [int(x) for x in re.findall(r"\d+", n.get("bounds"))])
        for n in read_screen().iter("node")
        if n.get("content-desc") or n.get("text")
    ]


def names():
    return [name for name, _ in nodes()]


def find(name):
    """The middle of the first element called [name]."""
    for found, (left, top, right, bottom) in nodes():
        if found == name:
            return (left + right) // 2, (top + bottom) // 2
    raise LookupError(f"{name!r} isn't on the screen")


def tap(name):
    x, y = find(name)
    sh(f"input tap {x} {y}")
    settle(0.8)


def long_press(x, y, seconds=0.8):
    sh(f"input swipe {x} {y} {x} {y} {int(seconds * 1000)}")
    settle(1)


def swipe(x1, y1, x2, y2, seconds=0.3):
    sh(f"input swipe {x1} {y1} {x2} {y2} {int(seconds * 1000)}")
    settle(0.8)


def back():
    sh("input keyevent BACK")
    settle(0.8)


def language(tag):
    """Of Sonet alone, such as "fi". Empty for the phone's own."""
    if f"[{tag}]" in sh(f"cmd locale get-app-locales {APP}"):
        return
    sh(f"cmd locale set-app-locales {APP} --locales '{tag}'")
    time.sleep(0.3)


def text(name, folder="values"):
    """Sonet's own text called [name], in the language of [folder], such as "values-fi"."""
    strings = ET.parse(ROOT / "app/src/main/res" / folder / "strings.xml").getroot()
    for item in strings.iter("string"):
        if item.get("name") == name:
            return "".join(item.itertext()).replace("\\'", "'")
    raise LookupError(f"no text {name!r} in {folder}")


def shot(name):
    path = OUT / f"{name}.png"
    path.write_bytes(adb("exec-out", "screencap", "-p"))
    print(path)


def build_app(folder=ROOT):
    """Builds the project in [folder], in debug."""
    env = {"ANDROID_HOME": str(SDK), **os.environ}
    if java_home():
        env["JAVA_HOME"] = java_home()
    if subprocess.run(["./gradlew", "-q", ":app:assembleDebug"], cwd=folder, env=env).returncode:
        sys.exit("error: it doesn't build")


def install(apk=APK):
    # -d, as an older version may be installed over a newer one, to test updating.
    installed = adb("install", "-r", "-t", "-d", str(apk)).decode().strip()
    if not installed.endswith("Success"):
        sys.exit(f"error: couldn't install it: {installed}")


def prepare(build):
    """Builds it, finds or starts the emulator and installs it there, once nobody else uses it."""
    if build:
        build_app()
    OUT.mkdir(parents=True, exist_ok=True)
    connect()
    wait_until_free()
    put_back_animations()
    install()


@contextlib.contextmanager
def restoring():
    """Puts Sonet's settings and language back afterwards, unless it was reset, and tells if it crashed."""
    before = settings()
    # In case this is stopped half way.
    OUT.joinpath("settings.bak").write_text(repr(before))
    before_language = re.search(r"are \[(.*)\]", sh(f"cmd locale get-app-locales {APP}"))
    sh("logcat -b crash -c")
    try:
        yield
    finally:
        stop_reader()
        language(before_language[1] if before_language else "")
        if was_reset:
            print("Sonet was reset: its settings aren't put back")
        else:
            put_back(before)
        TOUCHED.write_text(str(last_touch()[1]))
        if crashed():
            print("CRASHED: see adb logcat -b crash")


def crashed():
    return f"Process: {APP}" in sh("logcat -d -b crash")


def main():
    args = sys.argv[1:]
    build = "--no-build" not in args
    args = [a for a in args if a != "--no-build"]
    if len(args) > 1 or (args and args[0].startswith("-")):
        sys.exit(__doc__.strip())
    test = pathlib.Path(args[0]) if args else None
    code = compile(test.read_text(), str(test), "exec") if test else None
    prepare(build)
    if code is None:
        open_app()
        print(f"installed and open on {AVD}")
        return
    with restoring():
        exec(code, globals())


if __name__ == "__main__":
    main()
