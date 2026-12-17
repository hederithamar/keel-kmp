#!/bin/sh
# The end-to-end flows (.maestro/): the real app on an Android phone or emulator, tapped like a person would.
#   tools/e2e.sh                         builds the debug app, installs it and runs every flow
#   tools/e2e.sh roles.yaml              only that one
#   tools/e2e.sh --no-build [flow.yaml]  with the app already built (CI builds it before starting the emulator)
# Needs Maestro (https://maestro.mobile.dev) and one device connected; with several, choose it with ANDROID_SERIAL.
# The device must be in English: the flows look for the app's English texts. They take long, so they are not part of
# tools/verify.sh: in GitHub they run on a PR that carries the `e2e` label.
set -e
cd "$(dirname "$0")/.."
command -v maestro >/dev/null || { echo "Maestro is missing: https://maestro.mobile.dev"; exit 1; }
adb="${ANDROID_HOME:+$ANDROID_HOME/platform-tools/}adb"
if [ "$1" = "--no-build" ]; then shift; else ./gradlew :apps:app-android:assembleDebug -q; fi
out=apps/app-android/build/outputs/apk/debug
id=$(python3 -I -c 'import json, sys; print(json.load(open(sys.argv[1]))["applicationId"])' "$out/output-metadata.json")
"$adb" ${ANDROID_SERIAL:+-s "$ANDROID_SERIAL"} install -r "$out"/*.apk >/dev/null
# A slow emulator shows "… isn't responding" for the launcher on top of the app, and the flows cannot see under it.
"$adb" ${ANDROID_SERIAL:+-s "$ANDROID_SERIAL"} shell settings put global hide_error_dialogs 1 || true
# shellcheck disable=SC2086
maestro ${ANDROID_SERIAL:+--device "$ANDROID_SERIAL"} test -e APP_ID="$id" ".maestro/${1:-}"
