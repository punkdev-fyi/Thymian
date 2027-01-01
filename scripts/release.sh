#!/usr/bin/env bash
# Builds a signed release APK and publishes it as a GitHub release, so the
# phone can download and sideload it (README, Install). Run by hand on the
# release Mac only: it needs the release keystore passwords, and publishing
# creates a tag on GitHub, which only the project's owner does (datum 0.1).
#     ./scripts/release.sh
#     ./scripts/release.sh --build-only
# The second only builds and checks the signed app from the last commit, leaves
# it in build/release and publishes nothing.
#
# The version comes from versionName in app/build.gradle.kts, and CHANGELOG.md
# must already have a section for it to publish. Passwords are read from
# THYMIAN_KEYSTORE_PASSWORD and THYMIAN_KEY_PASSWORD, or asked for without
# echoing; they are never written to a file or printed.
set -euo pipefail

# Anything unexpected stops here, so that a mistyped option cannot publish.
if [ "$#" = 0 ]; then
    publishes=yes
elif [ "$#" = 1 ] && [ "$1" = --build-only ]; then
    publishes=no
else
    echo "usage: ./scripts/release.sh to publish, or ./scripts/release.sh --build-only" >&2
    exit 1
fi

repository_root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$repository_root"

apksigner="${ANDROID_HOME:?ANDROID_HOME is not set}/build-tools/36.0.0/apksigner"
version_name="$(sed -n 's/^ *versionName = "\([^"]*\)".*/\1/p' app/build.gradle.kts)"
tag="v$version_name"
apk_path="app/build/outputs/apk/release/app-release.apk"
published_apk_name="thymian-$version_name.apk"
# Every release carries this certificate, or phones refuse to install it over the last one (specification 7.12).
release_certificate="641c000dfd24bd4411fb21399bb5b4e00b7f78b8f906bf1d6869a89436ea7c88"
notes_file="$(mktemp)"
trap 'rm -f "$notes_file"' EXIT

fail() {
    echo "release: $1" >&2
    exit 1
}

[ -n "$version_name" ] || fail "no versionName found in app/build.gradle.kts"
[ -x "$apksigner" ] || fail "apksigner not found at $apksigner"
[ -z "$(git status --porcelain)" ] || fail "the working tree has uncommitted changes"

if [ "$publishes" = yes ]; then
    command -v gh >/dev/null || fail "the GitHub CLI (gh) is not installed"
    # The release must be exactly the pushed main branch, so the tag points at the code that was built.
    git fetch --quiet origin main
    [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || fail "HEAD is not the pushed origin/main; push first"
    if gh release view "$tag" >/dev/null 2>&1; then fail "a release $tag already exists; raise versionName and versionCode"; fi

    # Release notes are this version's CHANGELOG section.
    awk -v heading="## [$version_name]" '
        index($0, heading) == 1 { inside = 1; next }
        inside && /^## \[/ { exit }
        inside { print }
    ' CHANGELOG.md > "$notes_file"
    [ -s "$notes_file" ] || fail "CHANGELOG.md has no section headed ## [$version_name]"
fi

if [ -z "${THYMIAN_KEYSTORE_PASSWORD:-}" ]; then
    read -r -s -p "Keystore password: " THYMIAN_KEYSTORE_PASSWORD
    echo
fi
if [ -z "${THYMIAN_KEY_PASSWORD:-}" ]; then
    read -r -s -p "Key password (Enter if the same as the keystore password): " THYMIAN_KEY_PASSWORD
    echo
    THYMIAN_KEY_PASSWORD="${THYMIAN_KEY_PASSWORD:-$THYMIAN_KEYSTORE_PASSWORD}"
fi
export THYMIAN_KEYSTORE_PASSWORD THYMIAN_KEY_PASSWORD

echo "release: building $tag from $(git rev-parse --short HEAD)"
# No daemon, because one would go on holding the passwords after the build.
./gradlew --no-daemon --quiet clean check assembleRelease

echo "release: verifying the signature"
certificates="$("$apksigner" verify --print-certs "$apk_path")"
grep -E "Signer #1 certificate (DN|SHA-256 digest)" <<<"$certificates"
grep -qxF "Signer #1 certificate SHA-256 digest: $release_certificate" <<<"$certificates" ||
    fail "the app is signed with the wrong key"

mkdir -p build/release
cp "$apk_path" "build/release/$published_apk_name"
(cd build/release && shasum -a 256 "$published_apk_name" > "$published_apk_name.sha256")
if [ "$publishes" = no ]; then
    echo "release: done; the signed app is build/release/$published_apk_name, and nothing was published"
    exit 0
fi

echo "release: publishing $tag to GitHub"
gh release create "$tag" "build/release/$published_apk_name" \
    --target "$(git rev-parse HEAD)" \
    --title "Thymian $version_name" \
    --notes-file "$notes_file"
echo "release: done; the APK is attached to $tag"
