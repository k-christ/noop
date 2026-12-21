#!/usr/bin/env bash
# Build and publish a signed Android release without GitHub Actions.
#
# This mirrors .github/workflows/fork-release.yml: bump versionName/versionCode in
# android/app/build.gradle.kts, optionally regenerate the in-app What's New card from
# docs/releases/v<VER>.md, build the real com.kchrist.poop release, push the bump commit and
# publish/update the GitHub release with poop-android-v<VER>.apk for Obtainium.
#
# Signing uses the local android/keystore.properties file (gitignored); see docs/BUILD.md.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
ANDROID_DIR="$ROOT/android"
GRADLE="$ANDROID_DIR/app/build.gradle.kts"
KEYSTORE_PROPS="$ANDROID_DIR/keystore.properties"

usage() {
  cat <<'EOF'
Usage: android/release.sh [options]

Bump the version, build a signed release APK and publish it as a GitHub release.

Options:
  --bump patch|minor|major|none   Version bump (default: patch)
  --version X.Y.Z                 Explicit version, overrides --bump
  --notes FILE                    Release notes markdown (default: docs/releases/v<VER>.md if present)
  --draft                         Create a draft GitHub release (ignored if the release exists)
  --build-only                    Bump/commit and build the APK; do not push or publish
  -h, --help                      Show this help

Requirements:
  - Clean git working tree and a signed-in `gh` CLI unless --build-only
  - android/keystore.properties pointing at the release keystore; see docs/BUILD.md
  - JDK 17 and the Android SDK on PATH via JAVA_HOME / ANDROID_HOME (or android/local.properties)

Release notes file format matches Tools/appchangelog-gen.py: optional YAML front-matter with
`whatsnew` followed by the GitHub release body.
EOF
}

die() { echo "release: $*" >&2; exit 1; }
warn() { echo "release: warning: $*" >&2; }

BUMP="patch"
VERSION_ARG=""
NOTES_ARG=""
DRAFT=0
BUILD_ONLY=0

while [[ $# -gt 0 ]]; do
  case "$1" in
    --bump)
      [[ $# -ge 2 ]] || die "--bump needs a value"
      BUMP="$2"; shift 2 ;;
    --bump=*) BUMP="${1#*=}"; shift ;;
    --version)
      [[ $# -ge 2 ]] || die "--version needs a value"
      VERSION_ARG="$2"; shift 2 ;;
    --version=*) VERSION_ARG="${1#*=}"; shift ;;
    --notes)
      [[ $# -ge 2 ]] || die "--notes needs a value"
      NOTES_ARG="$2"; shift 2 ;;
    --notes=*) NOTES_ARG="${1#*=}"; shift ;;
    --draft) DRAFT=1; shift ;;
    --build-only) BUILD_ONLY=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "unknown option: $1 (try --help)" ;;
  esac
done

case "$BUMP" in
  patch|minor|major|none) ;;
  *) die "invalid --bump '$BUMP' (expected patch, minor, major or none)" ;;
esac
if [[ -n "$VERSION_ARG" && ! "$VERSION_ARG" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  die "invalid --version '$VERSION_ARG' (expected X.Y.Z)"
fi

command -v git >/dev/null 2>&1 || die "git not found"
command -v python3 >/dev/null 2>&1 || die "python3 not found"

if [[ -n "$(git -C "$ROOT" status --porcelain)" ]]; then
  die "working tree is not clean; commit or stash changes before releasing"
fi

BRANCH="$(git -C "$ROOT" symbolic-ref --short HEAD 2>/dev/null || true)"
[[ -n "$BRANCH" ]] || die "HEAD is detached; check out a branch before releasing"

if [[ ! -f "$KEYSTORE_PROPS" ]]; then
  die "missing android/keystore.properties; create and back up a release keystore first (see docs/BUILD.md)"
fi
STORE_FILE="$(sed -n 's/^storeFile=//p' "$KEYSTORE_PROPS" | head -n1)"
[[ -n "$STORE_FILE" ]] || die "android/keystore.properties has no storeFile entry"
if [[ "$STORE_FILE" = /* ]]; then
  KEYSTORE_PATH="$STORE_FILE"
else
  KEYSTORE_PATH="$ANDROID_DIR/$STORE_FILE"
fi
[[ -f "$KEYSTORE_PATH" ]] || die "release keystore not found at $KEYSTORE_PATH"

if [[ "$BUILD_ONLY" -eq 0 ]]; then
  command -v gh >/dev/null 2>&1 || die "gh CLI not found (install it or use --build-only)"
  gh auth status >/dev/null 2>&1 || die "gh is not authenticated; run 'gh auth login' or use --build-only"
fi

CUR="$(grep -m1 'versionName = "' "$GRADLE" | sed -E 's/.*"([^"]+)".*/\1/')"
ACODE="$(grep -m1 'versionCode = ' "$GRADLE" | sed -E 's/.*versionCode = ([0-9]+).*/\1/')"
[[ -n "$CUR" && -n "$ACODE" ]] || die "could not read versionName/versionCode from $GRADLE"
IFS=. read -r MA MI PA <<< "$CUR"; MA="${MA:-0}"; MI="${MI:-0}"; PA="${PA:-0}"
case "$BUMP" in
  major) NEW="$((MA+1)).0.0" ;;
  minor) NEW="${MA}.$((MI+1)).0" ;;
  patch) NEW="${MA}.${MI}.$((PA+1))" ;;
  none) NEW="$CUR" ;;
