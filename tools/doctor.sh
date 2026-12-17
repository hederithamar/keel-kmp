#!/bin/sh
# Checks that this computer has what the project needs and says what is missing and how to get it. It changes nothing.
# Usage: tools/doctor.sh     (exits with an error only if something essential is missing)
#
#   ✓ present     ✗ missing and essential     · missing, but only for what it says
cd "$(dirname "$0")/.."
missing=0
ok() { echo "  ✓ $1"; }
bad() { echo "  ✗ $1"; echo "      $2"; missing=1; }
optional() { echo "  · $1"; echo "      $2"; }
value() { [ -f local.properties ] && sed -n "s/^$1=//p" local.properties | head -1; }

echo "To compile"
java_bin="${JAVA_HOME:+$JAVA_HOME/bin/}java"
version=$("$java_bin" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1)
if [ "$version" = "21" ]; then ok "JDK 21"
else bad "JDK 21 (found: ${version:-none})" "Install Temurin 21 and point JAVA_HOME at it."; fi

sdk="${ANDROID_HOME:-$(value sdk.dir)}"
if [ -n "$sdk" ] && [ -d "$sdk/platforms" ]; then ok "Android SDK ($sdk)"
else bad "Android SDK" "Install it with Android Studio and set ANDROID_HOME, or sdk.dir in local.properties."; fi

if python3 -I -c 'import sys, tomllib; sys.exit(sys.version_info < (3, 11))' 2>/dev/null; then ok "Python $(python3 -I -c 'import platform; print(platform.python_version())')"
else bad "Python 3.11 or newer" "The tools in tools/ read TOML with it."; fi

if git rev-parse --git-dir >/dev/null 2>&1; then
  commits=$(git rev-list --count HEAD 2>/dev/null || echo 0)
  if [ "$commits" -gt 1 ]; then ok "git, with history ($commits commits: the build number comes from there)"
  else optional "git without history" "The build number comes from the commits: to publish, compile from a full clone."; fi
else bad "git" "The project is not in a repository: the build number and updating the base need it."; fi

echo "For iOS and the icons (Mac only)"
if [ "$(uname)" = "Darwin" ]; then
  if xcodebuild -version >/dev/null 2>&1; then ok "$(xcodebuild -version | head -1)"
  else optional "Xcode" "Without it the iOS app does not compile. Install it from the App Store and open it once."; fi
  if command -v xcodegen >/dev/null 2>&1; then ok "XcodeGen"
  else optional "XcodeGen" "tools/ios.sh builds the Xcode project with it: brew install xcodegen"; fi
  if command -v swift >/dev/null 2>&1 && command -v sips >/dev/null 2>&1 && command -v iconutil >/dev/null 2>&1; then ok "swift, sips and iconutil (they draw the icons)"
  else optional "swift, sips or iconutil" "tools/brand.py will not be able to draw the iOS and desktop icons."; fi
else
  optional "Not a Mac" "iOS and the iOS and desktop icons are only built on macOS; everything else works."
fi

echo "To test the server"
if command -v firebase >/dev/null 2>&1; then ok "Firebase CLI ($(firebase --version 2>/dev/null | head -1))"
else optional "Firebase CLI" "Without it tools/verify.sh does not test the rules: npm i -g firebase-tools"; fi

echo "To test end to end"
if command -v maestro >/dev/null 2>&1; then ok "Maestro"
else optional "Maestro" "Without it tools/e2e.sh does not run the flows in .maestro/: https://maestro.mobile.dev"; fi

echo "The configuration (local.properties)"
if [ ! -f local.properties ]; then
  optional "There is no local.properties" "The app runs with the fake backend (demo account). The keys are in foundation/common/build.gradle.kts."
else
  for key in keel.firebase.apiKey keel.firebase.projectId keel.layouts.baseUrl keel.google.webClientId; do
    if [ -n "$(value "$key")" ] || [ -n "$(value "keel.dev.${key#keel.}")" ]; then ok "$key"
    else optional "$key" "Without it that part uses the demo; a release build does not compile."; fi
  done
  if [ "$(value keel.logNetwork)" = "true" ]; then optional "keel.logNetwork=true" "It logs the addresses the app requests: remove it before publishing."; fi
fi

echo "The project"
id=$(sed -n 's/^app.id=//p' identity.properties)
if [ -f project.toml ] && [ "$id" = "dev.keel.app" ]; then
  optional "identity.properties still has the sample id ($id)" "Set your app's before publishing it: it cannot be changed afterwards."
else ok "Identity: $(sed -n 's/^app.name=//p' identity.properties) ($id), version $(sed -n 's/^app.version=//p' identity.properties)"; fi
if [ -f project.toml ]; then ok "Born from base $(sed -n 's/^version = "\(.*\)"/\1/p' project.toml) ($(sed -n 's/^commit = "\(.*\)"/\1/p' project.toml))"; fi

echo
if [ "$missing" = 0 ]; then echo "Ready to compile. To check everything: tools/verify.sh"
else echo "What is marked with ✗ is missing."; fi
exit $missing
