#!/usr/bin/env bash
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
revision=16c78b0c91bfd7d28e4670cc00fb8b420af3195c
if [[ -f .upstream-imported ]]; then
    [[ "$(cat .upstream-imported)" == "$revision" ]] || { echo "Unexpected upstream revision"; exit 1; }
    echo "Upstream already imported"
    exit 0
fi
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
git init -q "$tmp/git"
git -C "$tmp/git" fetch --no-tags --depth=1 https://github.com/YegorkaPomidorka/headswap.git "$revision"
[[ "$(git -C "$tmp/git" rev-parse FETCH_HEAD)" == "$revision" ]]
mkdir "$tmp/src"
git -C "$tmp/git" archive FETCH_HEAD | tar -xf - -C "$tmp/src"
# Preserve the independent project and all tracked modifications. Never execute upstream release scripts.
cp -an "$tmp/src/." .
test -f android/gradlew
test -f android/gradle/wrapper/gradle-wrapper.jar
test -f android/app/src/main/java/com/yegorkapomidorka/headswap/CarLifeSession.kt
printf '%s\n' "$revision" > .upstream-imported
echo "Source imported; inspect git status before committing."