esac
[[ -n "$VERSION_ARG" ]] && NEW="$VERSION_ARG"
TAG="v${NEW}"

if [[ "$NEW" != "$CUR" ]]; then
  NEW_CODE=$((ACODE+1))
else
  NEW_CODE="$ACODE"
fi
echo "release: version $CUR ($ACODE) -> $NEW ($NEW_CODE), tag $TAG"

NOTES=""
if [[ -n "$NOTES_ARG" ]]; then
  [[ -f "$NOTES_ARG" ]] || die "notes file not found: $NOTES_ARG"
  NOTES="$(cd "$(dirname "$NOTES_ARG")" && pwd)/$(basename "$NOTES_ARG")"
elif [[ -f "$ROOT/docs/releases/${TAG}.md" ]]; then
  NOTES="$ROOT/docs/releases/${TAG}.md"
fi

if [[ "$NEW" != "$CUR" ]]; then
  python3 - "$GRADLE" "$NEW" "$NEW_CODE" <<'PY'
import re
import sys
from pathlib import Path

path = Path(sys.argv[1])
version = sys.argv[2]
code = sys.argv[3]
text = path.read_text()
text, n_name = re.subn(
    r'(versionName\s*=\s*")[^"]+(")',
    lambda m: m.group(1) + version + m.group(2),
    text,
    count=1,
)
text, n_code = re.subn(
    r'(versionCode\s*=\s*)\d+',
    lambda m: m.group(1) + code,
    text,
    count=1,
)
if n_name != 1 or n_code != 1:
    sys.exit("could not update versionName/versionCode in build.gradle.kts")
path.write_text(text)
PY

  COMMIT_MSG="Release ${NEW}: bump version (${BUMP})"
  if [[ -n "$NOTES" ]]; then
    if python3 "$ROOT/Tools/appchangelog-gen.py" "$NOTES"; then
      COMMIT_MSG="${COMMIT_MSG} + What's New"
    else
      warn "appchangelog-gen failed for $TAG — in-app 'What's New' not updated"
    fi
  else
    warn "no docs/releases/${TAG}.md or --notes file; GitHub notes and in-app 'What's New' will use placeholders"
  fi

  git -C "$ROOT" add -A
  git -C "$ROOT" commit -m "$COMMIT_MSG"
fi

echo "release: building signed release APK"
(cd "$ANDROID_DIR" && ./gradlew assembleRelease --console=plain)
APK_SRC="$ANDROID_DIR/app/build/outputs/apk/release/app-release.apk"
[[ -f "$APK_SRC" ]] || die "release APK was not produced at $APK_SRC"

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK_DIR" && -f "$ANDROID_DIR/local.properties" ]]; then
  SDK_DIR="$(sed -n 's/^sdk\.dir=//p' "$ANDROID_DIR/local.properties" | head -n1)"
fi
BUILD_TOOLS=""
if [[ -n "$SDK_DIR" && -d "$SDK_DIR/build-tools" ]]; then
  BUILD_TOOLS="$(find "$SDK_DIR/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n1)"
