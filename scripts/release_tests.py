#!/usr/bin/env python3
"""Tests what people do with Sonet on the emulator, before a release. Takes several minutes.

  scripts/release_tests.py                  build, and run them all
  scripts/release_tests.py widgets lock     only these
  scripts/release_tests.py --no-build ...   with the last build
  scripts/release_tests.py --animations ... with animations in every test
  scripts/release_tests.py --list           what there is

Uses the same emulator as scripts/device.py, and expects the apps an emulator with Google Play comes
with, in English. Sonet's data there is cleared. Nothing else on it is changed, except for animations.

Most tests run with animations turned off in Android, as some people have them. That's faster, and also
tests Sonet that way. The ones about how things move always run with animations. Android's settings for
them are put back after each test, or by the next run if this one is stopped.

A test that fails is tried once more. If it passes then, it's listed as FLAKY: look at why. Screenshots
to look through, and one from each failure, are in build/release-tests/index.html.

A test is a function with @test below. It starts on the home screen, as it is after the welcome, and
calls check(what, whether it's so). With @test(animated=True), it always runs with animations: for
gestures and what moves with them. After a step, wait for animations with settle, not time.sleep.
"""
import contextlib
import html
import json
import re
import shutil
import subprocess
import sys
import time
import traceback
import xml.etree.ElementTree as ET
import zlib
from collections import namedtuple
from concurrent.futures import ThreadPoolExecutor

import device
from device import APP, ROOT, adb, back, settle, sh, text

OUT = ROOT / "build/release-tests"
EMPTY_X = 850  # To the right of the app names, where there's only wallpaper.
LANGUAGE = "en-US"
WIDGET = "Calendar schedule"

tests = {}
animated_tests = set()  # The ones that always run with animations.
pictures = []
saver = ThreadPoolExecutor(2)
saving = []  # Pictures that may not be files yet.
start = {}  # Sonet's settings after the welcome: what each test starts from.


class Failed(Exception):
    pass


class Skipped(Exception):
    pass


def test(function=None, *, animated=False):
    if function is None:
        return lambda function: test(function, animated=animated)
    tests[function.__name__] = function
    if animated:
        animated_tests.add(function.__name__)
    return function


def check(what, so):
    if not so:
        raise Failed(what)


# What's on the screen.

Element = namedtuple("Element", "name left top right bottom checked clickable")


def screen():
    found = []

    def add(node):
        name = node.get("content-desc") or node.get("text") or ""
        # A row is named by what's in it.
        inner = name or next((n.get("content-desc") or n.get("text") for n in node.iter("node") if n.get("content-desc") or n.get("text")), "")
        taps = node.get("clickable") == "true"
        if node.get("package") == APP and (name or taps):
            bounds = [int(x) for x in re.findall(r"\d+", node.get("bounds"))]
            found.append(Element(inner, *bounds, node.get("checked") == "true" if node.get("checkable") == "true" else None, taps))
        for child in node:
            add(child)

    for node in device.read_screen():
        add(node)
    return found


def names():
    return [e.name for e in screen()]


def has(*wanted):
    now = names()
    return all(name in now for name in wanted)


def wait_for(what, so, seconds=8):
    """Until [so] gives something true, which it returns."""
    end = time.time() + seconds
    while True:
        result = so()
        if result:
            return result
        if time.time() > end:
            raise Failed(what)
        time.sleep(0.05)


def element(name):
    return wait_for(f"{name!r} is on the screen", lambda: next((e for e in screen() if e.name == name), None))


def middle(name):
    e = element(name)
    return (e.left + e.right) // 2, (e.top + e.bottom) // 2


def folder_at(name):
    """A folder's name starts further left than the apps, which have icons: there's a Google app too."""
    e = wait_for(f"the folder {name!r} is on the screen", lambda: next((e for e in screen() if e.name == name and not e.clickable and e.left < 200), None))
    return (e.left + e.right) // 2, (e.top + e.bottom) // 2


# What people do.


def tap(name):
    tap_at(*middle(name))


def tap_at(x, y):
    sh(f"input tap {x} {y}")
    settle(0.7)


def swipe(x1, y1, x2, y2, seconds=0.25):
    sh(f"input swipe {x1} {y1} {x2} {y2} {int(seconds * 1000)}")
    settle(0.8)


def swipe_up(x, y):
    swipe(x, y, x, y - 420)


def drag(x1, y1, x2, y2, hold=0.9):
    """After a long press, and with a moment over the target, as a person would."""
    sh(
        f"input motionevent DOWN {x1} {y1}; sleep {hold}; input motionevent MOVE {x1} {y1 + 40}; "
        f"input motionevent MOVE {(x1 + x2) // 2} {(y1 + y2) // 2}; input motionevent MOVE {x2} {y2}; "
        f"input motionevent MOVE {x2} {y2}; sleep 0.6; input motionevent UP {x2} {y2}"
    )
    settle(1.2)


def press(*keys, source="keyboard"):
    """One after another, as from a keyboard or a "gamepad"."""
    for key in keys:
        sh(f"input {source} keyevent KEYCODE_{key}")
        time.sleep(0.1)
    settle(0.5)


def selected():
    """The name of what's selected with the keys."""
    for node in device.read_screen().iter("node"):
        if node.get("focused") == "true" and node.get("package") == APP:
            return next((n.get("content-desc") or n.get("text") for n in node.iter("node") if n.get("content-desc") or n.get("text")), None)
    return None


def selects(name):
    end = time.time() + 5
    while (now := selected()) != name:
        if time.time() > end:
            raise Failed(f"{name!r} is selected, and not {now!r}")


def press_empty(seconds=0.9):
    sh(f"input swipe {EMPTY_X} 250 {EMPTY_X} 250 {int(seconds * 1000)}")
    settle(0.8)


def open_widgets():
    """The widgets, also if the sheet was just closed on another page, which it then opens on."""
    press_empty()
    now = names()
    for _ in range(1 if text("about") in now else 2 if text("swipe_down") in now else 0):
        tap_at(540, 2257)  # The dots.
        settle(0.6)


def home():
    """Closes everything over the home screen, as pressing Home does."""
    sh(f"am start -a android.intent.action.MAIN -c android.intent.category.HOME -n {APP}/.MainActivity")
    settle(0.8)


def at_home():
    now = names()
    return "Contacts" in now and text("about") not in now and text("swipe_down") not in now


def preferences():
    for _ in range(3):
        sh(f"am start -n {APP}/.PreferencesActivity")
        settle(1.2)
        # Later on a slow emulator. Starting it again at once would only make it later.
        for _ in range(4):
            if has(text("about")):
                return
            settle(0.6)
    raise Failed("the launcher preferences open")


def next_page(count=1):
    """The page [count] after the sheet's first, by its dots, in the middle beside About Sonet."""
    y = middle(text("about"))[1]
    for _ in range(count):
        tap_at(540, y)
        settle(0.6)


def more_settings():
    """The last page of the preferences."""
    preferences()
    next_page(2)
    # To its end: until then, the dots are over the last row.
    swipe(EMPTY_X, 2000, EMPTY_X, 1700)


def dismiss_welcome():
    # Sonet can't be touched until its entrance is over.
    wait_for("the tutorial opens", lambda: saved("welcome", "step") == "Message" and has(text("tutorial_complete")), 12)
    tap(text("tutorial_complete"))


def hidden_apps():
    """Opens the hidden apps, from the end of the last page of the preferences, clear of the dots."""
    more_settings()
    swipe(EMPTY_X, 2000, EMPTY_X, 1400)
    picture("settings-end")
    tap(text("hidden_apps"))


def long_press_widget(y, x=540):
    sh(f"input swipe {x} {y} {x} {y} 1000")
    settle(0.8)


def resize_widget(inside=250, by=200):
    """Drags the lower edge of the widget at the top, which is [inside] above the first app, [by] further down. Whether it worked."""
    before = saved("widgets")
    # The edge is a little above the first app. Where exactly depends on the theme's spacing.
    first = next(e for e in screen() if e.name in ("Contacts", "Calendar") and e.left < 400 and e.clickable).top
    for edge in range(first - 40, first - 140, -12):
        long_press_widget(first - inside)
        sh(f"input motionevent DOWN 540 {edge}; input motionevent MOVE 540 {edge + by // 5}; input motionevent MOVE 540 {edge + by}; "
           f"input motionevent MOVE 540 {edge + by}; sleep .2; input motionevent UP 540 {edge + by}")
        settle(0.8)
        if saved("widgets") != before:
            return True
        home()
    return False


def restart():
    sh(f"am force-stop {APP}")
    sh(f"am start -W -n {APP}/.MainActivity")
    device.wait_until_open()


def in_front():
    """The app that's open."""
    found = re.search(r"topResumedActivity=.*? ([\w.]+)/", sh("dumpsys activity activities"))
    return found[1] if found else ""


def shade_open():
    return "NotificationShade" in sh("dumpsys window | grep mCurrentFocus")


# What's saved.


def saved(file, key=None):
    """All of a settings file, or the value of [key] in it."""
    body = device.settings().get(f"shared_prefs/{file}.xml", b"<map/>").decode()
    if key is None:
        return body
    for item in ET.fromstring(body):
        if item.get("name") == key:
            return item.get("value") or item.text
    return None


# For hidden_apps in [start_with]: none, not even the ones Sonet hides at first.
NONE_HIDDEN = '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="defaults_seeded" value="true" /></map>'


NO_WIDGETS = '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="widgets">[]</string></map>'


def start_with(**files):
    """Opens Sonet with the settings from the start, but with these files in place of its own."""
    sh(f"am force-stop {APP}")
    device.write_settings({**start, **{f"shared_prefs/{name}.xml": body.encode() for name, body in files.items()}})
    # What's not there at the start.
    for name in device.settings():
        if name not in start and name.removeprefix("shared_prefs/").removesuffix(".xml") not in files:
            sh(f"run-as {APP} rm {name}")
    restart()


def notification_access():
    """Gives Sonet notification access, until the next test. It checks when it's opened, so it's restarted."""
    sh(f"cmd notification allow_listener {APP}/{APP}.system.NotificationDotsService")
    wait_for("Sonet gets notification access", lambda: f"{APP}/" in sh("settings get secure enabled_notification_listeners"), 3)
    restart()


def with_folder(members):
    """The folders file from the start, with only these apps in its folder."""
    before = saved("app_groups")
    groups = json.loads(saved("app_groups", "groups"))
    groups[0]["members"] = members
    return re.sub(r'(<string name="groups">).*?(</string>)', lambda m: m[1] + html.escape(json.dumps(groups)) + m[2], before, flags=re.S)


def picture(name):
    """A screenshot to look at afterwards."""
    path = OUT / f"{name}.png"
    # Made into a PNG here, meanwhile: the emulator would take three times as long.
    saving.append(saver.submit(save_png, path, adb("exec-out", "screencap")))
    pictures.append(path.name)


def save_png(path, raw):
    """What "screencap" gives: its width and height, something more, and then four bytes for each pixel."""
    width, height = (int.from_bytes(raw[i:i + 4], "little") for i in (0, 4))
    row = width * 4
    start = len(raw) - row * height
    lines = b"".join(b"\0" + raw[start + y * row:start + (y + 1) * row] for y in range(height))

    def chunk(kind, body):
        return len(body).to_bytes(4, "big") + kind + body + zlib.crc32(kind + body).to_bytes(4, "big")

    size = width.to_bytes(4, "big") + height.to_bytes(4, "big")
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", size + bytes([8, 6, 0, 0, 0])) + chunk(b"IDAT", zlib.compress(lines, 1)) + chunk(b"IEND", b""))


# The tests.


@test(animated=True)
def welcome():
    """The welcome, and the home screen a new user gets"""
    device.reset(LANGUAGE)
    wait_for("the tutorial opens", lambda: saved("welcome", "step") == "Message" and has(text("tutorial_drag"), text("tutorial_complete")), 12)
    picture("welcome")
    dismiss_welcome()
    wait_for("the greeting goes", lambda: not has(text("welcome_greeting")) and not has(text("tutorial")), 12)
    wait_for("it's over for good", lambda: saved("welcome", "step") == "Done")
    now = names()
    clock = [e for e in screen() if re.match(r"\d+:\d\d", e.name or "") and not e.clickable and 200 < e.top < element("Contacts").top]
    check("the time is above the apps", len(clock) == 1)
    check("the first apps are Contacts, Messages and Phone", now.index("Contacts") < now.index("Messages") < now.index("Phone") < now.index("Calendar"))
    check("Google's apps are in a folder", "Google" in now and "Gmail" not in now)
    check("the camera is a round button", "Camera" in now)
    look = {key: saved("launcher_preferences", key) for key in ("app_list_style", "icon_shape", "strong_overlay", "hide_status_bar")}
    check(f"it has colored icons, squircles, a shadow and the status bar, not {look}", list(look.values()) == ["LeftWithColoredIcons", "Square", "true", None])
    picture("home")
    restart()
    check("it isn't shown again", at_home() and not has(text("tutorial")))
    long_press_widget(clock[0].top + 40)
    tap(text("remove_widget"))
    home()
    restart()
    check("the time stays away once it's removed", not any(re.match(r"\d+:\d\d", e.name or "") and 200 < e.top for e in screen()))


