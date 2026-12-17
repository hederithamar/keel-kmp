#!/bin/sh
# Builds the app's Xcode project (iosApp/iosApp.xcodeproj) with the identity and the brand up to date.
#   tools/ios.sh         builds it (then: open iosApp/iosApp.xcodeproj, or use the two forms below)
#   tools/ios.sh build   also compiles the app for the simulator
#   tools/ios.sh run     also installs it and opens it in whichever simulator is booted
# Needs macOS with Xcode and XcodeGen (brew install xcodegen). For a real iPhone, put your Apple Developer team
# in iosApp/Local.xcconfig (DEVELOPMENT_TEAM = XXXXXXXXXX) and run from Xcode.
set -e
cd "$(dirname "$0")/.."
command -v xcodegen >/dev/null || { echo "XcodeGen is missing: brew install xcodegen"; exit 1; }
python3 -I tools/brand.py
./gradlew -q syncIosVersion
(cd iosApp && xcodegen --quiet)
echo "Project ready: iosApp/iosApp.xcodeproj"
[ -z "$1" ] && exit 0
out=iosApp/build
xcodebuild -project iosApp/iosApp.xcodeproj -scheme App -configuration Debug -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' -derivedDataPath "$out" ARCHS=arm64 ONLY_ACTIVE_ARCH=NO \
  CODE_SIGNING_ALLOWED=NO -quiet build
app="$out/Build/Products/Debug-iphonesimulator/App.app"
echo "App compiled: $app"
[ "$1" = "run" ] || exit 0
id=$(sed -n 's/^APP_BUNDLE_ID = //p' iosApp/Identity.xcconfig)
xcrun simctl install booted "$app"
xcrun simctl launch booted "$id"
