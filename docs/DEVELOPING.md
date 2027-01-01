# Developing Sonet

Guides for working on Sonet. They're in `docs/`, but not on the website.

- [TRANSLATING.md](TRANSLATING.md): text and languages
- [RELEASING.md](RELEASING.md): making a release
- [RELEASE_SETUP.md](RELEASE_SETUP.md): the one-time setup for releases
- [CLAUDE.md](../CLAUDE.md): checking changes, and using the emulator

## Saved data

Someone's home screen has to survive every update: folders, sections, widgets, round buttons, hidden apps
and preferences. They update from any older version, often skipping several, and can't put a lost layout
back. Android also restores a backup from an older version on a new phone.

Sonet's data is in the `*Store` classes in `app/src/main/java/.../data`, in one file of `SharedPreferences`
for each. What's saved is all of this:

- the file's name, the keys in it, and the type of each value;
- the fields in JSON, such as a widget's `height`;
- the names of enum values, such as `LeftWithIcons`;
- what identifies an app, a pinned shortcut or a place for a widget (`appKey`, `shortcutKey`, `WidgetSlot`);
- what it means when something isn't there, such as a preference's default.

### When a change alters it

**Anything that changes the above needs a migration, in the same pull request.** A feature isn't
finished without it.

1. **See if it can be avoided.** Renaming a property, class or setting in the code needn't rename what's saved:
   keep the old key, with a comment, as `KEY_FOLDER_SWIPE` does. Adding something is fine if older data still
   means the same without it.
2. **Read the old format as well as the new.** Do it in the store, as it's read, so the rest of the app only knows
   the new one. It has to work from every version since 0.10.0, whichever was skipped, and more than once:
   the app may be closed before anything is saved again. `LauncherPreferencesStore.appListStyle` is an example.
3. **Never lose what can't be read.** Something unknown falls back by itself, not with everything
   around it. Don't delete the old data in the same release.
4. **Keep the meaning.** If a default changes, or a setting comes to depend on another, decide what
   happens to those who already use Sonet. If they'll notice anything, say so in the pull request and the
   release notes.
5. **Never use an old key again** for something else.
6. **Test it.** Follow the steps below.

### Testing it

`SavedDataTest` loads what past releases saved, from `app/src/test/resources/saved`, on every pull request. One
of its tests also fails when what's saved is no longer the same as in the newest files.

When a change alters what's saved:

1. Leave the existing files and what's expected of them alone. They have to pass as they are: that's the migration
   working.
2. If the last release isn't there yet and saves something different from the newest one that is, add it. This
   arranges its home screen on the emulator and saves its files:

   ```bash
   scripts/saved_data.py v0.13.1
   ```

3. Once the change is released, add that release the same way. Until then, change the test for the newest
   files to expect the new format, and only that.
4. A new store or preference also goes in `SavedDataTest`, with what it should be for those who update.

Before a release, `scripts/release_tests.py` also updates from the last one on the emulator.

## Fonts

People can pick a font for Sonet's text from those that have every letter of their language: `AppFont` says which scripts
each is for. In a language that the picked one isn't for, the phone's own is used, and the choice is kept. The weight is
always Android's own, with its "Bold text" setting.

Google Sans Flex also has sliders, for its roundness and width (`GoogleSansLook`). On Pixels it's the phone's own font, so
it's not offered there again, and the sliders are for System instead. The emulator doesn't have it as its own. Sonet's file is
made from [the original](https://fonts.google.com/specimen/Google+Sans+Flex) with [fonttools](https://github.com/fonttools/fonttools),
with only what Sonet uses, at a ninth of the size:

```bash
fonttools varLib.instancer "GoogleSansFlex[ROND,opsz,slnt,wdth,wght].ttf" opsz=20 slnt=0 wdth=75:125 wght=400:800 -o app/src/main/res/font/google_sans_flex.ttf
```

To add one:

1. Put its file in `app/src/main/res/font`: one with every weight (`[wght]`) if there is one. Its license has to allow it.
2. Add it to `AppFont` with its scripts, and to `fontFamilyOf`, `typefaceOf` and the menu's names.
3. Add its name and copyright to `licensed_fonts` in `strings.xml`, and its license to `LicensesSheet` if it's not the same.
4. Add it to `fonts` in `scripts/release_tests.py`.

## Right to left

The layout is mirrored in languages written from right to left, also before Sonet is translated to them.

- Use *start* and *end*, not *left* and *right*. Compose mirrors those by itself.
- Positions of touches and bounds are from the left edge in every language. What's placed by them needs
  `Modifier.fromTopLeft()`, and a distance dragged sideways has to be turned around.
- Icons that show a direction need `android:autoMirrored="true"`.

To see it, switch Sonet alone to Arabic. The second command switches it back:

```bash
adb shell cmd locale set-app-locales com.lateralnord.sonetlauncher --locales ar
```

```bash
adb shell cmd locale set-app-locales com.lateralnord.sonetlauncher --locales ""
```

`scripts/release_tests.py right_to_left` tries dragging, folders and widgets that way.

## The website

[jerryjappinen.github.io/sonet-launcher](https://jerryjappinen.github.io/sonet-launcher/) is made by
GitHub Pages, with Jekyll. It's published when a change to it is merged into `main`.

| What | Where |
|---|---|
| Home page | `docs/index.html`, `docs/site/reel.js` |
| Its phones | `docs/site/reel` |
| Guide | `README.md` |
| Privacy policy | `PRIVACY.md` |
| Pictures | `docs/device-mockups`, `docs/sonet-launcher.webp` |
| Layout, style and favicon | `docs/site` |
| Font | `docs/site/fonts` |
| Settings | `docs/_config.yml` |
| Publishing | `.github/workflows/pages.yml` |

Everything in `docs/` ends up on the site, unless it's under `exclude` in `docs/_config.yml`. **Add new
guides there too.**

### Home screens on the home page

Picking one also changes the colors of the whole site, and is remembered on the visitor's device. Each is named after
its wallpaper. To add one, put its picture in `docs/site/reel`, and add its name to `docs/index.html`, `docs/site/style.css` (its
colors) and `docs/site/layouts/page.html`.

### The font

Google Sans Flex, made smaller with [fonttools](https://github.com/fonttools/fonttools): weights 400 to 700, upright, and
only the characters of languages in the Latin alphabet. It's fully round unless the style says otherwise (`ROND` from
0 to 100, with 100 as its default). The site has its own copy, so that visitors don't get it from Google. Its license
has to stay with it.

### Preview it on your computer

With [Node](https://nodejs.org) 18 or later, and nothing else to install:

```bash
node scripts/site.mjs
```

Then open http://localhost:4000, which goes on to `/sonet-launcher/`, as the site is in a folder on GitHub Pages too. The page reloads when you save the home page, the README,
the privacy policy, the layout, the style or the settings (the list is `WATCHED` in the script). For
anything else, such as pictures, reload it yourself. Press Ctrl+C to stop.
To use another port, add it to the end: `node scripts/site.mjs 4001`.

It's a small stand-in for Jekyll, so it only knows what the site uses now:

- **Markdown:** headings, paragraphs, lists with one level, quotes, code, links, pictures, bold, italics and HTML.
  Not tables or lists inside lists. Apostrophes and quotation marks stay straight; the real site curls them.
- **Templates:** `{{ value }}`, `relative_url`, and `{% if %}` with `else`, `and`, `or`, `==` and `!=`.
  It stops with an error at anything else.

Leave no empty lines inside HTML in the README: GitHub, the site and the preview each treat what
follows them differently.

If you change how `pages.yml` prepares the README, change `scripts/site.mjs` too.