@test(animated=True)
def tutorial():
    """The tutorial: each step is checked once it's done, and then it's over"""
    def checked(name):
        """Whether the step with that name is checked, in the open menu."""
        return next(e for e in screen() if e.name == text(name) and e.checked is not None).checked

    def open_menu():
        home()
        tap(text("tutorial"))
        wait_for("its menu opens", lambda: has(text("tutorial_complete")))

    device.reset(LANGUAGE)
    wait_for("it opens by itself", lambda: saved("welcome", "step") == "Message" and has(text("tutorial_complete")), 12)
    check("nothing has been tried yet", not checked("tutorial_drag") and not checked("tutorial_customize"))
    tap(text("tutorial_drag"))
    wait_for("a tap on a step makes way to try it", lambda: not has(text("tutorial_complete")) and has(text("tutorial")))
    x, y = middle("Calendar")
    # Not onto another app, which would make a folder.
    drag(x, y, x + 350, y)
    open_menu()
    check("picking up an app checks that step only", checked("tutorial_drag") and not checked("tutorial_customize"))
    picture("tutorial-drag")
    home()
    restart()
    wait_for("it's still there after a restart", lambda: has(text("tutorial")) and not has(text("tutorial_complete")), 12)
    open_menu()
    check("with what was done", checked("tutorial_drag") and not checked("tutorial_customize"))
    home()
    if device.AVD == "Big_phone":
        notification_access()
        open_menu()
        check("with access, notifications are still off", not checked("tutorial_notifications"))
        tap(text("tutorial_notifications"))
        wait_for("a tap turns them on", lambda: saved("launcher_preferences", "notification_dots") == "true", 3)
        home()
        preferences()
        home()
        wait_for("the menu opens to show the last step being done, and it's over by itself", lambda: has(text("tutorial_complete")), 3)
    else:
        preferences()
        home()
        open_menu()
        check("opening the preferences checks that one", checked("tutorial_customize"))
        tap(text("tutorial_complete"))
    wait_for("it greets the user", lambda: has(text("welcome_greeting")), 8)
    wait_for("then it's gone", lambda: not has(text("welcome_greeting")) and not has(text("tutorial")), 8)
    check("for good", saved("welcome", "step") == "Done")


@test
def tutorial_locked():
    """Locking the home screen checks dragging in the tutorial, as nothing can be dragged then"""
    def done():
        return set(re.findall(r"<string>(\w+)</string>", saved("welcome") or ""))

    device.reset(LANGUAGE)
    wait_for("the tutorial opens", lambda: saved("welcome", "step") == "Message" and has(text("tutorial_complete")), 12)
    tap(text("tutorial_customize"))
    settle(0.6)
    preferences()
    wait_for("opening the preferences only checks that step", lambda: done() == {"Customize"}, 3)
    tap(text("lock"))
    tap(text("lock_down"))
    wait_for("locking checks dragging too", lambda: done() == {"Customize", "Drag"}, 4)
    home()
    time.sleep(3)
    tap(text("tutorial"))
    wait_for("its menu still opens", lambda: has(text("tutorial_complete")))
    picture("tutorial-locked")


@test
def opening():
    """Opening apps from the list, a folder and a round button, and coming back"""
    # Not Calendar or Chrome, which ask to sign in: that can come up over Sonet later.
    for name, folder in (("Clock", None), ("Maps", "Google"), ("Camera", None)):
        if folder:
            tap_at(*folder_at(folder))
        tap(name)
        wait_for(f"{name} opens", lambda: in_front() not in ("", APP))
        sh(f"am start -n {APP}/.MainActivity")
        wait_for("Sonet is back", lambda: in_front() == APP)
        home()


@test(animated=True)
def folders():
    """Opening and closing a folder by tap, Back and swipe"""
    at = folder_at("Google")

    def is_open():
        return has("Gmail", "Maps")

    tap_at(*at)
    check("a tap opens it", is_open())
    picture("folder")
    back()
    check("Back closes it", not is_open())
    tap_at(*at)
    tap_at(950, 300)
    check("a tap beside it closes it", not is_open())
    tap_at(*at)
    sh("input motionevent DOWN 540 1100; input motionevent MOVE 540 1130; input motionevent MOVE 540 1270; input motionevent MOVE 540 1270; sleep .3; "
       "input motionevent MOVE 540 1120; input motionevent MOVE 540 1120; input motionevent UP 540 1120")
    time.sleep(1)
    check("a swipe down that goes back up leaves it open", is_open())
    swipe(540, 1300, 540, 1700)
    check("a swipe down closes it", not is_open())

    # Lifting the finger over the sheet, where one of its buttons may be.
    def picked():
        return [saved("launcher_preferences", key) for key in ("app_list_style", "icon_shape", "notification_dots")]

    before = picked()
    tap_at(*at)
    sh(f"input motionevent DOWN {EMPTY_X} 1900; sleep 1.6")
    check("a long press beside it opens the sheet and closes the folder at once", not is_open())
    sh(f"input motionevent UP {EMPTY_X} 1900")
    time.sleep(1.2)
    check("lifting the finger leaves the sheet open, with nothing picked", has(text("about")) and picked() == before and not is_open())
    home()


