# Using the fonts

People see the cap wherever a Kolah font draws the text. In your own app, website or document you decide
that, so there it always works. Files: [`fonts/ttf`](../fonts/ttf) for apps and computers,
[`fonts/web`](../fonts/web) for websites. The text is the same everywhere: `MOJi` + U+034F + `LM`.

| Family | Made from | |
| --- | --- | --- |
| Kolah Sans | Plus Jakarta Sans | modern |
| Kolah Phone | Roboto | like the letters of Android |
| Kolah Screen | Inter | like the letters of iPhone and Mac |
| Kolah Office | Arimo | as wide as Arial |
| Kolah Book | Lora | serif, for reading |
| Kolah Elegant | Playfair Display | serif, for titles |
| Kolah Round | Fredoka | round and friendly |
| Kolah Hand | Kalam | written by hand |
| Kolah Script | Courgette | joined handwriting, one weight |
| Kolah Code | JetBrains Mono | every letter equally wide |
| Kolah Persian | Vazirmatn | English together with Persian and Arabic |

Each family comes in Regular and Bold, and each of these once with the cap in the colour of the text and
once in blue (`KolahSans-Bold.ttf`, `KolahSansBlue-Bold.ttf`).

## iPhone and iPad

1. Add the `.ttf` files to the app target in Xcode.
2. Name each file in Info.plist under "Fonts provided by application" (`UIAppFonts`).
3. Use the font by the name of its file without `.ttf`:

```swift
Text("MOJi\u{034F}LM").font(.custom("KolahSans-Bold", size: 34))          // SwiftUI
label.font = UIFont(name: "KolahSansBlue-Bold", size: 34)                  // UIKit
```

[`samples/apple`](../samples/apple/KolahSample.swift) is a complete small app that runs on both.

## Android

Put the files into `res/font` with small letters and underscores, for example `kolah_sans_bold.ttf`:

```xml
<TextView android:fontFamily="@font/kolah_sans_bold" android:text="MOJi\u034FLM" />
```

```kotlin
Text("MOJi\u034FLM", fontFamily = FontFamily(Font(R.font.kolah_sans_bold)))  // Compose
```

## Website

```css
@font-face { font-family: "Kolah Sans"; font-weight: 400; src: url("KolahSans-Regular.woff2"); }
@font-face { font-family: "Kolah Sans"; font-weight: 700; src: url("KolahSans-Bold.woff2"); }
body { font-family: "Kolah Sans", sans-serif; }
```

```html
<h1>MOJi&#x34F;LM</h1>
```

## Windows, Mac and documents

Open the `.ttf` file and press Install. Then choose the font in Word, LibreOffice, Pages, Photoshop and so
on. Everybody who opens the document needs the font as well, or gets it with the document: a PDF always
carries it, and Word can (Options, Save, Embed fonts).

## A font of your own

[`add_cap.py`](../fonts/tools/add_cap.py) puts the cap on the 52 English letters of any TrueType font. It
finds the top of each letter by itself. Check first that the licence of the font allows changes.

```bash
pip install -r fonts/tools/requirements.txt
python fonts/tools/add_cap.py MyFont-Regular.ttf "My Font with Cap" out/
python fonts/tools/add_cap.py MyFont-Regular.ttf "My Font with Cap" out/ --blue
```

To make it a part of this project, so that it also appears in the keyboard:

1. Put the original into `fonts/sources`, and its licence into `fonts/licences`.
2. Add it to [`fonts/families.json`](../fonts/families.json), and to the list in `index.html`.
3. Run `python fonts/tools/build.py` and `python fonts/tools/check.py`. The app needs no new code.

The shape of the cap stands in [`cap_shape.py`](../fonts/tools/cap_shape.py). A change there reaches all
fonts, and with `python fonts/tools/drawables.py` the keys and the icon of the app too.

## Licences

All fonts here are free under the SIL Open Font License 1.1, like the fonts they are made from. You may
use them in apps, on websites and in print, also commercially, and pass them on together with their licence
from [`fonts/licences`](../fonts/licences). They must not be sold by themselves.
