#!/bin/bash
# Draws the test sheet on a Mac, an iPhone and an iPad, and looks at the cap in programs of each.
#
#     tests/apple/run.sh out/apple
set -uo pipefail
cd "$(dirname "$0")/../.."
out=${1:-out/apple}
mkdir -p "$out"
python3 tests/rows.py apple > "$out/rows.txt"
python3 tests/rows.py web > "$out/web-rows.txt"
{ sw_vers; xcodebuild -version; } > "$out/about.txt"
word=$(printf 'MOJi\xcd\x8fLM')
characters() { python3 -c 'import sys; print(" ".join(f"U+{ord(c):04X}" for c in sys.stdin.buffer.read().decode()))'; }

echo "::group::Core Text on the Mac"
swiftc -O tests/apple/Sheet.swift tests/apple/main.swift -o "$out/sheet" &&
  "$out/sheet" "$out/rows.txt" fonts/ttf "$out/macos-coretext.png" | tee "$out/macos-coretext-glyphs.log"
rm -f "$out/sheet"
printf %s "$word" | pbcopy
echo "The clipboard of the Mac: $(pbpaste | characters)" | tee "$out/macos-clipboard.log"
echo "::endgroup::"

python3 tests/web/server.py "$out" "$out/web-rows.txt" 8000 &
server=$!
sleep 1

echo "::group::Browsers of the Mac"
open -a Safari "http://localhost:8000/tests/web/sheet.html?name=macos-safari"
for _ in $(seq 90); do [ -f "$out/macos-safari.txt" ] && break; sleep 2; done
open -a Safari "http://localhost:8000/index.html"
sleep 15
screencapture -x "$out/macos-safari-screen.png"
osascript -e 'quit app "Safari"' || true
for browser in chrome firefox; do
  python3 tests/web/drive.py $browser "macos-$browser" http://localhost:8000/tests/web/sheet.html "$out"
done
echo "::endgroup::"

echo "::group::TextEdit"
mkdir -p ~/Library/Fonts
cp fonts/ttf/KolahSans*.ttf fonts/ttf/KolahElegant*.ttf ~/Library/Fonts/
sleep 3
cat > "$out/letter.rtf" <<'RTF'
{\rtf1\ansi\ansicpg1252\deff0{\fonttbl{\f0 KolahSans-Bold;}{\f1 KolahSansBlue-Bold;}{\f2 KolahElegantBlue-Regular;}{\f3 Helvetica;}}
\f0\fs112 MOJi\u847 ?LM\par
\f1 MOJi\u847 ?LM\par
\f2 MOJi\u847 ?LM\par
\f3 MOJi\u847 ?LM\par
}
RTF
open -a TextEdit "$out/letter.rtf"
sleep 30
osascript -e 'tell application "TextEdit" to activate' || true
sleep 3
screencapture -x "$out/macos-textedit-screen.png"
osascript -e 'quit app "TextEdit"' || true
echo "::endgroup::"

samples/apple/simulator.sh "$out/KolahSample.app"

for name in iphone ipad; do
  # The first device of its kind with the newest iOS on this Mac.
  read -r id device < <(xcrun simctl list devices available -j | python3 -c "
import json, re, sys
runs = {tuple(map(int, re.findall(r'\d+', run))): all for run, all in json.load(sys.stdin)['devices'].items() if '.iOS-' in run and all}
newest = max(runs)
one = next(one for one in runs[newest] if one['name'].lower().startswith(sys.argv[1]))
print(one['udid'], one['name'], 'with iOS', '.'.join(map(str, newest)))" $name)
  echo "::group::$device"
  echo "$name: $device" >> "$out/about.txt"
  xcrun simctl boot "$id"
  xcrun simctl bootstatus "$id" -b
  xcrun simctl status_bar "$id" override --time 9:41 || true

  xcrun simctl install "$id" "$out/KolahSample.app"
  xcrun simctl launch "$id" com.kolah.sample
  sleep 15
  xcrun simctl io "$id" screenshot "$out/$name-app-screen.png"
  files=$(xcrun simctl get_app_container "$id" com.kolah.sample data)/Documents
  cat "$files/kolah.txt" "$files/system.txt" | tee "$out/$name-app.log"
  cp "$files/sheet.png" "$out/$name-coretext.png"
  echo "The clipboard of $device: $(xcrun simctl pbpaste "$id" | characters)" | tee -a "$out/$name-app.log"

  # The messages of iOS, which draw with the font of the system, as WhatsApp does.
  xcrun simctl openurl "$id" "sms:5550123&body=MOJi%CD%8FLM"
  sleep 40
  xcrun simctl io "$id" screenshot "$out/$name-messages-screen.png"

  xcrun simctl openurl "$id" "http://localhost:8000/tests/web/sheet.html?name=$name-safari"
  for _ in $(seq 60); do [ -f "$out/$name-safari.txt" ] && break; sleep 2; done
  xcrun simctl openurl "$id" "http://localhost:8000/index.html"
  sleep 10
  xcrun simctl io "$id" screenshot "$out/$name-safari-screen.png"
  xcrun simctl shutdown "$id"
  echo "::endgroup::"
done
kill $server
rm -rf "$out/KolahSample.app"
ls "$out"