@test
def renaming():
    """Renaming a folder"""
    tap_at(*folder_at("Google"))
    # Its name in the open folder, not the Google app's.
    title = min((e for e in screen() if e.name == "Google"), key=lambda e: e.top)
    tap_at((title.left + title.right) // 2, (title.top + title.bottom) // 2)
    sh("input keyevent MOVE_END; input keyevent " + "DEL " * 8)
    sh("input text Things; input keyevent ENTER")
    settle(0.8)
    home()
    check("the folder has its new name", has("Things"))
    restart()
    check("the new name is kept after a restart", has("Things") and not has("Google"))


def lit(left, top, right, bottom):
    """Whether text or an icon shows in that part of the screen, for what isn't read from it: it stands out from any wallpaper."""
    data = adb("exec-out", "screencap")
    width = int.from_bytes(data[:4], "little")
    # After a header of four numbers, four bytes for each pixel.
    greens = [data[16 + 4 * (y * width + x) + 1] for y in range(top, bottom, 3) for x in range(left, right, 3)]
    return max(greens) - min(greens) > 100


@test(animated=True)
def reopening():
    """Swiping a folder open again right after closing it: its name comes along"""
    more_settings()
    tap(text("last_folder_swipe"))
    home()
    folder_at("Google")
    row = next(e for e in screen() if e.name == "Google" and not e.clickable and e.left < 200)
    # Only the start of the name: an app in the open folder could be beside it.
    start_of_name = (row.left, row.top, row.left + 30, row.bottom)
    check("the name is in its row", lit(*start_of_name))
    # Its name takes about 0.3 seconds to get back to its row, and the folder is gone a little before.
    # Both swipes take as long to start, so what counts is the time between them.
    for gap in (0.28, 0.32, 0.36, 0.4):
        swipe_up(EMPTY_X, 1500)
        # The second one is slow, so that it's still on its way for the screenshot.
        sh(f"(input swipe 700 1300 700 1720 60 &); sleep {gap}; (input swipe {EMPTY_X} 1600 {EMPTY_X} 1100 1500 &); sleep 1")
        shown = lit(*start_of_name)
        picture(f"reopening-{gap}")
        time.sleep(1.2)
        check(f"it opens again after {gap} s", has("Gmail", "Maps"))
        check(f"its name isn't left behind after {gap} s", not shown)
        home()


@test(animated=True)
def folder_swipes():
    """Swiping up from a folder's name, and from anywhere for the last folder"""
    drag(*middle("Clock"), *middle("Files"))
    home()
    first, last = folder_at("Google"), folder_at(text("new_folder"))

    def opened():
        now = names()
        return "Google" if "Gmail" in now else "last" if "Files" in now and "Contacts" not in now else None

    swipe_up(*first)
    check("from a folder's name, it opens", opened() == "Google")
    home()
    swipe_up(EMPTY_X - 50, first[1])
    check("beside the name, nothing opens", opened() is None)
    swipe(first[0], first[1], first[0] + 400, first[1])
    check("sideways, nothing opens", opened() is None)

    def sideways_then_up(x, y, sideways=300):
        """A swipe that goes sideways, and only then up"""
        moves = "; ".join(f"input motionevent MOVE {x + sideways * part // 4} {y}" for part in range(1, 5))
        moves += "".join(f"; input motionevent MOVE {x + sideways} {y - up}" for up in (10, 30, 100, 250, 400))
        sh(f"input motionevent DOWN {x} {y}; {moves}; input motionevent UP {x + sideways} {y - 400}")
        time.sleep(1)

    sideways_then_up(*first)
    check("sideways and then up, it opens", opened() == "Google")
    home()
    x, y = first
    sh(f"input motionevent DOWN {x} {y}; input motionevent MOVE {x} {y - 40}; input motionevent MOVE {x} {y - 330}; input motionevent MOVE {x} {y - 330}; sleep .3; "
       f"input motionevent MOVE {x} {y - 60}; input motionevent MOVE {x} {y - 60}; sleep .2; input motionevent UP {x} {y - 60}")
    time.sleep(1)
    check("a swipe that goes back down doesn't open it", opened() is None)

    more_settings()
    tap(text("last_folder_swipe"))
    home()
    swipe_up(*first)
    check("with Last folder swipe on, a folder's own name still goes first", opened() == "Google")
    home()
    sideways_then_up(*first)
    check("with Last folder swipe on, sideways and then up from a folder's name too", opened() == "Google")
    home()
    swipe_up(EMPTY_X, 1200)
    check("from elsewhere, the last folder opens", opened() == "last")
    home()
    sideways_then_up(EMPTY_X, 1200, sideways=-300)
    check("sideways and then up from elsewhere, the last folder opens", opened() == "last")
    home()

    more_settings()
    tap(text("folder_swipe"))
    time.sleep(0.5)
    check("without Folder swipe, Last folder swipe is hidden", not has(text("last_folder_swipe")))
    check("without Folder swipe, Last folder swipe is remembered", saved("launcher_preferences", "last_folder_swipe") == "true")
    restart()
    swipe_up(*first)
    check("without Folder swipe, a folder doesn't open from its name", opened() is None)
    swipe_up(EMPTY_X, 1200)
    check("without Folder swipe, the last folder doesn't open from elsewhere", opened() is None)
    tap_at(*first)
    swipe(540, 1300, 540, 1700)
    check("without Folder swipe, a swipe down doesn't close a folder", opened() == "Google")


@test
def long_lists():
    """A home screen and a folder too long for the screen"""
    everything = re.findall(r"<string>(.*?)</string>", saved("known_apps"))
    start_with(app_groups=with_folder([a for a in everything if "youtube" in a]), hidden_apps=NONE_HIDDEN)

    def is_open():
        return has("YT Music")

    check("a list too long for the screen opens at its top", has("Contacts"))
    for _ in range(2):
        swipe(EMPTY_X, 1500, EMPTY_X, 700)
    at = folder_at("Google")
    swipe_up(*at)
    check("at the end of the list, a folder opens from its name", is_open())
    swipe(540, 1300, 540, 1700)
    check("at the end of the list, the folder closes again", not is_open())
    check("the list stays where it was as a folder closes", folder_at("Google") == at)
    check("the list is too long for the screen", not has("Contacts"))
    swipe(EMPTY_X, 900, EMPTY_X, 1500)
    check("the list scrolls", has("Contacts"))
    # Part way: the list shrinks towards the top of the screen, where its edge would show otherwise.
    swipe(EMPTY_X, 1200, EMPTY_X, 1100, 1)
    time.sleep(1)
    picture("long-list")
    press_empty()
    picture("long-list-behind-sheet")
    home()

    start_with(app_groups=with_folder(everything), hidden_apps=NONE_HIDDEN)
    tap_at(*folder_at("Google"))
    before = names()
    picture("long-folder")
    swipe(540, 1700, 540, 900, 0.4)
    check("a long folder scrolls", names() != before)
    swipe(540, 900, 540, 1900)
    check("scrolling back up doesn't close it", len(names()) > 8)
    swipe(540, 900, 540, 1400)
    check("a swipe down from the top of a long folder closes it", len(names()) < 8)

    tap_at(*folder_at("Google"))
    for _ in range(4):
        swipe(540, 1900, 540, 700, 0.4)
    last = max((e for e in screen() if e.name), key=lambda e: e.bottom)
    picture("long-folder-end")
    drag((last.left + last.right) // 2, (last.top + last.bottom) // 2, 540, 2330)
    home()
    check(f"at the end of a long folder, an app can be dragged out at the bottom ({last.name})", has(last.name))


@test(animated=True)
def dragging():
    """Dragging apps into and out of folders and sections, and to a round button"""
    drag(*middle("Photos"), *folder_at("Google"))
    home()
    check("an app goes into a folder", not has("Photos"))
    tap_at(*folder_at("Google"))
    check("the app is in the folder it was dropped on", has("Photos"))
    drag(*middle("Photos"), 300, 350)
    home()
    check("an app comes out of a folder", has("Photos"))

    drag(*middle("Clock"), *middle("Files"))
    home()
    check("an app dropped on another makes a folder", has(text("new_folder")) and not has("Clock") and not has("Files"))
    x, y = middle("Camera")
    # The round buttons go up from the camera's, with an empty place above it during a drag.
    drag(*middle("Chrome"), x, y - 200)
    home()
    check("an app becomes a round button", "chrome" in saved("button_slots"))
    # Further up than the first app: a new section there.
    top = element("Contacts").top
    drag(*middle("Calendar"), 300, top - 60)
    home()
    now = names()
    check("an app goes to a new section at the top", now.index("Calendar") < now.index("Contacts"))

    layout = saved("app_groups"), saved("dividers")
    picture("dragged")
    restart()
    check("all of it is kept after a restart", (saved("app_groups"), saved("dividers")) == layout and names() == now)


def folders_now():
    """By name, each saved folder's own folder, if it's in one, and its apps' packages."""
    groups = json.loads(saved("app_groups", "groups"))
    called = {g["id"]: g["name"] for g in groups}
    return {g["name"]: (called.get(g.get("parent")), {m.split("/")[0] for m in g["members"]}) for g in groups}


def drag_through(start, *stops):
    """As [drag], with a stop at each place, for as many seconds as its third number says. One that isn't a place is run,
    and gives the finger's new place if it moves it."""
    x, y = start
    sh(f"input motionevent DOWN {x} {y}; sleep 0.9; input motionevent MOVE {x} {y + 40}")
    for stop in stops:
        if callable(stop):
            x, y = stop() or (x, y)
            continue
        to_x, to_y, seconds = stop
        sh("; ".join(f"input motionevent MOVE {x + (to_x - x) * i // 4} {y + (to_y - y) * i // 4}" for i in range(1, 5))
           # Again, as when a finger stops: Android guesses that it went on, until it hears otherwise.
           + f"; sleep 0.1; input motionevent MOVE {to_x} {to_y}; sleep {seconds}")
        x, y = to_x, to_y
    sh(f"input motionevent UP {x} {y}")
    settle(1.2)


MAPS, YOUTUBE, GMAIL, DRIVE = "com.google.android.apps.maps", "com.google.android.youtube", "com.google.android.gm", "com.google.android.apps.docs"


def start_nested(long=False):
    """Google with Gmail, Drive and a folder Inner in it, which has Maps and YouTube, and a folder Other. Or, if it's [long], with every other app."""
    before = start["shared_prefs/app_groups.xml"].decode()
    groups = json.loads(next(item.text for item in ET.fromstring(before) if item.get("name") == "groups"))
    keys = {m.split("/")[0]: m for g in groups for m in g["members"]}
    others = [keys[p] for p in keys if p not in (MAPS, YOUTUBE, GMAIL, DRIVE)]
    groups = [
        {"id": "outer", "name": "Outer", "members": [keys[GMAIL], keys[DRIVE]]},
        {"id": "inner", "name": "Inner", "members": [keys[MAPS], keys[YOUTUBE]], "parent": "outer"},
        {"id": "other", "name": "Other", "members": others},
    ]
    if long:
        every = re.findall(r"<string>(.*?)</string>", saved("known_apps"))
        groups = [{**groups[0], "members": [a for a in every if a not in groups[1]["members"]]}, groups[1]]
    body = re.sub(r'(<string name="groups">).*?(</string>)', lambda m: m[1] + html.escape(json.dumps(groups)) + m[2], before, flags=re.S)
    start_with(app_groups=body, **({"hidden_apps": NONE_HIDDEN} if long else {}))


@test(animated=True)
def nested_folders():
    """Making a folder in a folder, opening and closing it one level at a time"""
    tap_at(*folder_at("Google"))
    drag(*middle("Maps"), *middle("YouTube"))
    check("an app dropped on another in a folder makes a folder", has(text("a11y_folder_name"), "Maps", "YouTube"))
    sh("input text Travel")
    press("ENTER")
    check("the new folder has its name", folders_now().get("Travel") == ("Google", {MAPS, YOUTUBE}))
    picture("nested-folder")
    drag(*middle("Maps"), *middle("YouTube"))
    check("no folder can be made in that one", len(folders_now()) == 2 and has("Maps", "YouTube"))
    back()
    check("Back goes to the folder it's in", has("Gmail", "Travel") and not has("Maps"))
    picture("nested-parent")
    outer = element("Gmail").left
    tap("Travel")
    check("it opens with a tap", has("Maps") and not has("Gmail"))
    check("it's a little further in than the one it's in", 20 < element("Maps").left - outer < 80)
    tap_at(EMPTY_X, 400)
    check("a tap outside goes back to the folder it's in", has("Gmail", "Travel") and not has("Maps"))
    swipe_up(*middle("Travel"))
    check("it opens with a swipe up", has("Maps") and not has("Gmail"))
    x, y = middle("Maps")
    swipe(EMPTY_X, y - 300, EMPTY_X, y + 300)
    check("a swipe down goes back to the folder it's in", has("Gmail", "Travel") and not has("Maps"))
    tap("Travel")
    home()
    check("Home closes both", has("Photos", "Google") and not has("Maps", "Gmail") and not has("Gmail"))
    restart()
    tap_at(*folder_at("Google"))
    check("it's still there after a restart", has("Travel", "Gmail"))


@test(animated=True)
def last_app_left():
    """The app left as a folder is down to one goes to a section of its own, at the end of where the folder was"""
    def last_section():
        """The packages in the home screen's last section."""
        return {m.split("/")[0] for m in json.loads(saved("dividers", "dividers"))[-1]["members"]}

    def gap_above(name, above):
        return element(name).top - element(above).bottom

    clock, files = "com.google.android.deskclock", "com.google.android.documentsui"
    usual = gap_above("Messages", "Contacts")

    def make_folder():
        drag(*middle("Clock"), *middle("Files"))
        home()

    make_folder()
    tap_at(*folder_at(text("new_folder")))
    x, y = middle("Clock")
    drag_through((x, y), (x, 300, 0.8), lambda: middle("Calendar"))
    check("the folder is gone", "New folder" not in folders_now() and has("Clock", "Files", "Photos"))
    check("the app left is in a new last section", last_section() == {files} and gap_above("Files", "Photos") > usual + 30)
    picture("last-app-left")

    make_folder()
    tray = middle("Camera")
    tap_at(*folder_at(text("new_folder")))
    x, y = middle("Files")
    drag_through((x, y), (x, 300, 0.8), (tray[0], tray[1] - 150, 0.8))
    check("with the other on a round button, the one left is there too", last_section() == {clock} and gap_above("Clock", "Photos") > usual + 30)
    check("the folder is kept for it", folders_now()[text("new_folder")][1] == {clock, files})
    picture("last-app-left-by-button")


@test(animated=True)
def nested_last_folder():
    """In a folder, a swipe up from anywhere opens the last folder in it, with Last folder swipe on"""
    def opened():
        return has("Maps") and not has("Gmail")

    def open_outer():
        home()
        tap_at(*folder_at("Outer"))

    start_nested()
    open_outer()
    swipe_up(EMPTY_X, 1200)
    check("with it off, it doesn't open", not opened())
    more_settings()
    tap(text("last_folder_swipe"))
    open_outer()
    swipe_up(EMPTY_X, 1200)
    check("beside the apps, it opens", opened())
    swipe(EMPTY_X, 1000, EMPTY_X, 1600)
    check("a swipe down goes back to the folder it's in", has("Gmail", "Inner") and not opened())
    swipe_up(*middle("Gmail"))
    check("from an app, it opens too", opened())
    open_outer()
    swipe(EMPTY_X, 1000, EMPTY_X, 1600)
    check("a swipe down still closes a folder", at_home())
    open_outer()
    x, y = middle("Gmail")
    sh(f"input motionevent DOWN {x} {y}; input motionevent MOVE {x} {y - 40}; input motionevent MOVE {x} {y - 330}; input motionevent MOVE {x} {y - 330}; sleep .3; "
       f"input motionevent MOVE {x} {y - 60}; input motionevent MOVE {x} {y - 60}; sleep .2; input motionevent UP {x} {y - 60}")
    time.sleep(1)
    check("a swipe that goes back down doesn't open it", has("Gmail", "Inner") and not opened())
    drag_through((x, y), (x, y - 60, 0.8), lambda: picture("nested-app-held"))
    check("dragging an app up doesn't open it", has("Gmail", "Drive", "Inner") and not opened())

    start_nested(long=True)
    more_settings()
    tap(text("last_folder_swipe"))
    home()
    tap_at(*folder_at("Outer"))
    check("the folder is too long for the screen", has("Calendar") and not has("Inner"))
    for _ in range(4):
        if has("Inner"):
            break
        swipe(540, 1500, 540, 1100, 0.4)
        check("a swipe up scrolls it first", not has("YouTube"))
    swipe(540, 1500, 540, 1000, 0.4)
    time.sleep(0.5)
    if not has("YouTube"):
        swipe_up(540, 1400)
    check("at its end, the last folder opens", has("Maps", "YouTube") and not has("Settings"))
    picture("nested-long")


@test(animated=True)
def nested_dragging():
    """Dragging apps between the home screen, folders and the folders in them"""
    start_nested()
    tap_at(*folder_at("Outer"))
    tap("Inner")
    x, y = middle("Maps")
    drag_through((x, y), (x, 1300, 0.8), lambda: picture("nested-one-out"))
    check("out of a folder in a folder, an app goes to the outer one", folders_now()["Outer"][1] == {GMAIL, DRIVE, MAPS, YOUTUBE})
    check("the outer one stays open", has("Gmail", "Maps"))
    outer = next(g for g in json.loads(saved("app_groups", "groups")) if g["name"] == "Outer")
    check("the app left is in a new last section there", "Inner" not in folders_now() and {m.split("/")[0] for m in outer["dividers"][-1]["members"]} == {YOUTUBE})
    picture("last-app-left-in-folder")

    start_nested()
    tap_at(*folder_at("Outer"))
    tap("Inner")
    x, y = middle("Maps")
    drag_through((x, y), (x, 1300, 0.8), (x, 300, 0.8), lambda: picture("nested-two-out"))
    check("further out, it goes to the home screen", has("Maps", "Photos") and not any(MAPS in apps for _, apps in folders_now().values()))

    start_nested()
    x, y = middle("Clock")
    outer = folder_at("Outer")

    def over(name, seconds):
        to_x, to_y = middle(name)
        sh(f"input motionevent MOVE {to_x} {to_y}; input motionevent MOVE {to_x + 2} {to_y}; sleep {seconds}")
        return to_x + 2, to_y

    drag_through((x, y), (*outer, 1.6), lambda: over("Inner", 1.6), lambda: picture("nested-held-over"), lambda: over("Maps", 0.5))
    check("held over a folder and then one in it, an app goes there", len(folders_now()["Inner"][1]) == 3 and has("Clock", "Maps"))

    start_nested()
    tap_at(*folder_at("Outer"))
    drag(*middle("Gmail"), *middle("Inner"))
    check("an app goes into a folder next to it", folders_now()["Inner"] == ("Outer", {MAPS, YOUTUBE, GMAIL}))
    drag(*middle("Drive"), *middle("Inner"))
    check("with only that left, it's on the home screen", folders_now().get("Inner") == (None, {MAPS, YOUTUBE, GMAIL, DRIVE}) and "Outer" not in folders_now())


@test(animated=True)
def folder_dragging():
    """Dragging folders into and out of other folders"""
    start_nested()
    tap_at(*folder_at("Outer"))
    x, y = middle("Inner")
    drag_through((x, y), (x, 300, 0.8), lambda: picture("nested-folder-out"))
    check("a folder comes out of a folder", folders_now()["Inner"][0] is None and has("Inner", "Outer", "Photos"))
    drag(*folder_at("Inner"), *folder_at("Other"))
    check("a folder goes into another", folders_now()["Inner"][0] == "Other")

    start_nested()
    tap_at(*folder_at("Outer"))
    x, y = middle("Inner")

    def over_other():
        to_x, to_y = folder_at("Other")
        sh(f"input motionevent MOVE {to_x} {to_y}; sleep 0.5")
        return to_x, to_y

    drag_through((x, y), (x, 300, 0.6), over_other)
    check("a folder goes straight from one into another", folders_now()["Inner"][0] == "Other")

    start_nested()
    drag(*folder_at("Outer"), *folder_at("Other"))
    now = folders_now()
    check("a folder goes into another with the one in it, side by side", now["Outer"] == ("Other", {GMAIL, DRIVE}) and now["Inner"] == ("Other", {MAPS, YOUTUBE}))
    tap_at(*folder_at("Other"))
    picture("nested-side-by-side")
    check("both are in it", has("Inner", "Outer"))
    drag(*middle("Inner"), *middle("Outer"))
    check("neither goes into the other", {folders_now()[name][0] for name in ("Inner", "Outer")} == {"Other"})
    home()

    start_nested()
    tap_at(*folder_at("Outer"))
    drag(*middle("Gmail"), *middle("Drive"))
    back()
    home()
    now = folders_now()
    check("a folder of two of the apps leaves the one next to it", now.get(text("new_folder")) == ("Outer", {GMAIL, DRIVE}) and now["Inner"][0] == "Outer")


@test
def quick_actions():
    """Holding an app shows its quick actions, on the home screen, a round button and in a folder, if that's on"""
    def hold(name):
        x, y = middle(name)
        sh(f"input swipe {x} {y} {x} {y} 900")
        settle(0.8)

    def menu(app, action):
        """Only the app and what it offers are there for a screen reader."""
        hold(app)
        wait_for(f"{app} shows {action!r}", lambda: has(app, action) and not has("Photos"), 3)

    hold("Chrome")
    time.sleep(1)  # They'd take a moment to load.
    check("holding an app does nothing while it's off", not has("New tab") and has("Photos"))
    more_settings()
    tap(text("long_press_actions"))
    home()

    menu("Chrome", "New tab")
    picture("quick-actions")
    check("the actions are above the app", element("New tab").bottom <= element("Chrome").top + 20)
    tap_at(EMPTY_X, 400)
    check("a tap elsewhere closes them", has("Photos") and not has("New tab"))
    menu("Chrome", "New tab")
    back()
    check("Back closes them", has("Photos") and not has("New tab"))
    hold("Camera")
    time.sleep(1)  # They'd take a moment to load.
    check("an app without any shows nothing", has("Photos", "Chrome"))

    # Not Calendar or Chrome, which ask to sign in first.
    menu("Clock", "Create timer")
    tap("Create timer")
    wait_for("an action opens its app", lambda: "deskclock" in in_front(), 5)
    home()
    check("they're closed after that", has("Photos") and not has("Create timer"))

    tap_at(*folder_at("Google"))
    hold("YouTube")
    wait_for("an app in a folder shows its actions", lambda: has("YouTube", "Search") and not has("Maps"), 3)
    picture("quick-actions-folder")
    back()
    check("Back only closes them, not the folder", has("YouTube", "Maps"))
    home()

    x, y = middle("Camera")
    drag(*middle("Chrome"), x, y - 200)
    home()
    check("an app that shows them can still be dragged", "chrome" in saved("button_slots"))
    menu("Chrome", "New tab")
    picture("quick-actions-button")


@test
def keys():
    """Going around with a keyboard and a gamepad: the list, a round button, a folder and the preferences"""
    def lights_up(name):
        """The ring around it, which is left of the icon."""
        e = element(name)
        y = (e.top + e.bottom) // 2
        return lit(e.left + 12, y - 10, e.left + 32, y + 10)

    # The tests open Sonet as any other app. Right after it's installed, really going home starts another
    # home screen, where nothing is selected yet.
    sh("input keyevent KEYCODE_HOME")
    time.sleep(1.5)
    tap_at(EMPTY_X, 400)
    check("nothing is selected with touch", selected() is None and not lights_up("Messages"))
    # The first key only says that there are keys.
    press("DPAD_DOWN")
    for _ in range(3):
        if selected() == "Contacts":
            break
        press("DPAD_DOWN" if selected() is None else "DPAD_UP")
    selects("Contacts")
    press("DPAD_DOWN")
    selects("Messages")
    check("what's selected has a ring", lights_up("Messages"))
    picture("keys-selected")

    press("DPAD_RIGHT", source="gamepad")
    selects("Camera")
    press("DPAD_LEFT", source="gamepad")
    selects("Messages")
    # Phone, Calendar, Chrome, Clock, Files, Photos, Google.
    press(*["DPAD_DOWN"] * 7, source="gamepad")
    selects("Google")

    press("BUTTON_A", source="gamepad")
    selects("Drive")
    press(*["DPAD_DOWN"] * 9, source="gamepad")
    selects("YT Music")
    picture("keys-folder")
    press("BUTTON_B", source="gamepad")
    check("B closes the folder", has("Contacts"))
    selects("Google")
    press("ENTER")
    selects("Drive")
    press("ESCAPE")
    check("Escape closes the folder", has("Contacts"))
    selects("Google")

    preferences()
    selects(text("solid_colors"))
    press("ENTER")
    selects(text("color_white"))
    press("DPAD_DOWN", "ENTER")
    wait_for("Enter picks a color", lambda: has(text("set_wallpaper")) and not has(text("color_white")))
    selects(text("solid_colors"))
    press("DPAD_DOWN")
    # The first one on the second row.
    selects("Teal")
    press("DPAD_DOWN", "DPAD_DOWN")
    selects(text("cancel"))
    press("ENTER")
    wait_for("Enter cancels it", lambda: not has(text("set_wallpaper")))
    press("ESCAPE")
    check("Escape closes the preferences", at_home())
    selects("Google")
    press("DPAD_UP", "DPAD_UP", "DPAD_UP", "ENTER")
    wait_for("Enter opens an app", lambda: "deskclock" in in_front(), 5)
    home()


@test
def menu_key():
    """An app's quick actions with the Menu key or a gamepad's Y, also when holding apps doesn't show them"""
    def go_to(name, key="DPAD_DOWN", sure=0):
        """[sure] of the steps are taken without looking, which is slow."""
        press(*[key] * sure)
        for _ in range(12):
            if selected() == name:
                return
            press(key)
        selects(name)

    sh("input keyevent KEYCODE_HOME")
    time.sleep(1.5)
    check("holding apps doesn't show them", saved("long_press_actions") != "true")
    go_to("Clock", sure=5)
    press("MENU")
    wait_for("Menu shows them", lambda: has("Clock", "Create timer") and not has("Photos"), 3)
    first = selected()
    check("one of them is selected", first not in (None, "Clock"))
    picture("menu-key")
    press("DPAD_DOWN")
    check("the arrows go to another", selected() not in (None, first))
    press("ESCAPE")
    check("Escape closes them", has("Photos") and not has("Create timer"))
    selects("Clock")
    press("BUTTON_Y", source="gamepad")
    wait_for("Y shows them", lambda: has("Create timer") and not has("Photos"), 3)
    press("BUTTON_Y", source="gamepad")
    check("Y again closes them", has("Photos") and not has("Create timer"))
    selects("Clock")

    press("DPAD_RIGHT")
    selects("Camera")
    press("BUTTON_Y", source="gamepad")
    time.sleep(1)  # They'd take a moment to load.
    check("Y does nothing for an app without any", has("Photos"))
    selects("Camera")
    press("DPAD_LEFT")

    go_to("Google", sure=3)
    press("ENTER")
    go_to("YouTube")
    press("BUTTON_Y", source="gamepad")
    wait_for("Y shows them in a folder", lambda: has("YouTube", "Search") and not has("Maps"), 3)
    picture("menu-key-folder")
    press("BUTTON_B", source="gamepad")
    check("B only closes them, not the folder", has("YouTube", "Maps"))
    selects("YouTube")
    home()

    go_to("Clock", "DPAD_UP", sure=3)
    press("MENU")
    go_to("Create timer")
    press("ENTER")
    wait_for("Enter does the action", lambda: "deskclock" in in_front(), 5)
    home()


@contextlib.contextmanager
def on_its_side():
    """Turns the phone itself, not a setting, and back."""
    device.adb("emu", "rotate")
    try:
        wait_for("the screen turns", lambda: element("Camera").left > 1080, 5)
        yield
    finally:
        for _ in range(3):
            device.adb("emu", "rotate")
        time.sleep(1)


@test
def four_buttons():
    """Four round buttons, with search clear of them, also with the phone on its side"""
    everything = re.findall(r"<string>(.*?)</string>", saved("known_apps"))
    slots = [next(a for a in everything if part in a) for part in ("camera", "chrome", "dialer")]
    start_with(button_slots='<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="seeded" value="true" />'
               f'<string name="slots">{"&#10;".join(slots)}</string></map>')
    more_settings()
    tap(text("search_button"))
    tap(text("search_tip_turn_on"))
    home()
    buttons = ["Camera", "Chrome", "Phone", "Clock"]

    def clear():
        """Whether nothing is over another: the buttons, and search."""
        places = [element(name) for name in [*buttons, text("search")]]
        return all(a.right <= b.left or b.right <= a.left or a.bottom <= b.top or b.bottom <= a.top
                   for i, a in enumerate(places) for b in places[:i])

    x, y = middle("Phone")
    drag(*middle("Clock"), x, y - (middle("Chrome")[1] - y))
    home()
    check("an app becomes the fourth button", len(re.search(r'name="slots">(.*?)<', saved("button_slots"), re.S)[1].replace("&#10;", "\n").split("\n")) == 4)
    check("search is clear of them", clear())
    picture("four-buttons")
    with on_its_side():
        check("search is clear of them on its side", clear())
        picture("four-buttons-on-its-side")
        tap(text("search"))
        wait_for("search opens there", lambda: has(text("search_apps")), 3)
        home()


def on_buttons():
    """What's saved for each round button, from the bottom up: an app's package, or a folder's name."""
    called = {g["id"]: g["name"] for g in json.loads(saved("app_groups", "groups"))}
    slots = html.unescape(re.search(r'name="slots">(.*?)<', saved("button_slots"), re.S)[1]).split("\n")
    return [called[s.removeprefix("folder:")] if s.startswith("folder:") else s.split("/")[0] for s in slots if s]


def button_step():
    """From one round button to the next."""
    return round((68 if "LeftWithColoredIcons" in saved("launcher_preferences") else 76) * float(sh("wm density").split()[-1]) / 160)


CAMERA, CLOCK = "com.android.camera2", "com.google.android.deskclock"


@test(animated=True)
def button_folders():
    """Folders on the round buttons: making one there, opening it, adding to it, and its last app"""
    new = text("new_folder")
    x, y = middle("Camera")
    drag(*middle("Chrome"), x, y)
    check("an app dropped on a round button makes a folder there", on_buttons() == [new])
    check("it opens, to be named", has("Camera", "Chrome"))
    home()
    check("it's on the button, and not in the list", element(new).left > 600 and not has("Camera") and not has("Chrome"))
    picture("button-folder")
    tap(new)
    check("a tap opens it", has("Camera", "Chrome"))
    check("its apps are on the buttons' side", element("Chrome").right > 700)
    picture("button-folder-open")
    home()
    swipe_up(x, y)
    check("so does a swipe up from it", has("Camera", "Chrome"))
    home()
    drag(*middle("Clock"), x, y)
    check("an app dropped on it goes into it", CLOCK in folders_now()[new][1] and on_buttons() == [new])

    def opened():
        check("held over it, it opens", has("Camera", "Chrome"))
        picture("button-folder-held")

    drag_through(middle("Photos"), (x, y, 1.5), opened, (350, y - 250, 0.3))
    check("and the app can be dropped there", any("photos" in app for app in folders_now()[new][1]))


@test(animated=True)
def button_last_app():
    """The last app in a folder on a round button takes over the button"""
    new = text("new_folder")
    x, y = middle("Camera")
    drag(*middle("Chrome"), x, y)
    home()
    tap(new)
    drag(*middle("Chrome"), 300, 350)
    home()
    check("the other app is on the button", on_buttons() == [CAMERA] and element("Camera").left > 600)
    check("the one dragged out is in the list", element("Chrome").left < 600)
    restart()
    check("they stay after a restart", on_buttons() == [CAMERA] and has("Camera", "Chrome"))


@test(animated=True)
def button_order():
    """Putting apps and folders between round buttons, changing their order, and taking a folder off"""
    x, y = middle("Camera")
    step = button_step()
    drag(*folder_at("Google"), x, y - step)
    check("a folder goes on a round button", on_buttons() == [CAMERA, "Google"])
    home()
    drag_through(middle("Clock"), (x, y - step // 2, 0.6), lambda: picture("between-buttons"))
    check("an app goes between two", on_buttons() == [CAMERA, CLOCK, "Google"])
    drag(x, y, x, y - 2 * step - step // 2)
    check("the lowest one goes to the top", on_buttons() == [CLOCK, "Google", CAMERA])
    drag(x, y - step, x, y - step // 2 - step // 3 - step // 2)
    check("a folder let go of near its own place stays", on_buttons() == [CLOCK, "Google", CAMERA])
    drag(x, y - step, x, y)
    check("a folder dropped on an app goes back", on_buttons() == [CLOCK, "Google", CAMERA] and folders_now()["Google"][0] is None)
    restart()
    check("they stay after a restart", on_buttons() == [CLOCK, "Google", CAMERA])
    drag(*middle("Files"), x, y - 2 * step - step // 2 + 10)
    check("a fourth goes between too", len(on_buttons()) == 4)
    before = on_buttons()
    drag(*middle("Photos"), x, y - step // 2)
    check("a fifth doesn't", on_buttons() == before and has("Photos"))
    drag(x, y - before.index("Google") * step, 300, 700)
    check("a folder dragged off is back in the list", "Google" not in on_buttons() and folder_at("Google")[0] < 600)


@test(animated=True)
def button_nesting():
    """Folders go in and out of one on a round button, as in the list"""
    start_nested()
    x, y = middle("Camera")
    step = button_step()
    drag(*folder_at("Outer"), x, y - step)
    check("a folder brings the one in it", on_buttons() == [CAMERA, "Outer"] and folders_now()["Inner"][0] == "Outer")
    home()
    tap("Outer")
    check("which is there when it's open", has("Gmail", "Inner"))
    # Straight to it: the buttons are beside the folder.
    drag_through(middle("Inner"), (x, y, 0.6))
    check("dropped on an app's button, it goes back", folders_now()["Inner"][0] == "Outer" and on_buttons() == [CAMERA, "Outer"])
    home()
    tap("Outer")
    drag_through(middle("Inner"), (x, y - 2 * step, 0.6))
    check("dragged out, it can have a button of its own", folders_now()["Inner"][0] is None and on_buttons() == [CAMERA, "Outer", "Inner"])
    home()
    drag(x, y - 2 * step, x, y - step)
    check("dropped on another's button, it goes into that", folders_now()["Inner"][0] == "Outer" and on_buttons() == [CAMERA, "Outer"])
    home()
    drag(*folder_at("Other"), x, y - step)
    check("so does one from the list", folders_now()["Other"][0] == "Outer")


@test
def hiding():
    """Hiding an app by dragging it to the trash, and bringing it back"""
    def to_trash(name):
        # Above the one round button, with room for two more between them.
        drag(*middle(name), 940, 1723)

    # Only Clock is hidden then, so it's known when there are none.
    start_with(hidden_apps=NONE_HIDDEN)
    to_trash("Clock")
    check("dropped on the trash, an app asks what to do", has(text("hide_app"), text("app_info")))
    check("hiding is nearest to the trash", element(text("hide_app")).top > element(text("app_info")).top)
    picture("trash")
    back()
    check("Back leaves the app as it was", has("Clock") and not has(text("hide_app")))
    to_trash("Clock")
    tap(text("hide_app"))
    home()
    check("it's hidden", not has("Clock"))
    restart()
    check("it's still hidden after a restart", not has("Clock"))
    hidden_apps()
    wait_for("it's with the hidden apps", lambda: has("Clock"))
    to_trash("Clock")
    tap(text("unhide_app"))
    home()
    check("an unhidden app is back", has("Clock"))
    more_settings()
    swipe(EMPTY_X, 2000, EMPTY_X, 1400)
    check("without hidden apps, there's no button for them", not has(text("hidden_apps")))


@test(animated=True)
def hiding_in_folder():
    """A folder stays open as an app in it is dragged to the trash, whatever is picked there"""
    trash = 940, 1723

    def to_trash(name):
        drag(*middle(name), *trash)
        wait_for("it asks what to do", lambda: has(text("hide_app")))

    start_nested()
    tap_at(*folder_at("Other"))
    shown = set(names())
    app = next(name for name in names() if name != "Other")
    to_trash(app)
    picture("trash-from-folder")
    back()
    check("Back leaves the folder open, with the app", set(names()) == shown)
    to_trash(app)
    tap(text("hide_app"))
    check("once it's hidden, the folder is still open", set(names()) == shown - {app})
    picture("hidden-in-folder")
    back()
    check("Back closes it", has("Contacts"))

    tap_at(*folder_at("Outer"))
    tap("Inner")
    to_trash("Maps")
    back()
    check("so does one in a folder", has("Maps", "YouTube") and not has("Gmail"))
    to_trash("Maps")
    tap(text("hide_app"))
    check("with one app left, it unfolds, and the outer one is open", has("Gmail", "YouTube") and not has("Maps", "Inner"))
    picture("hidden-in-nested-folder")
    to_trash("Gmail")
    home()
    check("Home closes it all", has("Contacts") and not has("Gmail") and not has(text("hide_app")))


@test
def widgets():
    """Adding, resizing, moving and removing a widget"""
    def top(name):
        return element(name).top

    open_widgets()
    check("a long press opens the widgets", has(WIDGET))
    picture("widgets")
    tap(WIDGET)
    time.sleep(2)
    if in_front() != APP:
        back()
        raise Skipped("Android asks whether Sonet may add widgets. Add one by hand once, with Always allow ticked")
    home()
    first = top("Contacts")
    inside = first - 250

    long_press_widget(inside)
    wait_for("a long press on it shows its frame", lambda: has(text("remove_widget")))
    picture("widget-frame")
    home()
    resize_widget()
    home()
    check("its lower edge resizes it", '&quot;height&quot;' in saved("widgets") and top("Contacts") != first)

    before = saved("widgets")
    folder = folder_at("Google")[1]
    drag(540, top("Contacts") - 250, 540, folder + 120, hold=1.2)
    home()
    check("it moves below the folders", "bottom" in saved("widgets") and saved("widgets") != before)
    after = saved("widgets")
    restart()
    check("it's kept after a restart", saved("widgets") == after)
    picture("widget-moved")

    swipe(EMPTY_X, 1800, EMPTY_X, 600)
    long_press_widget(folder_at("Google")[1] + 300)
    tap(text("remove_widget"))
    time.sleep(1)
    check("it's removed", saved("widgets", "widgets") == "[]")


@test
def widget_snapping():
    """Resizing a widget, whose width always ends up at a snap point"""
    dp = 1080 / 411.43
    side = 20  # Beside a widget, in dp.
    full = 411.43 - 2 * side

    def size(what):
        """What's stored, in dp. None is the default."""
        found = re.search(rf"&quot;{what}&quot;:([\d.]+)", saved("widgets"))
        return float(found[1]) if found else None

    def drag_side(start, end):
        """Drags the handle at the widget's side from one width to another."""
        long_press_widget(element("Contacts").top - 350, x=300)
        x1, x2 = (round((side + w + 6) * dp) for w in (start, end))
        y = handle_y
        steps = "; ".join(f"input motionevent MOVE {round(x1 + (x2 - x1) * i / 6)} {y}" for i in range(1, 7))
        sh(f"input motionevent DOWN {x1} {y}; {steps}; input motionevent MOVE {x2} {y}; sleep .2; input motionevent UP {x2} {y}")
        settle(0.8)
        home()
        return size("width")

    more_settings()
    tap(text("search_button"))
    tap(text("search_tip_turn_on"))
    home()
    home()
    open_widgets()
    tap(WIDGET)
    time.sleep(2)
    if in_front() != APP:
        back()
        raise Skipped("Android asks whether Sonet may add widgets. Add one by hand once, with Always allow ticked")
    home()
    # The middle of the widget, between the top of the list and the first app.
    long_press_widget(element("Contacts").top - 350)
    handle_y = middle(text("remove_widget"))[1] + round(110 * dp)
    settle(0.5)
    check("the buttons at the side are gone meanwhile", not has("Camera") and not has(text("search")))
    picture("widget-resizing")
    home()
    check("they're back after", has("Camera") and has(text("search")))

    def near(value, expected):
        return value is not None and abs(value - expected) < 1.5

    width = drag_side(full, full / 2 + 10)
    check("it snaps to half the width", near(width, full / 2))
    picture("widget-half")
    check("let go of in between, it goes to the nearest", near(drag_side(width, 225), full / 2))
    width = drag_side(width, 265)
    check("it snaps to what clears the round buttons", 285 < width < 311)
    picture("widget-beside-buttons")
    button = element("Camera")
    check("it does clear them", (side + width) * dp < button.left)
    check("it snaps back to full width", drag_side(width, full - 10) is None)

    height = element("Contacts").top
    resize_widget(inside=350, by=120)
    check("its height can be changed", size("height") is not None and element("Contacts").top != height)
    resize_widget(inside=350, by=-108)
    check("it snaps back to its own height", size("height") is None)


@test
def clock_notifications():
    """The clock widget says how many notifications there are, and a tap on that opens them"""
    if device.AVD != "Big_phone":
        raise Skipped("Sonet only gets notification access on Big_phone")
    notification_access()

    def lines():
        """What the widget says below the time."""
        first = element("Contacts").top
        found = [e for e in screen() if 200 < e.top < first and e.name and re.search(r"\d", e.name) and ":" not in e.name]
        return [e.name for e in found]

    def count():
        said = next((re.match(r"(\d+) notifications?$", line) for line in lines() if "notification" in line), None)
        return int(said[1]) if said else 0

    def post(tag):
        sh(f"cmd notification post -t Test {tag} Hello")

    def put_away(tag):
        """Those from here can't be removed, only snoozed. For long: Android only allows 50 at once."""
        for key in set(re.findall(rf"key=(\S*\|{tag}\|\d+)", sh("dumpsys notification"))):
            sh(f"cmd notification snooze --for {365 * 24 * 3600000} '{key}'")

    open_widgets()
    tap(text("clock_widget"))
    time.sleep(1)
    check("it needs no permission", in_front() == APP)
    home()
    day = sh("date +%-d").strip()
    check("with Notifications off, there's the date", count() == 0 and any(day in line for line in lines()))
    preferences()
    tap(text("notification_dots"))
    home()
    time.sleep(1)
    before = count()
    # New each time, as snoozed ones stay away.
    tags = [f"sonet{int(time.time())}{n}" for n in "ab"]
    try:
        for n, tag in enumerate(tags, 1):
            post(tag)
            wait_for(f"it says there's {n} more", lambda: count() == before + n, 5)
        check(f"not the date too, but {lines()}", len(lines()) == 1)
        picture("clock-notifications")
        check("only there, not on each app", saved("launcher_preferences", "notifications_per_app") == "false")
        tap(lines()[0])
        wait_for("a tap opens the notifications", shade_open, 3)
        sh("cmd statusbar collapse")
        settle(1)
        put_away(tags[0])
        wait_for("it counts down as one goes", lambda: count() == before + 1, 5)
    finally:
        for tag in tags:
            put_away(tag)
    preferences()
    tap(text("notification_dots"))
    home()
    wait_for("the date is back with Notifications off", lambda: count() == 0 and any(day in line for line in lines()), 5)


def play(state, **extras):
    """Has the pretend player in debug builds play, pause or go: see TestPlayer.kt."""
    options = "".join(f" --e{'z' if isinstance(v, bool) else 'i' if isinstance(v, int) else 's'} {k} '{str(v).lower() if isinstance(v, bool) else v}'" for k, v in extras.items())
    sh(f"am broadcast -n {APP}/.TestPlayer --es state {state}{options}")


@test
def media_controls():
    """The clock with media controls: set up as something plays, one line or two, with notifications, and nothing without a player"""
    if device.AVD != "Big_phone":
        raise Skipped("Sonet only gets notification access on Big_phone")

    def lines():
        return placed_widgets()[0]["lines"]

    def with_date():
        return any(n.endswith(today) for n in names())

    def count():
        return any(re.match(r"\d+ notification", n) for n in names())

    # With the month: on the 2nd, "Section 2" ends the same way.
    today = sh("date '+%B %-d'").strip()
    start_with(widgets=own_clock("clock_media", 4))
    play("gone")
    wait_for("nothing about media as nothing plays", lambda: with_date() and not has(text("media_play")), 5)
    play("gone", sound=True)
    wait_for("without access, it's offered as something plays", lambda: any(text("media_set_up") in n for n in names()), 5)
    picture("media-set-up")
    tap(next(n for n in names() if text("media_set_up") in n))
    settle(0.6)
    check("a tap says why it needs access", has(text("media_access_reason")))
    picture("media-access")
    tap(text("notification_access_not_now"))
    wait_for("it's no longer offered after Not now", lambda: with_date() and not any(text("media_set_up") in n for n in names()), 5)
    play("gone")
    start_with(widgets=NO_WIDGETS)
    open_widgets()
    picture("media-in-list")
    tap(text("clock_media_widget"))
    settle(1)
    check("adding another one asks again", has(text("media_access_reason")))
    tap(text("notification_access_not_now"))
    start_with(widgets=own_clock("clock_media", 4))
    notification_access()

    try:
        play("playing", title="A song", artist="Someone")
        wait_for("it says what's playing, and not the date", lambda: has("A song · Someone") and not with_date(), 5)
        settle(0.5)
        picture("media-playing")
        tap(text("media_pause"))
        wait_for("it pauses, and stays", lambda: has(text("media_play")) and has("A song · Someone"), 5)
        tap(text("media_play"))
        wait_for("it plays on", lambda: has(text("media_pause")), 5)
        for button, told in ((text("media_next"), "next"), (text("media_previous"), "previous"), ("Like", "one")):
            tap(button)
            wait_for(f"it does what {button} says", lambda: any(f"Told {told}" in n for n in names()), 5)
        play("playing", title="An episode", artist="A podcast", podcast=True, cover=False)
        wait_for("an app's own button is there without a next", lambda: has("Skip ahead"), 5)
        play("playing", title="A song", artist="Someone")
        sh("cmd notification post -t Test sonetmedia Hello")
        preferences()
        tap(text("notification_dots"))
        home()
        wait_for("notifications are above them", lambda: count() and has(text("media_previous")), 5)
        picture("media-notifications")
        resize_widget(inside=150, by=-140)
        home()
        check("with three lines, they get one", lines() == 3 and count() and has(text("media_pause")) and has(text("media_next")) and not has(text("media_previous")))
        picture("media-three-lines")
        resize_widget(inside=150, by=-140)
        home()
        check("with two, there are no notifications", lines() == 2 and not count() and has(text("media_pause")) and not has(text("media_previous")))
        picture("media-two-lines")
        resize_widget(inside=150, by=-140)
        home()
        check(f"with one, only the time, not {lines()} with {names()[:8]}", lines() == 1 and not count() and not has(text("media_pause")))
    finally:
        play("gone")
    start_with(widgets=own_clock("clock_media", 4))
    wait_for("the date is back once the player is gone", lambda: with_date() and not any("A song" in n for n in names()), 5)
    start_with(widgets=own_clock(None, 4))
    play("playing", title="A song")
    time.sleep(1.5)
    check("the clock without media controls has none", with_date() and not any("A song" in n for n in names()))
    play("gone")


def own_clock(own, lines):
    """One of Sonet's own clocks at the top, that tall."""
    value = json.dumps([{"id": -2, "slot": "top", "lines": lines, **({"own": own} if own else {})}])
    return f'<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="widgets">{value.replace(chr(34), "&quot;")}</string></map>'


@test
def clock_menus():
    """With Long press actions on, holding the clock's time shows what the clock app offers, and its notifications the apps they're from"""
    def hold(e, x=None):
        x, y = x or (e.left + e.right) // 2, (e.top + e.bottom) // 2
        sh(f"input swipe {x} {y} {x} {y} 900")
        settle(0.8)

    def clock():
        return next(e for e in screen() if re.match(r"\d+:\d\d", e.name) and not e.clickable)

    start_with(widgets=own_clock(None, 2))
    hold(clock())
    check("with Long press actions off, it can be resized", has(text("remove_widget")))
    home()
    more_settings()
    tap(text("long_press_actions"))
    home()
    time_text = clock()
    hold(time_text)
    wait_for("the time shows what the clock app offers", lambda: has("Create timer") and not has("Photos") and not has(text("remove_widget")), 3)
    picture("clock-menu")
    tap("Create timer")
    wait_for("which opens it", lambda: "deskclock" in in_front(), 5)
    home()
    hold(time_text, x=850)
    check("beside the time, it can be resized", has(text("remove_widget")) and not has("Create timer"))
    home()
    first = element("Contacts").top
    x, y = (time_text.left + time_text.right) // 2, (time_text.top + time_text.bottom) // 2
    sh(f"input motionevent DOWN {x} {y}; sleep 1; " + "; ".join(f"input motionevent MOVE {x} {y + (first + 700 - y) * i // 8}" for i in range(1, 9)) + f"; sleep .3; input motionevent UP {x} {first + 700}")
    settle(1)
    check("dragged from the time, it moves, without the menu", clock().top > element("Contacts").top and has("Photos") and not has("Create timer"))

    if device.AVD != "Big_phone":
        return
    start_with(widgets='<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="widgets">[{&quot;id&quot;:-3,&quot;slot&quot;:&quot;top&quot;}]</string></map>')
    notification_access()
    preferences()
    tap(text("notification_dots"))
    more_settings()
    tap(text("long_press_actions"))
    home()
    count = wait_for("there are notifications", lambda: next((e for e in screen() if re.match(r"\d+ notification", e.name)), None), 5)
    hold(count)
    if has(text("remove_widget")):
        # None of them are from an app that can be opened, as those the tests post aren't.
        home()
        return
    app = wait_for("the notifications show the apps they're from", lambda: not has("Photos") and next((e.name for e in screen() if e.clickable and e.name and e.name != count.name), None), 3)
    picture("clock-notifications-menu")
    tap(app)
    wait_for(f"{app} opens", lambda: in_front() != APP, 5)
    home()


@test
def notifications_per_app():
    """Notifications per app turns on notifications too, after asking for access"""
    if device.AVD != "Big_phone":
        raise Skipped("Sonet only gets notification access on Big_phone")

    def on(name):
        return element(text(name)).checked

    def in_file(key):
        return saved("launcher_preferences", key)

    more_settings()
    check("it's off at first", on("notifications_per_app") is False)
    tap(text("notifications_per_app"))
    wait_for("it explains why it needs access", lambda: has(text("notification_access_reason")), 3)
    picture("notification-access")
    tap(text("notification_access_not_now"))
    check("it stays off without", on("notifications_per_app") is False and in_file("notifications_per_app") != "true")
    home()

    notification_access()
    more_settings()
    tap(text("notifications_per_app"))
    wait_for("it turns on both", lambda: in_file("notifications_per_app") == in_file("notification_dots") == "true", 3)
    check("it shows as on", on("notifications_per_app") is True)
    picture("settings-page")
    preferences()
    check("Notifications is on too", on("notification_dots") is True)
    tap(text("notification_dots"))
    next_page(2)
    check("without Notifications, it's off", on("notifications_per_app") is False)
    tap(text("notifications_per_app"))
    tap(text("notifications_per_app"))
    wait_for("it can be turned off by itself", lambda: in_file("notifications_per_app") == "false" and in_file("notification_dots") == "true", 3)


@test
def own_widgets_on_top():
    """A tap on one of Sonet's own widgets puts it at the very top, four lines tall"""
    def placed():
        """From the top: each widget's place, which one it is if it isn't the plain clock, and its lines."""
        return [(w["slot"], w.get("own"), w["lines"]) for w in placed_widgets()]

    def add(name):
        # From the preferences, a widget goes to the bottom.
        preferences()
        next_page()
        tap(text(name))
        time.sleep(1)
        home()

    media, clock = ("top", "clock_media", 4), ("top", None, 4)
    if device.AVD == "Big_phone":
        notification_access()
        add("clock_media_widget")
        check("the one with media controls goes to the top", placed() == [media])
        add("clock_widget")
        check("another goes above it", placed() == [clock, media])
    start_with(widgets=NO_WIDGETS)
    add("clock_widget")
    check("so does the first", placed() == [clock])
    picture("own-widgets-on-top")


def pair(split=None, clock="", media=""):
    """Sonet's clock and the one with media controls at the top, side by side with a [split]."""
    beside = "" if split is None else f', "split": {split}'
    value = f'[{{"id": -2, "slot": "top"{clock}}}, {{"id": -3, "slot": "top", "own": "clock_media", "lines": 2{media}{beside}}}]'
    return f'<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="widgets">{value.replace(chr(34), "&quot;")}</string></map>'


def placed_widgets():
    return json.loads(saved("widgets", "widgets") or "[]")


def in_widgets(top=0.5):
    """How far down the widgets at the top reach: a part of the way from the start to the first app."""
    clock = next(e for e in screen() if ":" in e.name and e.top > 100)
    return int(clock.top + (clock.bottom - clock.top) * top)


@test(animated=True)
def side_by_side():
    """Two widgets in a row: dragging one beside another, changing places, resizing both, and apart again"""
    def order():
        return [("media" if "own" in w else "clock", "split" in w) for w in placed_widgets()]

    start_with(widgets=pair(clock=', "width": 250'))
    # To the top first, where the list may have to scroll.
    drag_through((800, element("Contacts").top - 200), (950, 200, 1.5), lambda: (950, 200), lambda: None,
                 (950, 330, 0.8), lambda: picture("side-by-side-line"))
    check("a widget dragged to the end of another goes beside it", order() == [("clock", False), ("media", True)])
    picture("side-by-side")

    y = in_widgets()
    before = placed_widgets()[1]["split"]
    long_press_widget(y, x=300)
    # The handle between them.
    handle = round((20 + (411.43 - 40 - 12) * before + 6) * 1080 / 411.43)
    sh(f"input swipe {handle} {y} {handle + 200} {y} 600")
    settle(0.8)
    picture("side-by-side-resized")
    home()
    check("the handle between them resizes both", placed_widgets()[1]["split"] > before)

    restart()
    split = placed_widgets()[1]["split"]
    drag(300, in_widgets(), 1000, in_widgets())
    check("they change places, and keep their widths",
          order() == [("media", False), ("clock", True)] and abs(placed_widgets()[1]["split"] - (1 - split)) < 0.01)
    contacts = middle("Contacts")
    drag(*contacts, 540, in_widgets(0) - 60)
    check("an app doesn't come between them", order() == [("media", False), ("clock", True)])

    start_with(widgets=pair(0.5, clock=', "width": 250'))
    drag(800, in_widgets(), 540, element("Contacts").top - 50)
    check("dragged below, it's by itself, and the other is as wide as before",
          order() == [("clock", False), ("media", False)] and placed_widgets()[0]["width"] == 250)
    start_with(widgets=pair(0.5))
    long_press_widget(in_widgets(), x=300)
    tap(text("remove_widget"))
    time.sleep(1)
    check("removing one leaves the other by itself", order() == [("media", False)])


@test(animated=True)
def side_by_side_new():
    """A new widget dragged from the sheet to the side of another, and one that's too wide for it"""
    def drag_new(name, x):
        """From the sheet, held at [x] beside the clock."""
        at = in_widgets()
        preferences()
        next_page()
        drag_through(middle(name), (540, 900, 0.8), (x, at, 0.8), lambda: picture("side-by-side-new-" + name.split()[0].lower()))
        time.sleep(2)
        if in_front() != APP:
            back()
            raise Skipped("Android asks whether Sonet may add widgets. Add one by hand once, with Always allow ticked")
        home()

    clock_only = pair().replace(", {&quot;id&quot;: -3, &quot;slot&quot;: &quot;top&quot;, &quot;own&quot;: &quot;clock_media&quot;, &quot;lines&quot;: 2}", "")
    start_with(widgets=clock_only)
    drag_new(text("clock_media_widget"), 150)
    check("it goes before the clock", [w.get("own") for w in placed_widgets()] == ["clock_media", None] and "split" in placed_widgets()[1])
    picture("side-by-side-new")

    start_with(widgets=clock_only)
    drag_new("Calendar month view", 950)
    check("one that's too wide goes below the clock", len(placed_widgets()) == 2 and placed_widgets()[0]["id"] == -2 and "split" not in placed_widgets()[1])


@test(animated=True)
def side_by_side_right_to_left():
    """Two widgets in a row in a language written from right to left: the first one is on the right"""
    start_with(widgets=pair(0.4))
    device.language("ar")
    restart()
    clock = next(e for e in screen() if ":" in e.name and e.top > 100)
    check("the first one is on the right", clock.left > 540)
    y = in_widgets()
    long_press_widget(y, x=900)
    handle = 1080 - round((20 + (411.43 - 40 - 12) * placed_widgets()[1]["split"] + 6) * 1080 / 411.43)
    sh(f"input swipe {handle} {y} {handle - 150} {y} 600")
    settle(0.8)
    picture("side-by-side-right-to-left")
    home()
    check("the handle follows the finger", placed_widgets()[1]["split"] > 0.45)
    drag(900, in_widgets(), 80, in_widgets())
    check("dragged to the left, it goes last", [w.get("own") for w in placed_widgets()] == ["clock_media", None])


@test
def clock_widget():
    """Sonet's own widget: first in the list, with the time and date as the language has them"""
    def texts():
        """What the widget says: the time, and the date below it."""
        first = element("Contacts").top
        # Not the widget itself, which can be tapped and is named by both.
        return sorted((e for e in screen() if e.top < first and e.name and not e.clickable and re.search(r"\d", e.name)), key=lambda e: e.top)

    name = text("clock_widget")
    open_widgets()
    check("Sonet's own are the first ones", [e.name for e in screen() if e.name in (name, text("clock_media_widget"), WIDGET)][:2] == [text("clock_media_widget"), name])
    tap(name)
    time.sleep(1)
    check("it needs no permission", in_front() == APP)
    home()
    day = sh("date +%-d").strip()
    clock, date = texts()
    check("the time is on the left", ":" in clock.name and clock.left < 200)
    check("the date is below it", date.name.endswith(f" {day}") and date.top >= clock.bottom - 10 and abs(date.left - clock.left) < 30)
    picture("clock-widget")
    # It opens where it was last, if it's not asked for anything else.
    sh("am start -a android.intent.action.SHOW_TIMERS -p com.google.android.deskclock")
    time.sleep(1.5)
    home()
    tap(clock.name)
    wait_for("a tap opens the clock app", lambda: "deskclock" in in_front(), 5)
    wait_for("where it has the time", lambda: any(n.get("selected") == "true" and "World Clock" in (n.get("text"), n.get("content-desc")) for n in device.read_screen().iter("node")), 5)
    home()

    device.language("fi")
    restart()
    clock, date = texts()
    check("both follow the language", "." in clock.name and re.search(rf" {day}\. \w+kuuta$", date.name))
    device.language("ar")
    restart()
    clock, date = texts()
    check("they're on the right in one written from right to left", ":" in clock.name and day in date.name and clock.right > 900 and date.right > 900)
    picture("clock-widget-right-to-left")
    device.language(LANGUAGE)
    restart()

    def digits():
        """How tall the time is, in pixels."""
        clock = texts()[0]
        return clock.bottom - clock.top

    check("a new one is four lines tall", placed_widgets()[0]["lines"] == 4)
    resize_widget(inside=150, by=-280)
    home()
    usual = digits()
    check("one of two lines still has the date", placed_widgets()[0]["lines"] == 2 and len(texts()) == 2)
    resize_widget(inside=150, by=-140)
    home()
    left = texts()
    check("without room for it, there's no date", len(left) == 1 and ":" in left[0].name)
    picture("clock-widget-short")
    resize_widget(inside=150, by=140)
    home()
    check("it's back when there's room again", len(texts()) == 2 and digits() == usual)
    resize_widget(inside=150, by=140)
    home()
    check("a taller one has a larger time", digits() > usual * 1.3 and len(texts()) == 2)
    picture("clock-widget-massive")

    def is_centered():
        return all(abs((e.left + e.right) / 2 - 540) < 20 for e in texts())

    check("it's not centered with the apps at the side", not is_centered())
    preferences()
    tap(text("app_list_style_left"))
    settle(0.5)
    home()
    # Those have more space beside them without icons.
    name = next(e for e in screen() if e.name == "Contacts" and not e.clickable)
    check("without icons, it's in line with the app names", all(abs(e.left - name.left) <= 2 for e in texts()))
    picture("clock-widget-left")
    preferences()
    tap(text("app_list_style_centered"))
    settle(0.5)
    home()
    check("it's centered when they are", is_centered())
    picture("clock-widget-centered")
    restart()
    check("it still is after a restart", is_centered())
    resize_widget(inside=150, by=-350)
    home()
    check("also without the date", len(texts()) == 1 and is_centered())


@test(animated=True)
def lock():
    """Locking the home screen, what a long press shows then, also without animations, what it prevents, and unlocking"""
    x, y = EMPTY_X, 400

    def locked():
        return saved("launcher_preferences", "locked") == "true"

    def around():
        """What's on the screen around the finger."""
        raw = adb("exec-out", "screencap")
        width, height = (int.from_bytes(raw[i:i + 4], "little") for i in (0, 4))
        start = len(raw) - width * height * 4
        return [raw[start + (row * width + x - 150) * 4:start + (row * width + x + 150) * 4] for row in range(y - 150, y + 150)]

    preferences()
    tap(text("lock"))
    check("it explains itself first", has(text("lock_title"), text("lock_down")))
    picture("lock")
    tap(text("lock_down"))
    wait_for("it locks", locked)
    home()

    with device.without_animations():
        restart()
        check("it's still locked after a restart", locked())
        before = around()
        sh(f"input motionevent DOWN {x} {y}")
        try:
            time.sleep(1)
            check("nothing shows at first", around() == before)
            wait_for("then it does", lambda: around() != before, 2)
            picture("lock-ripples")
        finally:
            sh(f"input motionevent UP {x} {y}")
        wait_for("it goes when the finger lifts", lambda: around() == before, 3)
        check("letting go early doesn't open the preferences", at_home())

    press_empty()
    check("a long press doesn't open the preferences", at_home())
    before = names()
    # Upwards, as down opens the notification shade.
    drag(*middle("Clock"), *middle("Chrome"))
    home()
    check("apps can't be moved", names() == before)
    tap_at(*folder_at("Google"))
    check("folders still open", has("Gmail"))
    home()
    press_empty(5.6)
    tap(text("unlock"))
    wait_for("a press of 5 seconds unlocks it", lambda: not locked())
    home()
    press_empty()
    check("then a long press opens the preferences again", not at_home())


@test
def solid_colors():
    """The menu of plain colors: it closes when one is picked, which is tried out, and with Back or a tap beside it"""
    colors, white, black, choose = text("solid_colors"), text("color_white"), text("color_black"), text("set_wallpaper")
    preferences()
    tap(colors)
    wait_for("the colors open", lambda: has(white) and has(black))
    picture("solid-colors")
    back()
    wait_for("Back closes only the colors", lambda: not has(white) and has(colors))
    tap(colors)
    wait_for("they open again", lambda: has(white))
    sh("input tap 1000 500")
    wait_for("a tap beside them closes only them", lambda: not has(white) and has(colors))
    check("nothing is picked yet", not has(choose))
    tap(colors)
    wait_for("they open once more", lambda: has(white))
    tap(white)
    wait_for("picking one closes them, and tries it out", lambda: not has(black) and has(choose))
    picture("solid-colors-picked")
    tap(text("cancel"))
    wait_for("Cancel puts the wallpaper back", lambda: not has(choose))


@test(animated=True)
def wallpapers():
    """All the wallpapers are in view, one can be tried out, and a swipe across them changes the page"""
    preferences()
    colors, more = element(text("solid_colors")), element(text("more_wallpapers"))
    pictures = [element(name) for name in ("Violet", "Blue", "Green", "Amber", "Teal", "Plum", "Ice", "Peach")]
    tiles = [colors, *pictures, more]
    check("they're on two rows, as long as each other", [sum(e.top == top for e in tiles) for top in sorted({e.top for e in tiles})] == [5, 5])
    check("they're as far from both edges", abs(colors.left - (1080 - more.right)) <= 3)
    check("they're above the preferences", more.bottom < element(text("app_list_style_left")).top)
    tap("Ice")
    wait_for("one is tried out", lambda: has(text("set_wallpaper")))
    picture("wallpaper-tried")
    check("the choices for it are below them", element(text("set_wallpaper")).top > more.bottom)
    tap(text("cancel"))
    wait_for("Cancel puts the wallpaper back", lambda: not has(text("set_wallpaper")))
    y = (more.top + more.bottom) // 2
    swipe(900, y, 300, y)
    check("a swipe across them goes to the widgets", has(WIDGET))


@test
def preferences_kept():
    """Every launcher preference: it changes, and is kept after a restart"""
    def value(key):
        return saved("launcher_preferences", key)

    for label, style in (("colored_icons", "LeftWithColoredIcons"), ("app_list_style_left", "Left"), ("app_list_style_centered", "Centered"), ("app_list_style_left_with_icons", "LeftWithIcons")):
        preferences()
        tap(text(label))
        wait_for(f"{text(label)} is saved", lambda: value("app_list_style") == style)
        home()
        picture(f"style-{style}")
    preferences()
    shape = value("icon_shape")
    tap(text("icon_shape"))
    wait_for("Icon shape changes", lambda: value("icon_shape") != shape)

    def toggles():
        """All of them, from the start of the page and from its end: there isn't room for all at once."""
        def shown():
            return {e.name: e.checked for e in screen() if e.checked is not None and e.clickable}

        preferences()
        next_page(2)
        first = shown()
        swipe(EMPTY_X, 2000, EMPTY_X, 1700)
        return {**first, **shown()}

    at_start = [text(t) for t in ("high_contrast_text", "strong_overlay", "status_bar")]
    # Folder swipe last, as it hides another.
    at_end = [text(t) for t in ("last_folder_swipe", "swipe_down", "search_button", "long_press_actions", "folder_swipe")]
    labels = at_start + at_end
    before = toggles()
    check("every toggle is on the page", all(label in before for label in labels))
    preferences()
    next_page(2)
    for label in at_start:
        tap(label)
    swipe(EMPTY_X, 2000, EMPTY_X, 1700)
    for label in at_end:
        tap(label)
        if label == text("search_button"):
            # With so few apps, it's asked about first.
            tap(text("search_tip_turn_on"))
    settle(0.5)
    expected = {label: not before[label] for label in labels if label != text("last_folder_swipe")}

    def as_expected():
        now = toggles()
        return all(now.get(label) == on for label, on in expected.items())

    check("every toggle changes", as_expected())
    home()
    picture("toggles-changed")
    all_saved = saved("launcher_preferences")
    restart()
    check("they're still saved after a restart", saved("launcher_preferences") == all_saved)
    check("the toggles show what was saved after a restart", as_expected())


@test
def search():
    """Searching for apps: with its button, and by typing on a keyboard, also without the button"""
    def field():
        """What's typed, if search is open."""
        return next((n.get("text") for n in device.read_screen().iter("node") if n.get("class") == "android.widget.EditText" and n.get("package") == APP), None)

    def types(*keys):
        press(*keys)
        return field()

    check("there's no button at first", not has(text("search")))
    # One right after another, before the field is there.
    sh("input keyevent KEYCODE_C KEYCODE_A KEYCODE_L")
    wait_for("typing opens search with all of it", lambda: (field() or "").lower() == "cal", 3)
    check("it finds the app", has("Calendar"))
    check("it doesn't find others", not has("Chrome"))
    picture("search-typed")
    check("typing goes on at the end", (types("DEL", "M") or "").lower() == "cam")
    check("it finds apps on round buttons", has("Camera"))
    press("ESCAPE")
    wait_for("Escape closes it", lambda: at_home() and field() is None, 3)
    press("P", "S")
    check("initials find an app in a folder", has("Play Store"))
    press("Q", "Q")
    check("it says when there's nothing", has(text("no_apps_found")))
    press("ENTER")
    check("Enter does nothing then", field() is not None)
    home()
    check("Home closes it", at_home() and field() is None)

    press("M", "A", "DPAD_DOWN")
    selects("Maps")
    press("DPAD_DOWN")
    selects("Gmail")
    picture("search-selected")
    home()
    press("C", "L", "O", "ENTER")
    wait_for("Enter opens the first one", lambda: "deskclock" in in_front(), 5)
    home()

    preferences()
    press("C")
    check("typing doesn't open it in the preferences", field() is None)
    more_settings()
    tap(text("search_button"))
    wait_for("search is asked about, with only a few apps", lambda: has(text("search_tip_title")), 3)
    picture("search-tip")
    tap(text("search_tip_keep_off"))
    check("it stays off", saved("launcher_preferences", "search") != "true" and element(text("search_button")).checked is False)
    tap(text("search_button"))
    wait_for("it's asked again, as it was kept off", lambda: has(text("search_tip_title")), 3)
    tap(text("search_tip_turn_on"))
    home()
    wait_for("its button shows", lambda: has(text("search")), 3)
    more_settings()
    tap(text("search_button"))
    home()
    check("it can be turned off", not has(text("search")))
    more_settings()
    tap(text("search_button"))
    home()
    wait_for("it isn't asked again once it has been on", lambda: has(text("search")) and not has(text("search_tip_title")), 3)
    picture("search-button")
    tap(text("search"))
    check("the button opens it, empty", field() is not None and has(text("search_apps")))
    sh("input text playstore")
    wait_for("spaces don't matter", lambda: has("Play Store"), 3)
    picture("search-open")
    home()
    wait_for("the button is back", lambda: has(text("search")), 3)


@test(animated=True)
def search_swipe():
    """Swiping up from the search button: it follows the finger, and opens search or goes back"""
    def is_open():
        return any(n.get("class") == "android.widget.EditText" and n.get("package") == APP for n in device.read_screen().iter("node"))

    def moves(*ys):
        sh("; ".join(f"input motionevent MOVE {x} {y}" for y in ys))

    more_settings()
    tap(text("search_button"))
    tap(text("search_tip_turn_on"))
    home()
    x, y = middle(text("search"))

    sh(f"input motionevent DOWN {x} {y}")
    try:
        moves(y - 60, y - 300, y - 700)
        time.sleep(0.3)
        check("it isn't open before it's let go of", not is_open())
        # Its middle stays under the finger, but for how far that moved before it counted as a swipe.
        button = element(text("search"))
        check("the button is where the finger is", abs((button.top + button.bottom) / 2 - (y - 700)) < 60)
        picture("search-swipe")
        # Slowing down, as a finger does: its speed counts too.
        moves(y - 300, y - 100, y - 40, y - 24, y - 20, y - 20)
        time.sleep(0.2)
    finally:
        sh(f"input motionevent UP {x} {y - 20}")
    time.sleep(0.8)
    check("let go of back where it started, it doesn't open", not is_open() and middle(text("search")) == (x, y))

    swipe(x, y, x, y - 700, 0.3)
    wait_for("a swipe up opens it", is_open, 3)
    press("ESCAPE")
    wait_for("Escape closes it", lambda: not is_open() and has(text("search")), 3)
    swipe(x, y, x, y + 200, 0.3)
    check("a swipe down doesn't open it", not is_open())
    home()
    tap(text("search"))
    check("a tap still does", is_open())

    sh("input motionevent DOWN 540 1200")
    try:
        wait_for("touching beside the results closes it, before letting go", lambda: not is_open(), 3)
    finally:
        sh("input motionevent UP 540 1200")
    check("the touch does nothing else", at_home())

    tap("Google")
    tap(text("search"))
    check("it opens over a folder", is_open())
    # From the edge, where a touch may be the start of this. The first swipe only hides the keyboard.
    swipe(3, 1200, 500, 1200, 0.2)
    time.sleep(1)
    check("swiping back first leaves it open", is_open())
    swipe(3, 1200, 500, 1200, 0.2)
    wait_for("swiping back closes it", lambda: not is_open(), 3)
    check("the folder stays open", has("Gmail"))
    home()


@test
def quick_settings():
    """Swiping down for the notification shade, with Quick settings swipe on and off"""
    try:
        swipe(EMPTY_X, 900, EMPTY_X, 1500)
        wait_for("a swipe down opens the shade", shade_open, 3)
        sh("cmd statusbar collapse")
        time.sleep(0.8)
        more_settings()
        tap(text("swipe_down"))
        home()
        swipe(EMPTY_X, 900, EMPTY_X, 1500)
        time.sleep(0.5)
        check("a swipe down doesn't open the shade when it's off", not shade_open())
    finally:
        sh("cmd statusbar collapse")


@test
def sheet_on_its_side():
    """The preferences fit above the page dots, also with the phone on its side"""
    def fit():
        # The dots aren't read out, but About Sonet is in line with them.
        return element(text("font")).bottom <= element(text("about")).top

    preferences()
    check("they fit", fit())
    home()
    with on_its_side():
        device.open_preferences()
        time.sleep(1)
        check("they fit on its side", fit())
        picture("sheet-on-its-side")
        home()


@test
def sheet_buttons():
    """About Sonet is in the sheet's bottom corner, on the settings' page only"""
    preferences()
    picture("sheet")
    about = element(text("about"))
    check("About is in the bottom right corner", about.left > 1080 * 3 // 4 and about.top > 2400 * 3 // 4)
    swipe(1000, about.top, 100, about.top)
    settle(0.5)
    picture("sheet-widgets")
    check("About isn't on the widgets page", not has(text("about")))
    swipe(100, about.top, 1000, about.top)
    settle(0.5)
    check("but it is when back on the first", has(text("about")))
    home()


@test
def licenses():
    """The open-source licenses: each is collapsed at first, its name stays at the top while it's read, and closing them goes back to About"""
    preferences()
    tap(text("about"))
    settle(0.5)
    tap(text("licenses"))
    settle(0.8)
    picture("licenses")
    everything = ["AndroidX and Jetpack Compose", "Kotlin", "Google Sans Flex", "Manrope", "JetBrains Mono"]
    check("everything is on the first screen, collapsed", all(has(name) for name in everything) and not any("©" in e.name for e in screen()))
    check("what's behind isn't read out", not has(text("github")))
    tap("Google Sans Flex")
    settle(0.5)
    picture("licenses-open")
    check("one expands to its copyright", any("The Google Sans Flex Authors" in e.name for e in screen()))
    for _ in range(2):
        swipe(540, 1900, 540, 700)
    # Until it's still: a tap before that only stops it.
    time.sleep(1.5)
    picture("licenses-scrolled")
    name = element("Google Sans Flex")
    check("its name stays at the top", name.top < 500 and not has("Kotlin"))
    tap("Google Sans Flex")
    settle(0.8)
    check("it collapses from there, with the next ones below it", has("Manrope") and not any("Font Software" in e.name for e in screen()))
    picture("licenses-collapsed")
    sh("input keyevent BACK")
    settle(0.8)
    wait_for("back goes to About", lambda: has(text("github")) and not has("Manrope"), 3)
    tap(text("licenses"))
    settle(0.8)
    tap(text("close"))
    settle(0.8)
    wait_for("and so does closing it", lambda: has(text("github")) and not has("Manrope"), 3)
    tap(text("licenses"))
    settle(0.8)
    swipe(540, 900, 540, 2200)
    wait_for("and swiping it down", lambda: has(text("github")) and not has("Manrope"), 3)
    home()


@test
def font_sliders():
    """Google Sans Flex has sliders for its roundness and width, which change it right away, and are kept"""
    def look():
        return saved("launcher_preferences", "google_sans_roundness"), saved("launcher_preferences", "google_sans_width")

    def slide(name, to):
        """To its start or end, from the middle. What's read out is a little wider than its track."""
        e = element(text(name))
        y, x = (e.top + e.bottom) // 2, e.right - 45 if to == "end" else e.left + 45
        sh(f"input tap {(e.left + e.right) // 2} {y}")
        swipe((e.left + e.right) // 2, y, x, y, seconds=0.6)
        sh(f"input tap {x} {y}")
        settle(0.5)

    preferences()
    tap(text("font"))
    time.sleep(0.5)
    if not has(text("font_google_sans_flex")):
        raise Skipped("it's the phone's own font")
    check("there are no sliders for the phone's own font", not has(text("font_width")))
    # Only what's in the window on top can be found, and the sliders have their own.
    flex, serif = middle(text("font_google_sans_flex")), middle(text("font_serif"))
    tap(text("font_google_sans_flex"))
    wait_for("picking it brings in its sliders", lambda: has(text("font_roundness")) and has(text("font_width")), 3)
    picture("font-sliders")
    slide("font_roundness", "start")
    slide("font_width", "end")
    wait_for("they're saved", lambda: look() == ("0", "125"), 3)
    picture("font-sliders-wide")
    sh("input keyevent BACK")
    wait_for("Back closes them, and not the menu", lambda: not has(text("font_width")) and has(text("font_serif")), 3)
    tap(text("font_google_sans_flex"))
    wait_for("tapping the font opens them again", lambda: has(text("font_width")), 3)
    for where, at in (("on the font", flex), ("on another font", serif), ("outside the menu", (540, 300))):
        tap_at(*at)
        wait_for(f"a tap {where} closes only the sliders", lambda: not has(text("font_width")) and has(text("font_serif")), 3)
        check("the font stays picked", saved("launcher_preferences", "font") == "GoogleSansFlex")
        tap_at(*flex)
        wait_for("the sliders are open again", lambda: has(text("font_width")), 3)
    sh("input keyevent BACK")
    wait_for("the sliders are closed", lambda: has(text("font_serif")), 3)
    tap(text("font_serif"))
    wait_for("another font is picked", lambda: saved("launcher_preferences", "font") == "Serif", 3)
    check("the menu stays open, without sliders", has(text("font_manrope")) and not has(text("font_width")))
    tap(text("font_google_sans_flex"))
    wait_for("they come back with it", lambda: has(text("font_width")), 3)
    sh("input keyevent BACK; sleep 0.5; input keyevent BACK")
    wait_for("Back twice closes both, and not the preferences", lambda: not has(text("font_manrope")) and has(text("font")), 3)
    tap(text("font"))
    time.sleep(0.5)
    check("they aren't there when the menu opens", not has(text("font_width")) and has(text("font_serif")))
    picture("font-menu-adjustable")
    tap(text("font_google_sans_flex"))
    wait_for("until the font is tapped", lambda: has(text("font_width")), 3)
    slide("font_width", "start")
    home()
    restart()
    home()
    check("they're kept after a restart", look() == ("0", "75") and saved("launcher_preferences", "font") == "GoogleSansFlex")
    picture("font-narrow")


@test
def fonts():
    """Picking each font, which stays picked in a language it isn't for, and no button where there's only the phone's own"""
    def open_menu():
        preferences()
        tap(text("font"))
        time.sleep(0.5)

    names = {"GoogleSansFlex": "font_google_sans_flex", "Serif": "font_serif", "JetBrainsMono": "font_jetbrains_mono", "Manrope": "font_manrope", "System": "font_system"}
    for font, name in names.items():
        open_menu()
        # It's left out where it's the phone's own, and stays open for its sliders.
        if font == "GoogleSansFlex" and not has(text(name)):
            home()
            continue
        if font == "Serif":
            picture("font-menu")
        tap(text(name))
        wait_for(f"{font} is saved", lambda: saved("launcher_preferences", "font") == font, 3)
        if font != "GoogleSansFlex":
            check("the menu stays open, to try another", has(text("font_jetbrains_mono")))
            sh("input keyevent BACK")
            wait_for("Back closes it, and the preferences stay open", lambda: not has(text("font_jetbrains_mono")) and has(text("font")), 3)
        home()
        picture(f"font-{font.lower()}")
    open_menu()
    tap(text("font_manrope"))
    home()
    try:
        # Only the phone's own and the one with serifs are for Japanese.
        device.language("ja")
        device.open_preferences()
        time.sleep(1)
        tap(text("font", "values-ja"))
        time.sleep(0.5)
        check("only those for the language are in the menu", has(text("font_serif", "values-ja")) and not has(text("font_manrope")))
        picture("font-menu-ja")
        tap(text("font_serif", "values-ja"))
        home()
        picture("font-serif-ja")
        # Sonet isn't in Arabic, so its text is in English, but apps' names are.
        device.language("ar")
        preferences()
        check("without a choice, there's no button", has(text("lock")) and not has(text("font")))
        home()
        picture("font-ar")
    finally:
        device.language("")
    check("what's picked stays picked", saved("launcher_preferences", "font") == "Serif")


@test(animated=True)
def sheet_scrolling():
    """Scrolling a page of the preferences to its top doesn't close them, and a swipe down from there does"""
    preferences()
    dots = middle(text("about"))[1]
    for page, at_top in (("widgets", WIDGET), ("settings", text("high_contrast_text"))):
        tap_at(540, dots)
        settle(1)
        for seconds in (0.15, 0.6):
            swipe(EMPTY_X, 2000, EMPTY_X, 1700)
            swipe(EMPTY_X, 1400, EMPTY_X, 2250, seconds)
            time.sleep(0.5)
            check(f"scrolling the {page} to their top leaves them open ({seconds} s)", has(at_top))
    swipe(EMPTY_X, 1400, EMPTY_X, 2250)
    wait_for("a swipe down from the top closes them", lambda: at_home() and not has(text("high_contrast_text")), 3)


@test
def sheet_page():
    """The sheet opens on the page it was just closed on, but only for a while"""
    more_settings()
    home()
    press_empty()
    check("right after closing, it's the same page", has(text("swipe_down")) and not has(text("about")))
    preferences()
    home()
    press_empty()
    check("also if that's the preferences", has(text("about")))
    home()
    time.sleep(10)
    press_empty()
    check("after a while, it's the first one", has(text("about")) and not has(text("swipe_down")))


@test
def labels():
    """Everything that can be tapped has a name for a screen reader"""
    def named(where):
        unnamed = [e[1:5] for e in screen() if e.clickable and not e.name]
        check(f"everything has a name in {where}; not at {unnamed}", not unnamed)

    named("the home screen")
    tap_at(*folder_at("Google"))
    named("a folder")
    home()
    open_widgets()
    named("the widgets")
    preferences()
    named("the preferences")
    next_page(2)
    named("the rest of the preferences")
    hidden_apps()
    settle(0.5)
    named("the hidden apps")
    home()
    preferences()
    tap(text("about"))
    named("About")


@test
def languages():
    """The last page of the preferences in every language, with all of its text"""
    folders = sorted(p.parent.name for p in (ROOT / "app/src/main/res").glob("values-*/strings.xml"))
    check("there are languages", folders)

    def translated(name, folder):
        """British English only has what differs."""
        try:
            return text(name, folder)
        except LookupError:
            return text(name)

    preferences()
    at = 540, middle(text("about"))[1]
    back()
    for folder in folders:
        tag = folder.removeprefix("values-").replace("-r", "-")
        device.language({"in": "id", "iw": "he"}.get(tag, tag))
        sh(f"am start -n {APP}/.PreferencesActivity")
        settle(1)
        for _ in range(2):
            tap_at(*at)
            settle(0.6)
        now = names()
        missing = [t for t in ("high_contrast_text", "status_bar", "notifications_per_app", "folder_swipe", "last_folder_swipe", "swipe_down", "search_button", "long_press_actions") if translated(t, folder) not in now]
        if missing:
            # The first try after a change of language may come too early.
            sh(f"am start -n {APP}/.PreferencesActivity")
            time.sleep(1.5)
            for _ in range(2):
                tap_at(*at)
                time.sleep(0.6)
            now = names()
            missing = [t for t in missing if translated(t, folder) not in now]
        check(f"{folder} has its own text for {missing}", not missing)
        picture(f"language-{tag}")
        back()


@test(animated=True)
def right_to_left():
    """Dragging, a folder's name and resizing a widget in a language written from right to left"""
    device.language("ar")
    restart()
    translation = "values-ar" if (ROOT / "app/src/main/res/values-ar/strings.xml").exists() else "values"
    check("apps are on the right", element("Chrome").right > 700)
    picture("right-to-left")
    preferences()
    picture("right-to-left-sheet")
    check("About is in the bottom left corner", element(text("about", translation)).right < 1080 // 4)
    home()

    def hold(x1, y1, x2, y2, press):
        sh(
            f"input motionevent DOWN {x1} {y1}; sleep {press}; input motionevent MOVE {(x1 + x2) // 2} {(y1 + y2) // 2}; "
            f"input motionevent MOVE {x2} {y2}; input motionevent MOVE {x2} {y2}; sleep 0.5"
        )

    folder = next(e for e in screen() if e.name == "Google" and not e.clickable)
    folder_x, folder_y = (folder.left + folder.right) // 2, (folder.top + folder.bottom) // 2
    chrome = middle("Chrome")
    check("there's only wallpaper where the app is dragged", not lit(440, 260, 640, 420))
    hold(*chrome, 540, 450, 0.9)
    shown = lit(440, 260, 640, 420)
    picture("right-to-left-dragging")
    sh(f"input motionevent MOVE {folder_x} {folder_y}; input motionevent MOVE {folder_x} {folder_y}; sleep 0.6; input motionevent UP {folder_x} {folder_y}")
    time.sleep(1.2)
    check("the dragged app is under the finger", shown)
    check("it goes to the folder it's dropped on", not has("Chrome"))

    tap_at(folder_x, folder_y)
    # Above the app with the same name.
    title = min((e for e in screen() if e.name == "Google"), key=lambda e: e.top)
    hold(300, 1200, 300, 1260, 0)
    # It has come down with the finger, but the first app hasn't reached it.
    shown = lit(title.left, title.top, title.right, title.bottom + 40)
    picture("right-to-left-folder")
    sh("input motionevent UP 300 1260")
    check("a folder's name is there while it's swiped", shown)
    home()

    open_widgets()
    tap(WIDGET)
    time.sleep(2)
    if in_front() != APP:
        back()
        raise Skipped("Android asks whether Sonet may add widgets. Add one by hand once, with Always allow ticked")
    home()
    widget = element(WIDGET)
    y = (widget.top + widget.bottom) // 2
    long_press_widget(widget.top + 60)
    wait_for("a long press on the widget shows its frame", lambda: has(text("remove_widget", translation)))
    # The handle is just outside its left edge.
    edge = widget.left - 20
    sh(f"input motionevent DOWN {edge} {y}; input motionevent MOVE {edge + 120} {y}; input motionevent MOVE {edge + 250} {y}; sleep 0.3; input motionevent UP {edge + 250} {y}")
    time.sleep(1)
    picture("right-to-left-widget")
    home()
    check("dragging its left edge inwards makes it narrower", '&quot;width&quot;' in saved("widgets") and element(WIDGET).left > widget.left + 150)

    home()
    for _ in range(4):
        press("DPAD_DOWN")
        if selected():
            break
    row = selected()
    press("DPAD_LEFT")
    check("the left arrow goes to the round buttons, and the right one back", selected() not in (None, row))
    press("DPAD_RIGHT")
    selects(row)


@test
def updating():
    """Updating from the last release, with everything kept"""
    def layout_now():
        """What's on the home screen, but not the clock's time: a minute may pass meanwhile."""
        return [name for name in names() if not re.fullmatch(r"\d{1,2}:\d{2}(\s[AP]M)?", name)]

    tag = subprocess.run(["git", "describe", "--tags", "--abbrev=0", "--match", "v*"], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    check("there's a release before this one", tag)
    old = build_release(tag)
    device.install(old)
    try:
        device.reset(LANGUAGE)
        dismiss_welcome()
        time.sleep(4)
        drag(*middle("Photos"), *folder_at("Google"))
        drag(*middle("Clock"), *middle("Files"))
        home()
        # By what's saved, as its text may have been different.
        sh(f"am force-stop {APP}")
        changed = '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="app_list_style">Left</string><boolean name="close_folder_swipe" value="false" /><boolean name="last_folder_swipe" value="true" /></map>'
        device.write_settings({"shared_prefs/launcher_preferences.xml": changed.encode()})
        restart()
        before, layout = device.settings(), layout_now()
    finally:
        device.install()
    restart()
    now = device.settings()
    check(f"the settings from {tag} are kept; not {[f for f in before if now.get(f) != before[f]]}", all(now.get(f) == before[f] for f in before))
    check(f"the home screen from {tag} is the same", layout_now() == layout)
    check("it's still without icons", element("Contacts").left < 200)
    picture("updated")
    # In effect too, not only still in the file.
    more_settings()
    check("Folder swipe is still off", element(text("folder_swipe")).checked is False)
    tap(text("folder_swipe"))
    time.sleep(0.5)
    check("Last folder swipe is still on", next((e.checked for e in screen() if e.name == text("last_folder_swipe") and e.checked is not None), None))


def build_release(tag):
    """The debug build of [tag], as the released one is signed with another key. Made once."""
    apk = OUT / "old" / f"{tag}.apk"
    if not apk.exists():
        print(f"     building {tag}", flush=True)
        source = OUT / "old" / "source"
        shutil.rmtree(source, ignore_errors=True)
        source.mkdir(parents=True)
        packed = subprocess.run(["git", "archive", tag], cwd=ROOT, capture_output=True, check=True).stdout
        subprocess.run(["tar", "x", "-C", str(source)], input=packed, check=True)
        device.build_app(source)
        shutil.copy(source / "app/build/outputs/apk/debug/app-debug.apk", apk)
        shutil.rmtree(source)
    return apk


# Running them.


def attempt(function, animations):
    """None if it passed, or what went wrong. With [animations] even if the test doesn't need them."""
    sh("logcat -b crash -c")
    sh("cmd statusbar collapse")
    if function is not welcome:
        device.language(LANGUAGE)
        # Another test may have given it. Sonet checks when it's opened, which is next.
        sh(f"cmd notification disallow_listener {APP}/{APP}.system.NotificationDotsService")
        start_with()
    try:
        with contextlib.nullcontext() if animations or function.__name__ in animated_tests else device.without_animations():
            function()
        problem = None
    except Failed as failed:
        problem = f"not so: {failed}"
    except Skipped:
        raise
    except Exception:
        # A mistake in the test, or the emulator: the other tests can still run.
        problem = traceback.format_exc()
    if device.crashed():
        problem = f"Sonet crashed{f' ({problem})' if problem else ''}"
        (OUT / f"crash-{function.__name__}.txt").write_text(sh("logcat -d -b crash"))
    if problem:
        picture(f"failed-{function.__name__}")
    return problem


def finish_welcome():
    """What each test starts from."""
    sh("input keyevent WAKEUP; cmd statusbar collapse")
    device.reset(LANGUAGE)
    dismiss_welcome()
    wait_for("the welcome ends", lambda: saved("welcome", "step") == "Done", 12)
    # A tap ends the greeting.
    wait_for("the greeting shows", lambda: has(text("welcome_greeting")), 4)
    tap(text("welcome_greeting"))
    wait_for("the greeting goes", at_home, 4)
    start.update(device.settings())
    # Without the widget that new users have, so that each test has the list as it needs it. See [welcome].
    start["shared_prefs/widgets.xml"] = NO_WIDGETS.encode()


def write_gallery():
    for done in saving:
        done.result()
    shown = "".join(f'<figure><img src="{html.escape(p)}" loading="lazy"><figcaption>{html.escape(p[:-4])}</figcaption></figure>' for p in dict.fromkeys(pictures))
    (OUT / "index.html").write_text(
        "<!doctype html><meta charset=utf-8><title>Sonet release tests</title>"
        "<style>body{font:14px system-ui;display:flex;flex-wrap:wrap;gap:16px}figure{margin:0;width:270px}img{width:100%}</style>" + shown
    )


def main():
    args = sys.argv[1:]
    build = "--no-build" not in args
    animations = "--animations" in args
    wanted = [a for a in args if a not in ("--no-build", "--animations")]
    if wanted == ["--list"]:
        for name, function in tests.items():
            print(f"{name:18}{'~' if name in animated_tests else ' '} {function.__doc__}")
        print("\n~ always with animations")
        return
    if any(name not in tests for name in wanted):
        sys.exit(__doc__.strip())
    OUT.mkdir(parents=True, exist_ok=True)
    for old in [*OUT.glob("*.png"), *OUT.glob("crash-*.txt")]:
        old.unlink()
    device.prepare(build)
    results = {}
    with device.restoring():
        finish_welcome()
        for name in wanted or tests:
            began = time.time()
            try:
                problem = attempt(tests[name], animations)
                result = "ok"
                if problem:
                    print(f"     {name}: {problem}; trying again", flush=True)
                    result = "FAILED" if attempt(tests[name], animations) else "FLAKY"
            except Skipped as why:
                problem, result = str(why), "SKIPPED"
            results[name] = result
            print(f"{result:8}{name:18}{time.time() - began:4.0f} s  {problem or ''}", flush=True)
        # As a new user has it, rather than as the last test left it.
        device.language("")
        start_with()
    write_gallery()
    print(f"{sum(r == 'ok' for r in results.values())} of {len(results)} passed. To look through: {OUT / 'index.html'}")
    if any(r in ("FAILED", "SKIPPED") for r in results.values()):
        sys.exit(1)


if __name__ == "__main__":
    main()
