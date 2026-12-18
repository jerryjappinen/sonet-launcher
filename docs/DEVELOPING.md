# Developing Sonet

Guides for working on Sonet. They're in `docs/`, but not on the website.

- [TRANSLATING.md](TRANSLATING.md): text and languages
- [RELEASING.md](RELEASING.md): making a release
- [RELEASE_SETUP.md](RELEASE_SETUP.md): the one-time setup for releases
- [CLAUDE.md](../CLAUDE.md): checking changes, and using the emulator

## The website

[jerryjappinen.github.io/sonet-launcher](https://jerryjappinen.github.io/sonet-launcher/) is made by
GitHub Pages, with Jekyll. It's published when a change to it is merged into `main`.

| What | Where |
|---|---|
| About page | `README.md` |
| Privacy policy | `PRIVACY.md` |
| Pictures | `docs/device-mockups`, `docs/sonet-launcher.webp` |
| Layout, style and favicon | `docs/site` |
| Settings | `docs/_config.yml` |
| Publishing | `.github/workflows/pages.yml` |

Everything in `docs/` ends up on the site, unless it's under `exclude` in `docs/_config.yml`. **Add new
guides there too.**

### Preview it on your computer

With [Node](https://nodejs.org) 18 or later, and nothing else to install:

```bash
node scripts/site.mjs
```

Then open http://localhost:4000/sonet-launcher/. The page reloads when you save the README,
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
