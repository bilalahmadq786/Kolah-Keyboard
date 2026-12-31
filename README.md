# Kolah Keyboard

An Android keyboard that puts a graduation cap on a letter, and the fonts that draw it.
[فارسی](README.fa.md)

![MOJiLM with a graduation cap above the dot of the i, in black and in blue](docs/pictures/name.png)

The cap is **text**, like Zabar or Shadda in Arabic: a character after the letter. You can select, copy,
send and delete it. It works on every English letter, the dot of the i stays, and it is never a picture,
an emoji or an accent.

![The keyboard with the cap key and the word above the letters](docs/pictures/keyboard.png)

## Where people see the cap

A keyboard sends characters. The font of the program that shows them decides how they look.

| Where | What people see |
| --- | --- |
| Your own apps, websites and documents with a Kolah font, on Android, iPhone, iPad, Windows and Mac | **the cap** |
| The app and the strip above the keys | **the cap** |
| WhatsApp, Telegram, Messages, Notes and all other programs with a font of their own | a plain letter: MOJiLM, without a caret and without an empty box |
| The same programs, after pressing the picture key of the keyboard | **the cap**, as a sticker or picture |

The second last line is a limit of all these systems, and no keyboard and no Unicode character can lift it:
their fonts have no graduation cap, and they do not let anybody add one.
[docs/compatibility.md](docs/compatibility.md) has the tests on each system,
[docs/encoding.md](docs/encoding.md) the reasons.

## Install

- **Keyboard:** [`Kolah-Keyboard-1.0.apk`](https://github.com/bilalahmadq786/Kolah-Keyboard/raw/main/download/Kolah-Keyboard-1.0.apk),
  for Android 8 and newer. Step by step, with a test in WhatsApp: [docs/install.md](docs/install.md)
  ([فارسی](docs/install.fa.md)).
- **Fonts:** [`fonts/ttf`](fonts/ttf) and [`fonts/web`](fonts/web). How to use them in an app for iPhone,
  iPad or Android, on a website, on Windows and on a Mac: [docs/fonts.md](docs/fonts.md).
- **Test page:** open [`index.html`](index.html) in any browser to write the cap, copy it, and check what
  another program has made of it.

![Eleven fonts, each in regular, bold and blue](docs/pictures/fonts.png)

## The keyboard

- The large key with the cap puts it on the letter before the cursor, and takes it off again.
- The word at the cursor always stands above the keys with its cap, also where the program does not show it.
- `Aa` chooses the font, black or blue, and bold.
- The picture key sends the word as a sticker (WhatsApp, Telegram) or as a picture.
- The page behind ◌ has the cap together with the other marks (´ ` ^ ~ ¨ …).
- It asks for no permission, not even for the internet, and it stores nothing that you type.
- In passwords and addresses the cap is switched off: an invisible character would spoil them.

## In this repository

```
app/          the Android keyboard (Java, no libraries)
fonts/        ttf and web: the finished fonts · sources: the originals · licences
  families.json     the list of all fonts; the app reads it too
  tools/            cap_shape.py draws the cap · add_cap.py puts it into any font · build.py · check.py
samples/apple/      a small app for iPhone and iPad with the fonts inside
tests/        the cap on Android, iPhone, iPad, Mac, Windows and in browsers
docs/         encoding · compatibility · fonts · installation · release
download/     the finished app
index.html    the test page
```

## Build

JDK 17 or newer and the Android SDK are enough; nothing outside this repository is needed.

```bash
./gradlew assembleDebug                            # an app to try: app/build/outputs/apk/debug
./gradlew testReleaseUnitTest lintRelease          # the tests
pip install -r fonts/tools/requirements.txt        # only to change the fonts
python fonts/tools/build.py
```

[tests/README.md](tests/README.md) tells about the tests on phones and computers,
[docs/release.md](docs/release.md) about signing and publishing.

## Licences

The fonts are free under the SIL Open Font License 1.1, like the fonts they are made from
([`fonts/licences`](fonts/licences)). The icons on the keys are from [Lucide](https://lucide.dev) (ISC). For the
code of the keyboard its owner has not chosen a licence yet.
