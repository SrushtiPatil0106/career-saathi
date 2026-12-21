#!/bin/sh
# Run from the repository root after npm run build and Maven verify.
# Use only tracked source files and the tested JAR. Exclude any runtime data.
set -eu
version=$(node -p "require('./frontend/package.json').version")
if [ "${1:-v$version}" != "v$version" ]; then
  echo "The release tag must match the app version v$version." >&2
  exit 1
fi
jar="backend/target/preptoplaced-$version.jar"
test -s "$jar"
mkdir -p release-assets
out="$PWD/release-assets"
tmp=$(mktemp -d)
trap 'rm -f "$tmp/preptoplaced/preptoplaced.jar"; rmdir "$tmp/preptoplaced" "$tmp"' EXIT
mkdir "$tmp/preptoplaced"
cp "$jar" "$tmp/preptoplaced/preptoplaced.jar"
git archive --format=zip --prefix=preptoplaced/ --output="$out/preptoplaced-source.zip" HEAD
cp "$out/preptoplaced-source.zip" "$out/preptoplaced.zip"
(cd "$tmp" && zip -0q "$out/preptoplaced.zip" preptoplaced/preptoplaced.jar)
cd "$out"
unzip -tq preptoplaced.zip
unzip -tq preptoplaced-source.zip
sha256sum preptoplaced.zip preptoplaced-source.zip > SHA256SUMS.txt
