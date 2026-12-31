#!/bin/bash
# Installs the app on an emulator, turns the keyboard on in the settings and types with it.
#
#     tests/android/run.sh 36 google_apis
#
# The two apps have been built before: ./gradlew assembleRelease assembleReleaseAndroidTest
set -uo pipefail
cd "$(dirname "$0")/../.."
api=$1 kind=${2:-google_apis}
out=out/android-$api
apks=app/build/outputs/apk
export PATH="$ANDROID_HOME/platform-tools:$PATH"
mkdir -p "$out"
python3 tests/rows.py web > "$out/web-rows.txt"

echo "::group::Emulator"
tests/android/emulator.sh "$api" "$kind" "$out" || exit 1
# A browser that is opened for the first time asks many questions.
adb shell "echo 'chrome --no-first-run --disable-fre --no-default-browser-check --disable-notifications' > /data/local/tmp/chrome-command-line"
adb shell am set-debug-app --persistent com.android.chrome
adb shell pm grant com.android.chrome android.permission.POST_NOTIFICATIONS 2> /dev/null
adb shell dumpsys package com.android.chrome | grep -m1 versionName | tee -a "$out/about.txt"
echo "::endgroup::"

echo "::group::Install"
adb install -r $apks/release/app-release.apk
adb install -r $apks/androidTest/release/app-release-androidTest.apk
echo "::endgroup::"

python3 tests/web/server.py "$out" "$out/web-rows.txt" 8000 &
server=$!
adb shell am instrument -w -r -e page "http://10.0.2.2:8000/index.html?name=android-$api" \
  com.kolah.keyboard.test/androidx.test.runner.AndroidJUnitRunner | tee "$out/test.txt" | grep -v "^INSTRUMENTATION_STATUS: \(class\|current\|id\|numtests\|stream=$\)"

echo "::group::The sheet in the browser of the phone"
adb shell am start -p com.android.chrome -a android.intent.action.VIEW -d "http://10.0.2.2:8000/tests/web/sheet.html?name=android-$api-browser"
for _ in $(seq 40); do [ -f "$out/android-$api-browser.txt" ] && break; sleep 2; done
adb exec-out screencap -p > "$out/android-$api-browser-screen.png"
echo "::endgroup::"
kill $server
adb pull /data/local/tmp/kolah/. "$out/" > /dev/null
adb pull /data/data/com.kolah.keyboard/files/sheet.png "$out/android-$api.png"
adb pull /data/data/com.kolah.keyboard/files/rows.txt "$out/rows.txt"
adb logcat -d -s AndroidRuntime:E kolah:I | tail -40 > "$out/crashes.txt"
for picture in "$out"/*-*.png; do case "$picture" in *-browser.png|*-screen.png|"$out/android-$api.png") ;; *) mv "$picture" "${picture%.png}-screen.png" ;; esac; done
adb emu kill
ls "$out"
grep -q "^OK (" "$out/test.txt"
