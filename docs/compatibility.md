# Where the cap appears

Tested on 31 December 2026 with the text **MOJi͏LM**, encoded as

```
U+004D U+004F U+004A U+0069 U+034F U+004C U+004D
  M      O      J      i     cap     L      M
```

In short:

- **With a Kolah font the cap appears everywhere**: on Android 8 to 17, iPhone, iPad, Mac and Windows, and in
  every browser that was tried. It is always the same cap above the same dot.
- **Without a Kolah font nobody sees a cap**, on no system. People read a clean "MOJiLM". No caret, no accent
  and no empty box appeared anywhere.
- **Copying keeps the cap** in every test, because it is a character. What the receiver sees depends on the
  font there.

![The same characters, drawn by each system itself](pictures/systems.png)

## With a Kolah font

Each system drew MOJiLM with and without the cap in all 42 fonts, and [`tests/look.py`](../tests/look.py)
compared the two pictures. "42 of 42" means: in every font there is a cap of the right size, right below it
the dot of the i as it was, and no other letter has changed.

| System | Drawn by | Cap | In blue |
| --- | --- | --- | --- |
| Android 17, 16, 15, 13, 11, 10 | Android itself, Chrome | 42 of 42 | yes |
| Android 9 and 8 | Android itself | 42 of 42 | no, in the colour of the text |
| iPhone 17 Pro, iOS 26.5 and 26.2 | Core Text, Safari | 42 of 42 | yes |
| iPad Pro 13", iPadOS 26.5 and 26.2 | Core Text, Safari | 42 of 42 | yes |
| macOS 26.7 and 15.8 | Core Text, Safari, Chrome 159, Firefox 162 | 42 of 42 | yes |
| Windows Server 2025 (the system of Windows 11) | DirectWrite, Edge 159, Chrome 159, Firefox 162 | 42 of 42 | yes |
| The same | Uniscribe, GDI, WPF (older programs, such as Notepad) | 42 of 42 | no, in the colour of the text |
| Linux | Chromium 159, HarfBuzz 15 | 42 of 42 | yes |

The Android phones, the iPhone and the iPad were emulators and simulators: the real system on a computer.

## Without a Kolah font

| Font of the system | What people see |
| --- | --- |
| Android: Roboto, Noto Serif, Droid Sans Mono | MOJiLM |
| iPhone, iPad, Mac: San Francisco, Helvetica, Arial, Times New Roman, Courier New | MOJiLM |
| Windows: Segoe UI, Arial, Times New Roman, Tahoma, Consolas | MOJiLM |
| Windows: Verdana. Safari on the Mac: San Francisco | MOJiLM, one letter comes from another font |

"MOJiLM" here means: every pixel is the same as in the word without a cap, except in the last line.

## In programs

| Program | Test | Result |
| --- | --- | --- |
| Android settings | turning the keyboard on and choosing it, by touching the screen | works on every version |
| The app's own field | typing with the keys of the keyboard | **the cap** |
| Google Messages | typing with the keyboard | text complete, plain letter |
| Google Messages | the picture key | **the cap**, the picture stands in the message |
| Chrome on Android | copied in one app, pasted into a field with a Kolah font | all characters arrive, **the cap** |
| Chrome on Android | pasted, and typed behind it, in a field with the font of the phone | text complete, the page counts two caps, plain letters |
| Messages on the iPhone | opened with the text | plain letter |
| An app for iPhone and iPad with the fonts inside | [`samples/apple`](../samples/apple/KolahSample.swift): shown, and pasted into a field | **the cap** |
| The same app, field with the font of iOS | pasted | text complete, plain letter |
| TextEdit on the Mac, font installed | a document with Kolah Sans and Kolah Elegant | **the cap** |
| Clipboard of Android, iPhone, iPad, Mac | copied and read again | all characters the same |

![Chrome on Android 13, 8, 16 and 17: pasted into a field with a Kolah font, then pasted and typed in a field with the font of the phone](pictures/paste.png)

The three pictures on the right show the whole matter. The field draws its text with the font of the phone, so
the letters are plain. Below it, the page draws the same characters with a Kolah font, and both caps are there.

![On the iPhone: an app with the fonts inside, Messages, and Safari](pictures/iphone.png)

**WhatsApp was not tested here.** It needs a telephone number and a real phone. What is known about it: it
draws messages with the font of the system, and its field takes stickers from a keyboard under the name
`image/webp.wasticker`, 512 by 512 pixels, up to 100 KB. The keyboard keeps to that, as other sticker
keyboards do. So the text should look as in Google Messages above, and the picture key should send a
sticker. [install.fa.md](install.fa.md) tells how to check both on a phone.

**Telegram** was looked at in its public source code, not on a phone. Its library keeps U+034F when it cleans
a message (`td/telegram/misc.cpp`), and its app turns a small picture from a keyboard into a sticker.

## The questions behind it

1. **Is there a character that every system draws as this cap?** No. Up to Unicode 18 there is no graduation
   cap that sits on a letter.
2. **Can another character take its place?** No. 🎓 is an emoji beside the letter. Marks such as ˆ look like
   a caret, and that was the fault of the first version.
3. **Is a private character better?** No. It does not attach to a letter, and without the font people see an
   empty box. See [encoding.md](encoding.md).
4. **Can Roboto, San Francisco, Arial or Segoe UI draw the cap?** No, see the table above. Only a font that
   contains the cap can.
5. **Does a program use the font that somebody has installed?** Only if it lets people choose fonts: Word,
   Pages, Photoshop, browsers for the page's own fonts. WhatsApp, Telegram, Messages and Notes do not. On an
   iPhone an installed font reaches only apps that ask for it. A few Android phones let their owner change
   the font of the whole system; with a Kolah font there, every app would show the cap. That was not tested.
6. **Do anchors (GPOS) work everywhere?** They work in today's engines, but the Kolah fonts do not depend on
   them. Letter and cap are one ready drawing, which even the oldest way of Windows draws correctly.

## The closest solution

- In everything of your own, use a Kolah font: [fonts.md](fonts.md). Then everybody sees the cap.
- In WhatsApp, Telegram and other programs, send the text if it has to be text, and the word as a sticker
  with the picture key of the keyboard if the cap has to be seen.

Only one thing could bring the cap into every program as text: Unicode accepts such a character, and Apple,
Google and Microsoft draw it in their fonts. That takes years, and marks of a brand are not accepted.

## Small limits

- On the first letter of a text field the cap reaches over the left edge, where some programs cut it off. A
  little room at the start of the field helps (`paddingStart`, `padding-left`).
- Android 8 and 9 and older Windows programs draw the blue fonts in the colour of the text.
- Passwords and addresses stay without a cap on purpose.
- Two capped letters in a row, such as "ij", have caps that touch, because the cap is wider than an i.
