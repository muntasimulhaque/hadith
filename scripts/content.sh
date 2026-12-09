#!/usr/bin/env bash
# The content a release carries, downloaded from its own release asset and
# checked against the pin. A mismatch stops the build; there is no fallback to
# the live API, because a release must not depend on one (owner decision, 0.1).
set -euo pipefail

pin=content/pin.json
if [ ! -f "$pin" ]; then
    echo "::error::content/pin.json is missing, so no content can be verified."
    exit 1
fi

tag=$(sed -n 's/.*"tag"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$pin")
sha=$(sed -n 's/.*"sha256"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$pin")
bytes=$(sed -n 's/.*"bytes"[[:space:]]*:[[:space:]]*\([0-9]*\).*/\1/p' "$pin")
repo=${GITHUB_REPOSITORY:-muntasimulhaque/hadith}

if [ -z "$tag" ] || [ -z "$sha" ] || [ -z "$bytes" ]; then
    echo "::error::content/pin.json does not name a tag, a hash, and a size."
    exit 1
fi

mkdir -p content
echo "Downloading $tag (pinned $sha)"
curl -fsSL --retry 3 --retry-delay 5 -o content/hadith.db \
    "https://github.com/$repo/releases/download/$tag/hadith.db"
curl -fsSL --retry 3 --retry-delay 5 -o content/manifest.json \
    "https://github.com/$repo/releases/download/$tag/manifest.json"

actual=$(sha256sum content/hadith.db | cut -d' ' -f1)
size=$(stat -c%s content/hadith.db)
if [ "$actual" != "$sha" ]; then
    echo "::error::The downloaded content is not the pinned one: $actual, pinned $sha"
    exit 1
fi
if [ "$size" != "$bytes" ]; then
    echo "::error::The downloaded content is $size bytes, pinned $bytes"
    exit 1
fi
echo "Content verified: $bytes bytes, $actual"
