#!/usr/bin/env python3
"""Saves what a release of Sonet stores, for the unit tests to load with the code as it is now.

  scripts/saved_data.py v0.13.1

Builds that release, arranges its home screen on the emulator as someone might, and puts its files in
app/src/test/resources/saved/0.13.1. Needed when a change alters what Sonet saves: see "Saved data" in
docs/DEVELOPING.md. Uses the emulator as scripts/release_tests.py does, and clears Sonet's data there.
"""
import re
import sys
import time

import device
import release_tests as on
from device import ROOT, text

SAVED = ROOT / "app/src/test/resources/saved"


def arrange():
    """Something of everything that's saved. Steps that the release is too old for are left out."""
    on.drag(*on.middle("Clock"), *on.middle("Files"))
    on.home()
    camera = on.middle("Camera")
    on.drag(*on.middle("Chrome"), camera[0], camera[1] - 200)
    on.home()
    on.drag(*on.middle("Calendar"), 300, on.element("Contacts").top - 60)
    on.home()
    # A second section in a folder.
    on.tap_at(*on.folder_at("Google"))
    x, y = on.middle("YT Music")
    on.drag(*on.middle("Maps"), x, y + 110)
    on.home()

    for setting in ("colored_icons", "status_bar", "high_contrast_text", "last_folder_swipe"):
        on.preferences()
        if not on.has(text(setting)):
            # A page of the sheet, or up to 0.18.0, a menu.
            if on.has("More settings"):
                on.tap("More settings")
            else:
                on.next_page()
        if on.has(text(setting)):
            on.tap(text(setting))
        else:
            print(f"this release has no {text(setting)!r}")
        on.home()

    on.open_widgets()
    on.tap(on.WIDGET)
    time.sleep(2)
    on.home()
    if not on.resize_widget():
        print("the widget wasn't resized")
    on.home()


def main():
    if len(sys.argv) != 2 or not re.fullmatch(r"v\d+\.\d+\.\d+", sys.argv[1]):
        sys.exit(__doc__.strip())
    tag = sys.argv[1]
    on.OUT.mkdir(parents=True, exist_ok=True)
    apk = on.build_release(tag)
    device.prepare(build=False)
    with device.restoring():
        device.install(apk)
        try:
            on.finish_welcome()
            arrange()
            on.picture(f"saved-{tag}")
            # Everything is on disk once it's closed from the home screen.
            time.sleep(1)
            files = device.settings()
        finally:
            device.install()
    folder = SAVED / tag[1:]
    folder.mkdir(parents=True, exist_ok=True)
    for name, body in files.items():
        (folder / name.removeprefix("shared_prefs/")).write_bytes(body)
    versions = {p.name for p in SAVED.iterdir() if p.is_dir()}
    (SAVED / "versions.txt").write_text("\n".join(sorted(versions, key=lambda v: [int(n) for n in v.split(".")])) + "\n")
    print(f"saved in {folder.relative_to(ROOT)}: check them against build/release-tests/saved-{tag}.png, then add what's expected to SavedDataTest")


if __name__ == "__main__":
    main()
