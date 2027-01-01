#!/bin/sh
# Every check, then the debug app. The hooks run this on a copy, and CI runs it too.
# It never builds a release, so it never needs the release keystore.
set -eu
cd "$(dirname "$0")"
for script in build.sh .githooks/*.sh .githooks/commit-msg .githooks/pre-commit .githooks/pre-push .githooks/tests/*.sh scripts/repository*.sh scripts/release-tests.sh scripts/make-picture.sh; do
    sh -n "$script"
done
bash -n scripts/release.sh
sh scripts/repository-tests.sh
sh scripts/repository.sh
sh scripts/release-tests.sh
ANDROID_HOME=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export ANDROID_HOME
./gradlew --build-cache --console=plain -q check assembleDebug
