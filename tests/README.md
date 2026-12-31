# Tests

| What | Where | Command |
| --- | --- | --- |
| Every letter in every font | any computer | `python fonts/tools/check.py` |
| What the keys do with a text | any computer, on the framework of Android 8 and 16 | `./gradlew testReleaseUnitTest` |
| The keyboard on a phone: installing, turning on, typing, copying into a browser, messages | an Android emulator | `tests/android/run.sh 36 google_apis` |
| The cap on a Mac, an iPhone and an iPad | a Mac with Xcode | `tests/apple/run.sh` |
| The cap on Windows | Windows with Visual Studio | `tests/windows/run.ps1` |

GitHub runs all of them: [`build.yml`](../.github/workflows/build.yml) and
[`platforms.yml`](../.github/workflows/platforms.yml).

## One sheet for all systems

Every system draws the same sheet with its own means: MOJiLM on the left, the same with the cap on the
right, in each font. [`look.py`](look.py) compares the two and says for each font:

- `cap`: a cap of the right size, and right below it the dot of the i as it was
- `plain`: the character has left no trace, people read MOJiLM
- `other`: anything else, which is a mistake: an empty box, a caret, a letter that has changed

Kolah fonts must give `cap`, the fonts of the system must give `plain`.
[docs/compatibility.md](../docs/compatibility.md) holds the results.
