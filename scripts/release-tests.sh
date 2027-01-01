#!/bin/sh
# Tests release.sh in a throwaway repository, with stand ins for Gradle, apksigner and gh, so nothing
# is signed or published. A real signed build needs the real key, so that part is only ever run by hand.
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d "${TMPDIR:-/tmp}/thymian-release-tests.XXXXXX")
trap 'rm -rf "$work"' EXIT
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE THYMIAN_KEYSTORE_PASSWORD THYMIAN_KEY_PASSWORD
count=0
broken() { cat "$work/out"; echo "FAILED: $1: $label" >&2; exit 1; }

certificate=641c000dfd24bd4411fb21399bb5b4e00b7f78b8f906bf1d6869a89436ea7c88
mkdir -p "$work/bin" "$work/sdk/build-tools/36.0.0"
# Notes what it was asked, and knows of no release.
printf '#!/bin/sh\necho "$*" >>"%s/gh"\n[ "$2" != view ]\n' "$work" >"$work/bin/gh"
printf '#!/bin/sh\necho "Signer #1 certificate DN: CN=Test"\necho "Signer #1 certificate SHA-256 digest: $(cat "%s/signer")"\n' \
    "$work" >"$work/sdk/build-tools/36.0.0/apksigner"
chmod +x "$work/bin/gh" "$work/sdk/build-tools/36.0.0/apksigner"
PATH=$work/bin:$PATH; export PATH
ANDROID_HOME=$work/sdk; export ANDROID_HOME
[ "$(command -v gh)" = "$work/bin/gh" ] || { echo "FAILED: the real gh would be used" >&2; exit 1; }

git init -q --bare -b main "$work/remote"
git init -q -b main "$work/repo"
cd "$work/repo"
git config user.name Test; git config user.email test@example.invalid
git config commit.gpgsign false; git config core.hooksPath /dev/null
git remote add origin "$work/remote"
mkdir scripts app
cp "$root/scripts/release.sh" scripts/
echo 'build/' >.gitignore
echo '        versionName = "9.8.7"' >app/build.gradle.kts
printf '# Changelog\n\n## [9.8.7] - 2027-01-01\n\nNotes.\n' >CHANGELOG.md
# Notes that it ran, then makes the app or fails, as the test asks.
cat >gradlew <<STUB
#!/bin/sh
touch "$work/built"
[ ! -e "$work/break" ] || exit 1
mkdir -p app/build/outputs/apk/release
echo app >app/build/outputs/apk/release/app-release.apk
STUB
chmod +x gradlew
git add .; git commit -qm 'Initial commit'; git push -q origin main

run() {
    rm -rf "$work/built" "$work/gh" build app/build
    printf 'typed-keystore\ntyped-key\n' | bash scripts/release.sh "$@" >"$work/out" 2>&1 && ended=well || ended=badly
    ! grep -q 'typed-' "$work/out" || broken "showed a password"
    [ -e "$work/built" ] && built=yes || built=no
    grep -q '^release create ' "$work/gh" 2>/dev/null && published=yes || published=no
}
# expects LABEL ENDED BUILT PUBLISHED WORDS [OPTION...]
expects() {
    label=$1 wanted="$2 $3 $4" words=$5; shift 5
    run "$@"
    [ "$ended $built $published" = "$wanted" ] || broken "ended, built, published were '$ended $built $published', not '$wanted'"
    grep -qFe "$words" "$work/out" || broken "did not say '$words'"
    count=$((count + 1))
}

echo "$certificate" >"$work/signer"
expects "only builds" well yes no "nothing was published" --build-only
[ ! -e "$work/gh" ] || broken "asked GitHub something"
(cd build/release && shasum -a 256 -c thymian-9.8.7.apk.sha256) >/dev/null || broken "left no app that matches its digest"
expects "publishes with no option" well yes yes "the APK is attached to v9.8.7"
grep -q '^release create v9.8.7 .*thymian-9.8.7.apk' "$work/gh" || broken "published the wrong thing"
expects "a mistyped option" badly no no "usage" --build-onyl
expects "an empty option" badly no no "usage" ""
expects "one option too many" badly no no "usage" --build-only --build-only

echo 0000 >"$work/signer"
expects "the wrong key, only building" badly yes no "wrong key" --build-only
expects "the wrong key, publishing" badly yes no "wrong key"
echo "$certificate" >"$work/signer"

touch "$work/break"
expects "a broken build" badly yes no "building v9.8.7" --build-only
[ ! -e build/release ] || broken "left an app behind"
rm "$work/break"

echo new >unexpected
expects "a file git does not know, only building" badly no no "uncommitted changes" --build-only
expects "a file git does not know, publishing" badly no no "uncommitted changes"
git add unexpected; git commit -qm 'Not pushed'
expects "a commit not pushed, only building" well yes no "nothing was published" --build-only
expects "a commit not pushed, publishing" badly no no "push first"
echo "$count tests of the release script passed"
