# The finished app

[`Kolah-Keyboard-1.0.apk`](https://github.com/bilalahmadq786/Kolah-Keyboard/raw/main/download/Kolah-Keyboard-1.0.apk):
version 1.0, for Android 8 and newer. [How to install it](../docs/install.md) · [راهنمای نصب](../docs/install.fa.md)

```
SHA-256 of the file:        63845867c529fda15c4ea1c84741deeebeecb0d6fb100e7c144719540f223ea5
SHA-256 of its certificate: bf8f691b14086d633f0560c8751f3209769ae5fc98fb3f949d5b57d90962e721
```

It holds exactly what this repository builds. Anybody can check that:

```bash
./gradlew assembleRelease
python3 tests/android/same_app.py app/build/outputs/apk/release/app-release-unsigned.apk download/Kolah-Keyboard-1.0.apk
```

This file was installed on Android 8, 13 and 16 (emulators), turned on, chosen, and MOJi͏LM was typed with it.
