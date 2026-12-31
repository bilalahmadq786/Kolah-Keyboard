#!/bin/bash
# Builds the sample for the iPhone and iPad simulator without an Xcode project.
#
#     samples/apple/simulator.sh out/KolahSample.app
#
# In your own app Xcode does all of this. Only the list of fonts in Info.plist is needed there.
set -euo pipefail
cd "$(dirname "$0")/../.."
app=$1
rm -rf "$app"
mkdir -p "$app"
cp fonts/ttf/*.ttf "$app/"
python3 tests/rows.py apple > "$app/rows.txt"
python3 - "$app" <<'PY'
import plistlib, sys
from pathlib import Path
app = Path(sys.argv[1])
plistlib.dump({
    "CFBundleIdentifier": "com.kolah.sample",
    "CFBundleName": "Kolah Sample",
    "CFBundleExecutable": "KolahSample",
    "CFBundlePackageType": "APPL",
    "CFBundleVersion": "1",
    "CFBundleShortVersionString": "1.0",
    "MinimumOSVersion": "17.0",
    "UIDeviceFamily": [1, 2],
    "UILaunchScreen": {},
    "UIAppFonts": sorted(font.name for font in app.glob("*.ttf")),
}, open(app / "Info.plist", "wb"))
PY
xcrun -sdk iphonesimulator swiftc -parse-as-library -O -D SHEET -target "$(uname -m)-apple-ios17.0-simulator" \
  samples/apple/KolahSample.swift tests/apple/Sheet.swift -o "$app/KolahSample"
codesign --force --sign - "$app"