fi
if [[ -n "$BUILD_TOOLS" && -x "$BUILD_TOOLS/apksigner" ]]; then
  "$BUILD_TOOLS/apksigner" verify "$APK_SRC" >/dev/null || die "APK signature verification failed"
else
  warn "apksigner not found; skipped signature verification"
fi
if [[ -n "$BUILD_TOOLS" && -x "$BUILD_TOOLS/aapt2" ]]; then
  BADGING="$("$BUILD_TOOLS/aapt2" dump badging "$APK_SRC")"
  PACKAGE_LINE="${BADGING%%$'\n'*}"
  PKG="" BADGE_NAME="" BADGE_CODE=""
  RE_NAME="name='([^']*)'"
  RE_VER_NAME="versionName='([^']*)'"
  RE_VER_CODE="versionCode='([^']*)'"
  [[ "$PACKAGE_LINE" =~ $RE_NAME ]] && PKG="${BASH_REMATCH[1]}"
  [[ "$PACKAGE_LINE" =~ $RE_VER_NAME ]] && BADGE_NAME="${BASH_REMATCH[1]}"
  [[ "$PACKAGE_LINE" =~ $RE_VER_CODE ]] && BADGE_CODE="${BASH_REMATCH[1]}"
  [[ "$PKG" == "com.kchrist.poop" ]] || die "APK package is '$PKG', expected com.kchrist.poop"
  [[ "$BADGE_NAME" == "$NEW" ]] || die "APK versionName is '$BADGE_NAME', expected $NEW"
  [[ "$BADGE_CODE" == "$NEW_CODE" ]] || die "APK versionCode is '$BADGE_CODE', expected $NEW_CODE"
else
  warn "aapt2 not found; skipped package/version verification"
fi

DIST_DIR="$ANDROID_DIR/app/build/outputs/apk/release/dist"
mkdir -p "$DIST_DIR"
ASSET="$DIST_DIR/poop-android-v${NEW}.apk"
cp "$APK_SRC" "$ASSET"

if [[ "$BUILD_ONLY" -eq 1 ]]; then
  echo "release: build-only complete"
  echo "  commit: $(git -C "$ROOT" rev-parse --short HEAD)"
  echo "  apk:    $ASSET"
  exit 0
fi

REMOTE="${RELEASE_REMOTE:-origin}"
if [[ -n "${GH_REPO:-}" ]]; then
  REPO="$GH_REPO"
else
  REMOTE_URL="$(git -C "$ROOT" remote get-url "$REMOTE")"
  REPO="$(printf '%s' "$REMOTE_URL" | sed -E 's#^git@github\.com:##; s#^https://github\.com/##; s#^ssh://git@github\.com/##; s#\.git$##')"
  if [[ ! "$REPO" =~ ^[^/]+/[^/]+$ ]]; then
    REPO="$(cd "$ROOT" && gh repo view --json nameWithOwner -q .nameWithOwner)"
  fi
fi

echo "release: pushing $BRANCH to $REMOTE"
git -C "$ROOT" push "$REMOTE" "HEAD:refs/heads/${BRANCH}"

if gh release view "$TAG" --repo "$REPO" >/dev/null 2>&1; then
  echo "release: $TAG already exists; uploading $ASSET"
  gh release upload "$TAG" "$ASSET" --repo "$REPO" --clobber
else
  BODY="$DIST_DIR/release-notes.md"
  if [[ -n "$NOTES" ]]; then
    # Match the workflow: strip optional YAML front-matter from the release body.
    awk 'NR==1 && $0=="---"{fm=1; next} fm && $0=="---"{fm=0; next} !fm{print}' "$NOTES" > "$BODY"
  else
    printf 'Release **%s** — Android build.\n' "$NEW" > "$BODY"
  fi
  cat >> "$BODY" <<EOF

---

**Downloads:**
- **Android** — \`poop-android-v${NEW}.apk\` (\`com.kchrist.poop\`) — signed release APK; Obtainium updates from it.
EOF
  args=(release create "$TAG" "$ASSET" --repo "$REPO" --target "$(git -C "$ROOT" rev-parse HEAD)" --title "poop ${NEW}" --notes-file "$BODY")
  if [[ "$DRAFT" -eq 1 ]]; then
    args+=(--draft)
  fi
  gh "${args[@]}"
fi

echo "release: published $TAG"
echo "  apk: $ASSET"
