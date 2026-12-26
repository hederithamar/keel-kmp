#!/bin/sh
# What must pass before every commit to the base: role catalog and rules up to date, code limits, all the
# tests (app, server and optional modules) and the three platforms compiling. Usage: tools/verify.sh  (needs JDK 21 and ANDROID_HOME;
# the rules tests also need the Firebase CLI).
# On a Mac it does everything; elsewhere (the CI on Linux) it skips iOS and says so: before pushing or tagging, run it
# on a Mac.
set -e
cd "$(dirname "$0")/.."
mac=false
[ "$(uname)" = "Darwin" ] && mac=true

echo "1/5 Roles, rules, brand and the project setup"
python3 -I tools/roles.py --check
python3 -I tools/rules.py --check
python3 -I tools/brand.py --check
python3 -I tools/texts.py --check
python3 -I tools/migrations.py --check
python3 -I tools/plans.py --check
python3 -I tools/flows.py --check
python3 -I tools/combinations.py --check
python3 -I tools/components.py --check
python3 -I tools/test_architecture.py 2>/dev/null || { python3 -I tools/test_architecture.py; exit 1; }
python3 -I tools/architecture.py
# Inside the thorough setup test (test_setup.py --thorough runs this script in the freshly created project) the setup is not repeated.
[ -n "$KEEL_INSIDE_SETUP" ] || python3 -I tools/test_setup.py

echo "2/5 Server: functions and rules in the emulator"
python3 -I backend/firebase/functions/test_role_notices.py
python3 -I backend/firebase/functions/test_account_deletion.py
python3 -I backend/firebase/functions/test_purchases.py
python3 -I backend/firebase/functions/test_purchases_functions.py
python3 -I backend/cloudflare/test/test_publish.py
if command -v node >/dev/null 2>&1; then
  node --test --test-reporter=dot backend/cloudflare/test/*.test.js
else
  echo "   NOT TESTED: the content gate (Node is missing)"
fi
if command -v firebase >/dev/null 2>&1; then
  backend/firebase/tests/run.sh
else
  echo "   NOT TESTED: the Firestore rules (the Firebase CLI is missing: npm i -g firebase-tools)"
fi

echo "3/5 Code limits (detekt)"
./gradlew -Pkeel.extras=all detekt -q

echo "4/5 Tests (and the smoke test: the whole app with the fake backend)"
./gradlew -Pkeel.extras=all jvmTest :apps:app-desktop:test :detekt-rules:test -q
# The local database migrations take every saved version to today's.
./gradlew -Pkeel.extras=all :extras:database:verifySqlDelightMigration -q

echo "5/5 Android, iOS and desktop"
# The optional modules (extras/) too, on all their platforms, even though no app in the base uses them.
extras=""
for dir in extras/*/; do [ -f "${dir}build.gradle.kts" ] && extras="$extras :extras:$(basename "$dir"):assemble"; done
# shellcheck disable=SC2086
ios=""
$mac && ios=":apps:app-shared:compileKotlinIosSimulatorArm64"
# shellcheck disable=SC2086
./gradlew -Pkeel.extras=all :apps:app-android:assembleDebug $ios :apps:app-desktop:compileKotlin $extras -q
# And every module on Android and iOS, whether the base's app uses it or not: one that nobody connects yet (a foundation
# waiting for its feature) also has to compile, or it fails the day a project uses it.
if $mac; then
  ./gradlew -Pkeel.extras=all compileAndroidMain compileKotlinIosSimulatorArm64 -q
else
  ./gradlew -Pkeel.extras=all compileAndroidMain -q
  echo "   NOT TESTED: iOS (it needs macOS; run tools/verify.sh on a Mac before pushing or tagging)"
fi
# The local database on web too (the only optional module that has it).
./gradlew -Pkeel.extras=all -Pkeel.target.web=true :extras:database:compileKotlinWasmJs -q
# The sets of optional modules in config/combinations.toml: all of them are configured; the `thorough` ones, connected to the app.
python3 -I tools/combinations.py --test
# No dependency of the app carries a license outside config/licenses.toml.
python3 -I tools/licenses.py --check

if $mac; then echo "All passed."; else echo "All passed, except iOS (it needs macOS)."; fi
