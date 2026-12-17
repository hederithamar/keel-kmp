#!/bin/bash
# Assembles the rules and runs each tests/*_test.py in a clean emulator (Auth + Firestore, project demo-keel: demo-*
# projects do not ask for credentials). With names, runs only those: tests/run.sh account access
# Exits with a non-zero code if any test fails.
set -u
cd "$(dirname "$0")/.."   # backend/firebase
python3 -I ../../tools/rules.py || exit 1

if [ "$#" -gt 0 ]; then
  files=(); for n in "$@"; do files+=("tests/${n%_test.py}_test.py"); done
else
  files=(tests/*_test.py)
fi

failed=()
for f in "${files[@]}"; do
  echo "== $f"
  # The emulator is on this machine: without the shell proxy.
  out=$(env -u HTTP_PROXY -u HTTPS_PROXY -u http_proxy -u https_proxy -u ALL_PROXY -u all_proxy \
    NO_PROXY=127.0.0.1,localhost no_proxy=127.0.0.1,localhost \
    firebase emulators:exec --only auth,firestore --project demo-keel "python3 -I $f" 2>&1)
  code=$?
  # Of the emulator output only the test part matters; the whole output if it failed.
  if [ $code -ne 0 ]; then echo "$out"; failed+=("$f"); else echo "$out" | grep -E "tests, all passed|FAILED" ; fi
done

# The app itself against the rules: what it writes to grant, redeem and remove roles (RoleGrantsEmulatorTest). Only
# in the full run; `--rerun` because for Gradle nothing changed between a run with the emulator and one without it.
if [ "$#" -eq 0 ]; then
  echo "== the app against the rules (:foundation:data:jvmTest RoleGrantsEmulatorTest)"
  out=$(env -u HTTP_PROXY -u HTTPS_PROXY -u http_proxy -u https_proxy -u ALL_PROXY -u all_proxy \
    NO_PROXY=127.0.0.1,localhost no_proxy=127.0.0.1,localhost \
    firebase emulators:exec --only auth,firestore --project demo-keel \
    "../../gradlew -p ../.. -q :foundation:data:jvmTest --tests '*RoleGrantsEmulatorTest' --rerun" 2>&1)
  if [ $? -ne 0 ]; then echo "$out"; failed+=("RoleGrantsEmulatorTest"); else echo "   passed"; fi
fi

echo
if [ ${#failed[@]} -gt 0 ]; then
  echo "Failed: ${failed[*]}"
  exit 1
fi
echo "All passed: ${#files[@]} files."
