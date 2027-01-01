#!/bin/sh
# Builds the app's Xcode project (iosApp/iosApp.xcodeproj) with the identity and the brand up to date.
#   tools/ios.sh         builds it (then: open iosApp/iosApp.xcodeproj, or use the two forms below)
#   tools/ios.sh build   also compiles the app for the simulator
#   tools/ios.sh run     also installs it and opens it in whichever simulator is booted
#   tools/ios.sh build shop / run shop   the same with another of the project's apps (apps/shop-*, target Shop)
# Needs macOS with Xcode and XcodeGen (brew install xcodegen). For a real iPhone, put your Apple Developer team
# in iosApp/Local.xcconfig (DEVELOPMENT_TEAM = XXXXXXXXXX) and run from Xcode.
set -e
cd "$(dirname "$0")/.."
command -v xcodegen >/dev/null || { echo "XcodeGen is missing: brew install xcodegen"; exit 1; }
python3 -I tools/brand.py
./gradlew -q syncIosVersion
python3 -I tools/apps.py --xcode
(cd iosApp && xcodegen --quiet)
echo "Project ready: iosApp/iosApp.xcodeproj"
[ -z "$1" ] && exit 0
app="${2:-app}"
target=$(printf '%s' "$app" | awk -F'[-_]' '{ for (i = 1; i <= NF; i++) printf "%s%s", toupper(substr($i, 1, 1)), substr($i, 2) }')
[ -d "iosApp/$target" ] || { echo "There is no app $app (iosApp/$target): tools/apps.py lists them"; exit 1; }
config=iosApp/Identity.xcconfig
[ "$app" = app ] || config="iosApp/Identity-$target.xcconfig"
out=iosApp/build
# Signed for this Mac only ("-": no certificate and no Apple account). Without a signature the app has no entitlements, and iOS
# denies it the Keychain (-34018): signing in works, but the session is not kept and nothing is saved after it.
xcodebuild -project iosApp/iosApp.xcodeproj -scheme "$target" -configuration Debug -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' -derivedDataPath "$out" ARCHS=arm64 ONLY_ACTIVE_ARCH=NO \
  CODE_SIGN_STYLE=Manual CODE_SIGN_IDENTITY=- DEVELOPMENT_TEAM= -quiet build
bundle="$out/Build/Products/Debug-iphonesimulator/$target.app"
# On the simulator the entitlements travel inside the executable: the Keychain needs the app's id there.
otool -X -s __TEXT __entitlements "$bundle/$target" | grep -q . ||
  { echo "$bundle has no entitlements: it could not keep the session in the Keychain"; exit 1; }
echo "App compiled: $bundle"
[ "$1" = "run" ] || exit 0
id=$(sed -n 's/^APP_BUNDLE_ID = //p' "$config")
xcrun simctl install booted "$bundle"
xcrun simctl launch booted "$id"
