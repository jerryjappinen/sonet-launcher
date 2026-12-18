# Working on Sonet

Sonet Launcher is a minimal Android home app, in Kotlin and Jetpack Compose. The repository is public:
never commit personal data or secrets.

- [docs/DEVELOPING.md](docs/DEVELOPING.md): the website, and previewing it
- [docs/TRANSLATING.md](docs/TRANSLATING.md): text and languages
- [docs/RELEASING.md](docs/RELEASING.md): releases

Changes get a quick check while they're made, and a thorough one before a release. Small changes
should take a minute or two.

## While making a change

1. **Build and open it** on the emulator. This takes seconds:

   ```bash
   scripts/device.py
   ```

2. **Look at what changed**, once, in English, with the settings the emulator has. Write a short test
   for `scripts/device.py` if it takes taps or screenshots. Check another language, font size or
   setting only if the change is about that, or is likely to break it.
3. **Run the unit tests** if the change touches logic: `./gradlew :app:testDebugUnitTest`.

How much to check:

| Change | Check |
|---|---|
| Text, color, size, documentation | It builds. One screenshot if it's about looks. |
| Behavior or layout | One run of what changed, with a screenshot or two. |
| Gestures, animations, saved data | That, and what's next to it that could break. Record the screen only if the motion itself changed. |

Leave the rest for later:

- The release build and lint run on every pull request. Run them before that only if the change
  touches text in `res`, the build files, the manifest or ProGuard rules.
- Don't compare with the version before, or make special builds to fake a rare situation, unless
  there's no other way to see the change. If one is needed, test only that one.
- If a check would take more than a few minutes, say so and leave it for before the release.

Say in a line what wasn't checked.

## The emulator

- Use `scripts/device.py` rather than new scripts. It uses the emulator that's open, waits if someone
  is using it, and puts Sonet's settings back. Run it with `-h` for what tests can do.
- Never create another emulator, and leave this one running.
- Sonet's own data there isn't precious: clear it, change its settings and remove its widgets freely,
  without asking. `reset()` in a test clears everything and opens Sonet as if new, which is also how
  to see the welcome. It may have been reset between tests too, so don't count on a certain layout.
- Never uninstall Sonet there or change Android's own settings. Never clear Sonet's data on a real
  phone.
- Put everything into one run rather than several.

## After a pull request is merged

Update `main` with `git fetch --prune` and a fast-forward, and delete the local branch. GitHub deletes its
own copy. GitHub's checks have already passed on the pull request, so don't build again or wait for them,
unless a release comes next.

## Before a release

Start with `scripts/translations.py` and `git log` since the last release, and test everything that changed:

1. `./gradlew :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest :app:lintDebug`, with no
   new warnings, and GitHub's checks on `main`.
2. Start the tests from a `reset()`, and check the welcome and the first layout.
3. Each change since the last release, with what's next to it, and whatever was left unchecked.
4. The main things people do: opening apps and folders; dragging apps, folders and widgets; adding,
   resizing and removing a widget; every launcher preference; locking and unlocking; hidden apps.
5. Every language, as in [docs/TRANSLATING.md](docs/TRANSLATING.md#b-before-a-release), and the largest font.
6. Light and dark wallpapers, the status bar shown and hidden, and a screen reader's labels.
7. Updating from the last release, with its settings kept.
