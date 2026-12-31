#!/bin/bash
# Installs a finished app on an emulator that is running, chooses its keyboard and opens it.
#
#     tests/android/installed.sh Kolah-Keyboard-1.0.apk picture.png
set -euo pipefail
apk=$1 picture=$2
keyboard=com.kolah.keyboard/.KolahKeyboard
adb install -r "$apk"
adb shell ime enable $keyboard
adb shell ime set $keyboard
adb shell am start -W -n com.kolah.keyboard/.MainActivity
sleep 4
adb shell uiautomator dump /sdcard/window.xml > /dev/null
place=$(adb shell cat /sdcard/window.xml | grep -o 'resource-id="com.kolah.keyboard:id/field"[^>]*' | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
read -r left top right bottom <<< "$place"
adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
sleep 5
adb exec-out screencap -p > "$picture"
adb shell dumpsys input_method | grep -m1 "mCurMethodId\|mSelectedMethodId" | grep "$keyboard"
adb shell dumpsys input_method | grep -m1 "mInputShown=true"
echo "installed, chosen and open"
