# Store assets

Assets for the Google Play listing. They aren't part of the app build.

| File                      | What it is                                                                                                                                         |
|---------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------|
| `play-store-icon.svg`     | Source for the Play Store icon. Same mark, colors and shading as the app's adaptive icon (`app/src/main/res/drawable/ic_launcher_foreground.xml`). |
| `play-store-icon-512.png` | The icon to upload: 512 × 512, 32-bit PNG, full-bleed square. Google Play adds the rounded corners and shadow itself.                              |

## Re-rendering the PNG

After changing the SVG, render it with headless Chrome, then add the alpha channel Google Play
asks for (Chrome writes plain RGB). From this folder:

```bash
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --hide-scrollbars --force-device-scale-factor=1 --window-size=512,512 --screenshot="$PWD/play-store-icon-512.png" "file://$PWD/play-store-icon.svg"
```

```bash
python3 -c "from PIL import Image; Image.open('play-store-icon-512.png').convert('RGBA').save('play-store-icon-512.png', optimize=True)"
```

The second step needs Pillow (`pip install pillow`).

The website's favicon, `docs/site/favicon.png`, is the same picture in a circle, at 192 × 192. Make it again too:

```bash
python3 -c "from PIL import Image, ImageDraw; i = Image.open('play-store-icon-512.png').convert('RGBA'); m = Image.new('L', (2048, 2048)); ImageDraw.Draw(m).ellipse((0, 0, 2047, 2047), fill=255); i.putalpha(m.resize(i.size, Image.LANCZOS)); i.resize((192, 192), Image.LANCZOS).save('../docs/site/favicon.png', optimize=True)"
```

Keep the SVG and `ic_launcher_foreground.xml` in step if the mark changes.
