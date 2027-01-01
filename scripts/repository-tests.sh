#!/bin/sh
# Proves the check in repository.sh: it must refuse a planted fault, and for the right reason.
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d "${TMPDIR:-/tmp}/thymian-repository-tests.XXXXXX")
trap 'rm -rf "$work"' EXIT
workflow=$work/.github/workflows/ci.yml
count=0
start() {
    mkdir -p "$work/.github/workflows"
    cp "$root/mise.toml" "$work/"; cp "$root/.github/workflows/ci.yml" "$workflow"
}
# A change that changes nothing would prove nothing.
change() {
    sed "$1" "$2" >"$work/changed"
    ! cmp -s "$work/changed" "$2" || { echo "FAILED: nothing to change: $1" >&2; exit 1; }
    mv "$work/changed" "$2"
}
passes() {
    sh "$root/scripts/repository.sh" "$work" >"$work/out" 2>&1 || { cat "$work/out"; echo "FAILED: should pass: $1" >&2; exit 1; }
    count=$((count + 1))
}
refuses() {
    if sh "$root/scripts/repository.sh" "$work" >"$work/out" 2>&1; then echo "FAILED: should be refused: $1" >&2; exit 1; fi
    grep -qF "must name the same Java" "$work/out" || { cat "$work/out"; echo "FAILED: refused for another reason: $1" >&2; exit 1; }
    count=$((count + 1))
}

start; passes "the files as they are"
start; change 's/java-version: .*/java-version: "24"/' "$workflow"; refuses "another Java in ci.yml"
start; change 's/java-version: .*/java-version: "25.0.5"/' "$workflow"; refuses "a more exact Java in ci.yml only"
start; change 's/distribution: .*/distribution: zulu/' "$workflow"; refuses "another maker's Java in ci.yml"
start; change '/java-version: /d' "$workflow"; refuses "no Java in ci.yml"
start; change 's/temurin-[0-9]*/temurin-24/' "$work/mise.toml"; refuses "another Java in mise.toml"
start; change '/^java = /d' "$work/mise.toml"; refuses "no Java in mise.toml"
start; change '/^java = /d' "$work/mise.toml"; change '/java-version: /d; /distribution: /d' "$workflow"; refuses "no Java in either"
echo "$count tests of the repository check passed"
