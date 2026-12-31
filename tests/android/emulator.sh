#!/bin/bash
# Starts an emulator that is ready for a test, and leaves it running.
#
#     tests/android/emulator.sh 36 google_apis out/android-36
set -uo pipefail
api=$1 kind=$2 out=$3
image="system-images;android-$api;$kind;x86_64"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
# The tool that makes a phone and the emulator would look in two folders on some computers.
export ANDROID_AVD_HOME=${ANDROID_AVD_HOME:-$HOME/.android/avd}
mkdir -p "$out" "$ANDROID_AVD_HOME"

yes | sdkmanager --install emulator "$image" > "$out/sdk.log" 2>&1 || tail -5 "$out/sdk.log"
echo no | avdmanager --silent create avd --force --name phone --package "$image" --device pixel_6
# Old images give each program so little memory that Google's own programs crash.
printf 'vm.heapSize=384M\nhw.ramSize=4096M\nhw.keyboard=no\n' >> "$ANDROID_AVD_HOME/phone.avd/config.ini"

start() {
  nohup emulator -avd phone -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 4096 > "$out/emulator.log" 2>&1 &
  phone=$!
  for _ in $(seq 150); do
    [ "$(adb shell getprop sys.boot_completed 2> /dev/null | tr -d '\r')" = 1 ] && break
    if ! kill -0 $phone 2> /dev/null; then
      tail -20 "$out/emulator.log"
      return 1
    fi
    sleep 3
  done
  adb root > /dev/null
  sleep 3
  adb wait-for-device
  adb shell input keyevent 82
  for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
    adb shell settings put global $scale 0
  done
  # A slow emulator complains about its own programs, right over the one that is tested.
  adb shell settings put global hide_error_dialogs 1
  sleep 20
}

# Whether the middle of the screen shows anything but black. The numbers before the picture tell its size.
shows_something() {
  adb exec-out screencap | python3 -c '
import struct, sys
data = sys.stdin.buffer.read()
width, height = struct.unpack("<II", data[:8])
line, first = width * 4, len(data) - width * height * 4
middle = data[first + height // 8 * line : first + height * 7 // 8 * line]
sys.exit(len(middle.translate(None, b"\0\xff")) < 1000)'
}

# Now and then an emulator starts without its home screen. Nothing can be tested on it then.
for _ in 1 2 3; do
  start || exit 1
  for _ in $(seq 8); do
    shows_something && break 2
    adb shell input keyevent KEYCODE_WAKEUP
    adb shell input keyevent KEYCODE_HOME
    sleep 5
  done
  echo "The screen of this emulator stays black. It is started again."
  adb emu kill
  wait $phone
  sleep 5
done
adb shell getprop ro.build.fingerprint | tee "$out/about.txt"
