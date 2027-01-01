#!/bin/sh
# Makes the README's picture, docs/images/widget.png: the real widget, drawn by Thymian's
# own code with an invented time, place and weather, over a home screen drawn by
# DrawnHomeScreen.kt. It is made on an emulator and never on a phone. It uses the one that
# is running, or starts one and stops it again. POSIX sh, from anywhere:
#     sh scripts/make-picture.sh [FILE]
# THYMIAN_EMULATOR names the one to start, with Android 14 (API 34) unless you say otherwise.
set -eu
repository_root=$(cd "$(dirname "$0")/.." && pwd)
output_file=${1:-"$repository_root/docs/images/widget.png"}
case $output_file in
    /*) ;;
    *) output_file=$PWD/$output_file ;;
esac
cd "$repository_root"
ANDROID_HOME=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export ANDROID_HOME
adb=$ANDROID_HOME/platform-tools/adb
package=fyi.punkdev.thymian
picture=widget-picture.png
fail() { echo "make-picture: $*" >&2; exit 1; }

./gradlew --console=plain -q :app:assembleDebug :app:assembleDebugAndroidTest

work=$(mktemp -d "${TMPDIR:-/tmp}/thymian-picture.XXXXXX")
started=
clean_up() {
    if [ -n "$started" ]; then
        "$adb" -s "$emulator" emu kill >/dev/null 2>&1 || kill "$started" 2>/dev/null || true
        wait "$started" 2>/dev/null || true
    fi
    rm -rf "$work"
}
trap clean_up EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

emulator=$("$adb" devices | sed -n 's/^\(emulator-[0-9]*\)[[:space:]]*device$/\1/p' | head -1)
if [ -z "$emulator" ]; then
    emulator=emulator-5584
    "$ANDROID_HOME/emulator/emulator" -avd "${THYMIAN_EMULATOR:-Thymian_API_34}" -port 5584 \
        -no-window -no-audio -no-boot-anim -no-snapshot-save >"$work/emulator" 2>&1 &
    started=$!
fi
attempt=0
until [ "$("$adb" -s "$emulator" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do
    [ -z "$started" ] || kill -0 "$started" 2>/dev/null || { cat "$work/emulator" >&2; fail "the emulator did not start"; }
    attempt=$((attempt + 1))
    [ "$attempt" -lt 120 ] || fail "the emulator did not finish starting"
    sleep 1
done

"$adb" -s "$emulator" install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null
"$adb" -s "$emulator" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >/dev/null
"$adb" -s "$emulator" shell am instrument -w -e class "$package.picture.ReadmePictureTest" -e keepPictureAs "$picture" \
    "$package.test/androidx.test.runner.AndroidJUnitRunner" </dev/null >"$work/result"
# am succeeds whether or not the test did.
grep -q '^OK (1 test)' "$work/result" || { cat "$work/result" >&2; fail "the picture was not made"; }
"$adb" -s "$emulator" exec-out run-as "$package" cat "files/$picture" >"$work/$picture"
"$adb" -s "$emulator" shell run-as "$package" rm "files/$picture" </dev/null
"$adb" -s "$emulator" uninstall "$package.test" >/dev/null
[ "$(head -c 4 "$work/$picture" | tail -c 3)" = PNG ] || fail "what came back is not a picture"
mkdir -p "$(dirname "$output_file")"
mv "$work/$picture" "$output_file"
echo "make-picture: made $output_file"
