#!/bin/sh
# Brings into this project what is new in the base (the `base` remote) up to a tagged version.
#   tools/update_base.sh v0.2.0
# It runs `git fetch base` and `git merge` of that version. What is generated (role catalog, rules, logo, icons) is not
# resolved by hand: if it conflicts, either side is taken and it is generated again from your configuration. Your
# README.md stays as you have it (the base's lands in BASE.md). Anything else that conflicts
# (identity.properties, config/*.toml, apps/app-*) is left for you to resolve.
# Before the merge it applies that version's migrations (config/migrations.toml: what the base moved or renamed) and
# at the end it records in project.toml which version you ended up on. What each version brings: CHANGELOG.md.
set -e
cd "$(dirname "$0")/.."
[ -n "$1" ] || { echo "Tell me the version: tools/update_base.sh v0.2.0  (the ones there are: git ls-remote --tags base)"; exit 1; }
git remote get-url base >/dev/null 2>&1 || { echo "The base remote is missing: git remote add base <url of the base>"; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "You have uncommitted changes: commit them or set them aside before updating."; exit 1; }
git fetch --quiet base "refs/tags/$1:refs/tags/base-$1"
generated="foundation/domain/src/commonMain/kotlin/dev/keel/foundation/domain/Permissions.kt
foundation/domain/src/commonMain/kotlin/dev/keel/foundation/domain/RoleCatalog.kt
foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/BrandMarkShapes.kt
backend/firebase/rules/31-catalog.rules
backend/firebase/functions/catalog.json
backend/firebase/functions/texts.json
backend/firebase/functions/plans.json
extras/purchases/src/commonMain/kotlin/dev/keel/extras/purchases/KeelPlans.kt
backend/firebase/firestore.rules
apps/app-android/src/main/res/drawable
apps/app-android/src/main/res/mipmap/ic_launcher.xml
apps/app-desktop/icons
iosApp/App/Assets.xcassets
foundation/common/src/commonMain/kotlin/dev/keel/foundation/common/Texts.kt
apps/app-android/src/main/res/xml/locales_config.xml
iosApp/Shared/en.lproj
iosApp/Shared/es.lproj
foundation/designsystem/src/jvmTest/snapshots"
python3 -I tools/migrations.py before "base-$1"
if ! git merge --no-ff --no-commit "base-$1"; then
  # What is generated: the base's version is taken and it is regenerated below.
  for f in $generated; do git checkout --theirs -- "$f" 2>/dev/null || true; done
fi
# The README belongs to the project (the setup left the base's in BASE.md): yours stays, and BASE.md now says what
# the base you are moving up to brings.
if [ -f BASE.md ]; then
  git checkout HEAD -- README.md
  git show "base-$1:README.md" > BASE.md
  git add -- README.md BASE.md
fi
# A project may have removed a generator along with its module (tools/plans.py with extras/purchases): it is skipped.
for g in roles rules brand texts plans; do
  if [ -f "tools/$g.py" ]; then python3 -I "tools/$g.py"; fi
done
# Only what exists in this project: a removed module leaves its generated paths behind.
for f in $generated; do
  if [ -e "$f" ]; then git add -- "$f"; fi
done
if git rev-parse -q --verify MERGE_HEAD >/dev/null; then
  # It is recorded in the same merge commit, also if you finish it by hand.
  python3 -I tools/migrations.py after "base-$1" "$1"
  git add -- project.toml
fi
if [ -n "$(git diff --name-only --diff-filter=U)" ]; then
  echo "There are conflicts left that are yours:"; git diff --name-only --diff-filter=U
  echo "Resolve them, run tools/verify.sh and finish with: git commit"
  exit 1
fi
if git diff --cached --quiet && ! git rev-parse -q --verify MERGE_HEAD >/dev/null; then
  echo "You were already on $1: there is nothing new to bring in."
  exit 0
fi
git commit --quiet -m "Update the base to $1"
echo "Base updated to $1. Run tools/verify.sh before going on."
echo "If your brand is not the factory one and the base changed components, record the catalog snapshots again:"
echo "  KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests \"*CatalogSnapshotTest*\""
