# How the cap is written

The cap is one character after a letter: **U+034F COMBINING GRAPHEME JOINER**.

| | |
| --- | --- |
| Example | MOJi͏LM, with the cap on the i |
| Characters | `U+004D U+004F U+004A U+0069 U+034F U+004C U+004D` |
| UTF-8 | `4D 4F 4A 69 CD 8F 4C 4D` |
| Java, Kotlin, JavaScript, C#, Python | `"MOJi\u034FLM"` |
| Swift | `"MOJi\u{034F}LM"` |
| HTML | `MOJi&#x34F;LM` |

The same character makes the cap on every other English letter: `I` + U+034F, `j` + U+034F, `J` + U+034F.

## Who draws it

Unicode has a number for a character. The picture comes from the font. So two things travel in two ways:

- **The text** goes wherever text goes: clipboard, WhatsApp, Telegram, a database. U+034F goes with it.
- **The look** comes from the font of the program that shows the text. A Kolah font draws letter and
  U+034F together as the letter with its cap. Every other font draws the plain letter.

U+034F was chosen for what happens in all those other fonts. Unicode calls it "default ignorable": a program
that has no picture for it must show nothing. So people read a clean MOJiLM. There is no caret, no accent
and no empty box, and the dot of the i stays. [compatibility.md](compatibility.md) shows this on every system.

## Why this character

1. **It belongs to its letter.** It is a combining mark (class Mn). The cursor passes letter and cap in one
   step, a line never breaks between them, and one press of Delete in this keyboard takes the cap off.
2. **It survives.** None of the four normal forms of Unicode (NFC, NFD, NFKC, NFKD) changes or removes it.
3. **It hides well.** Android even lists it by name among the characters that need no font.
4. **It stays findable.** Searching and sorting by the rules of Unicode ignore it, so "MOJiLM" finds MOJi͏LM.

U+034F has no fixed look in Unicode. That a letter with it wears a cap is an agreement of the Kolah fonts.

## What was looked at and not used

| Idea | Why not |
| --- | --- |
| A ready-made combining cap in Unicode | There is none, up to Unicode 18. |
| 🎓 U+1F393 | An emoji. It stands in the line by itself and never on a letter. |
| U+0302, the circumflex | The first version used it (`i U+0302 U+034F`). In every other font people saw "MOJîLM", a caret in place of a cap. The fonts still read old texts. The keyboard no longer writes it. |
| A private character (U+E000 and up) | It is no combining mark: programs do not attach it to a letter, whatever the font says, and they may take it from another font than the letter. Where the font is missing, people see an empty box. |
| Variation selectors (U+FE00 and up) | Unicode reserves them for pairs that it has listed itself. |
| A feature of the font without any character | Then every i would wear a cap, or none. Nobody could type it, and a copy would lose it. |

## How the font draws it

Each Kolah font holds one drawing for each letter with its cap, 52 in all, and one for the dotted circle ◌.
A rule in the feature `ccmp` of the table GSUB replaces "letter, U+034F" by that drawing. Programs apply
`ccmp` always, and nobody can switch it off.

The usual way for marks is GPOS, where a program moves a mark to an anchor on the letter. It works on
today's systems too, but it asks more of a program: it must know the anchors, and it must not mix fonts.
With one ready drawing there is nothing left that could slip. The cap stands exactly above the dot in
each font because the tool that makes the fonts measures the outline of every letter.

The cap takes no room: the letters stand exactly where they stand without it.

**Two colours.** In the fonts named "Kolah …" the cap has the colour of the text. The fonts named
"Kolah … Blue" add the cap in blue and white (tables COLR and CPAL, version 0). A program that knows no
coloured letters draws the cap in the colour of the text.
