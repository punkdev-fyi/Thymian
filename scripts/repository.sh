#!/bin/sh
# Checks the files themselves, rather than what they build.
#     sh scripts/repository.sh [FOLDER]
set -eu
cd "${1:-$(dirname "$0")/..}"

# mise and continuous integration each name their Java, so both must name the same maker and version.
workflow=.github/workflows/ci.yml
value() { sed -n "s/^ *$1: *\"\{0,1\}\([^\" ]*\)\"\{0,1\} *\$/\1/p" "$workflow" | sort -u; }
here=$(sed -n 's/^java = "\([^"]*\)".*/\1/p' mise.toml)
there=$(value distribution)-$(value java-version)
[ -n "$here" ] && [ "$here" = "$there" ] ||
    { echo "FAILED: mise.toml and ci.yml must name the same Java: mise.toml: $here, ci.yml: $there" >&2; exit 1; }
echo "1 repository check passed"
