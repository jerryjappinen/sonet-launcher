#!/usr/bin/env python3
"""Lists the translations to review: what changed in Sonet's English text since a release.

  scripts/translations.py [v1.2.3]

Compares the files as they are now with that release, or else the latest one. For every language
it shows the new and changed texts, and marks the translations that weren't updated when the
English text was. Texts with no translation fail the build instead (Android's lint). See
docs/TRANSLATING.md.
"""
import pathlib
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

RES = "app/src/main/res"
# Only has the texts that differ from American English.
BRITISH = "values-en-rGB"
AMERICAN_SPELLING = re.compile(
    r"color|center|gray|favorite|behavior|licens|catalog|dialog|travel|cancel|fulfill|program|\b(?!\w*siz)\w+i[sz](e|es|ed|ing|ation)\b|\w+yz(e|ed|ing)\b",
    re.IGNORECASE,
)


def git(*args):
    result = subprocess.run(["git", *args], capture_output=True, text=True)
    return result.stdout if result.returncode == 0 else None


def texts(xml):
    """Name to text, of everything that's translated. Plurals have all their forms."""
    if not xml:
        return {}
    found = {}
    for item in ET.fromstring(xml):
        if item.tag in ("string", "plurals", "string-array") and item.get("translatable") != "false":
            parts = [f"{i.get('quantity') or '-'}: {''.join(i.itertext())}" for i in item.findall("item")]
            found[item.get("name")] = " | ".join(parts) or "".join(item.itertext())
    return found


def main():
    root = git("rev-parse", "--show-toplevel")
    if root is None:
        sys.exit("error: not in the repository")
    root = pathlib.Path(root.strip())
    since = sys.argv[1] if len(sys.argv) > 1 else (git("describe", "--tags", "--abbrev=0", "--match", "v*") or "").strip()
    if not since or git("rev-parse", "--verify", "--quiet", f"{since}^{{commit}}") is None:
        sys.exit(f"error: no such release: {since or '(none yet)'}")

    def now(folder):
        return texts((root / RES / folder / "strings.xml").read_text(encoding="utf-8"))

    def then(folder):
        return texts(git("show", f"{since}:{RES}/{folder}/strings.xml"))

    english, old_english = now("values"), then("values")
    changed = [name for name in english if english[name] != old_english.get(name)]
    print(f"Since {since}: {len(changed)} new or changed English texts\n")
    for name in changed:
        print(f"  {name}\n    now: {english[name]}")
        if name in old_english:
            print(f"    was: {old_english[name]}")

    for path in sorted((root / RES).glob("values-*/strings.xml")):
        folder = path.parent.name
        new, old = now(folder), then(folder)
        print(f"\n== {folder}" + ("" if old else " (new language: review all of it)"))
        names = [name for name in english if name in changed or new.get(name) != old.get(name)]
        shown = 0
        for name in names:
            text = new.get(name)
            if folder == BRITISH and text is None:
                # The same as American English, which is right for most texts.
                if not AMERICAN_SPELLING.search(english[name]):
                    continue
                note = "CHECK: may need British spelling"
                text = english[name]
            elif text is None:
                note = "MISSING"
            elif name in old_english and name in changed and text == old.get(name):
                note = "CHECK: the English text changed, this didn't"
            else:
                note = "new" if name not in old else "changed" if text != old[name] else "for a new text"
            print(f"  {name} [{note}]\n    English: {english[name]}\n    here:    {text}")
            shown += 1
        if not shown:
            print("  nothing to review")


if __name__ == "__main__":
    main()
