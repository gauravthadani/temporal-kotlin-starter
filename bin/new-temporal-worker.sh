#!/usr/bin/env bash
# Scaffold a new Temporal Kotlin sample by cloning this template repo,
# then rewriting the package + project name to match the new sample.
#
# Usage: new-temporal-worker.sh <project-name> [target-dir]
#   project-name : directory + gradle project name (e.g. my-sample)
#   target-dir   : optional; defaults to ./<project-name>
#
# Safe to symlink onto your PATH — the script resolves its own location so
# it can still find the template repo through the symlink.

set -euo pipefail

# Resolve the real path of this script, walking through any symlinks.
SOURCE="${BASH_SOURCE[0]}"
while [ -L "$SOURCE" ]; do
    DIR="$( cd -P "$( dirname "$SOURCE" )" >/dev/null 2>&1 && pwd )"
    SOURCE="$(readlink "$SOURCE")"
    [[ $SOURCE != /* ]] && SOURCE="$DIR/$SOURCE"
done
SCRIPT_DIR="$( cd -P "$( dirname "$SOURCE" )" >/dev/null 2>&1 && pwd )"
REPO_DIR="$(dirname "$SCRIPT_DIR")"

if [ $# -lt 1 ]; then
    echo "Usage: $(basename "$0") <project-name> [target-dir]" >&2
    exit 1
fi

NAME="$1"
TARGET_DIR="${2:-$PWD/$NAME}"

# The template's fixed identifiers, hard-coded on purpose — the whole point
# of the script is a global s/OLD/NEW/ across every file it copies.
OLD_NAME="temporal-kotlin-starter"
OLD_PACKAGE="com.example.temporalkotlinstarter"
OLD_PACKAGE_PATH="com/example/temporalkotlinstarter"

# Kotlin/Java package identifiers can't contain hyphens or start with digits;
# strip separators and lowercase for the package suffix.
PACKAGE_SUFFIX="$(printf '%s' "$NAME" | tr -d '_-' | tr '[:upper:]' '[:lower:]')"
if [ -z "$PACKAGE_SUFFIX" ] || [[ "$PACKAGE_SUFFIX" =~ ^[0-9] ]]; then
    echo "Error: '$NAME' can't be converted to a valid package suffix." >&2
    exit 1
fi
NEW_PACKAGE="com.example.$PACKAGE_SUFFIX"
NEW_PACKAGE_PATH="com/example/$PACKAGE_SUFFIX"

if [ -e "$TARGET_DIR" ]; then
    echo "Error: $TARGET_DIR already exists." >&2
    exit 1
fi

echo "Template : $REPO_DIR"
echo "Target   : $TARGET_DIR"
echo "Package  : $NEW_PACKAGE"

# Only copy the parts of the template repo that make up the template itself.
# Anything else at the top level (other sibling samples, bin/, .git, build
# outputs) is intentionally out of scope.
TEMPLATE_PATHS=(
    "app"
    "settings.gradle.kts"
    ".gitignore"
    "gradle"
    "gradlew"
    "gradlew.bat"
)

mkdir -p "$TARGET_DIR"
for path in "${TEMPLATE_PATHS[@]}"; do
    src="$REPO_DIR/$path"
    [ -e "$src" ] || continue
    if [ -d "$src" ]; then
        ( cd "$REPO_DIR" && \
            find "$path" \
                -type d \( -name .gradle -o -name build -o -name .idea \) -prune -o \
                -type f -print \
        ) | while IFS= read -r rel; do
            dest="$TARGET_DIR/$rel"
            mkdir -p "$(dirname "$dest")"
            cp "$REPO_DIR/$rel" "$dest"
        done
    else
        cp "$src" "$TARGET_DIR/$path"
    fi
done

# Move the package directory tree under src/{main,test}/kotlin/.
for scope in main test; do
    src="$TARGET_DIR/app/src/$scope/kotlin/$OLD_PACKAGE_PATH"
    dst="$TARGET_DIR/app/src/$scope/kotlin/$NEW_PACKAGE_PATH"
    if [ -d "$src" ]; then
        mkdir -p "$(dirname "$dst")"
        mv "$src" "$dst"
        # Clean up now-empty parent dirs left behind by the mv.
        rmdir -p "$(dirname "$src")" 2>/dev/null || true
    fi
done

# Rewrite package + project name in every text file we copied. sed -i.bak
# is the portable form that works on both BSD (macOS) and GNU sed.
while IFS= read -r -d '' f; do
    sed -i.bak \
        -e "s/${OLD_PACKAGE//./\\.}/$NEW_PACKAGE/g" \
        -e "s/$OLD_NAME/$NAME/g" \
        "$f"
    rm "$f.bak"
done < <(find "$TARGET_DIR" -type f \( -name '*.kt' -o -name '*.kts' -o -name '*.md' \) -print0)

# The template's README is meta ("here's how the template works"). Replace
# it with a minimal sample-facing README.
cat > "$TARGET_DIR/README.md" <<EOF
# $NAME

Kotlin sample using the Temporal Java SDK. Generated from
\`temporal-kotlin-starter\`.

## Run

1. Start a local Temporal dev server (needs the [Temporal CLI](https://docs.temporal.io/cli)):
   \`\`\`bash
   temporal server start-dev
   \`\`\`
2. In another terminal, start the worker:
   \`\`\`bash
   ./gradlew runWorker
   \`\`\`
3. In a third, kick off one workflow execution:
   \`\`\`bash
   ./gradlew runStarter
   \`\`\`
EOF

# Generate the Gradle wrapper if it wasn't already copied in from the template
# and gradle is available. By default the wrapper matches the installed gradle
# version (which the user has already validated works with their JDK). Pin
# with `GRADLE_VERSION=8.10` if you want a specific version.
if [ ! -f "$TARGET_DIR/gradlew" ]; then
    if command -v gradle >/dev/null 2>&1; then
        if [ -n "${GRADLE_VERSION:-}" ]; then
            echo "Running gradle wrapper (version $GRADLE_VERSION)..."
            ( cd "$TARGET_DIR" && gradle wrapper --gradle-version "$GRADLE_VERSION" --distribution-type bin -q )
        else
            echo "Running gradle wrapper..."
            ( cd "$TARGET_DIR" && gradle wrapper --distribution-type bin -q )
        fi
    else
        echo "Warning: 'gradle' not on PATH — wrapper not generated. Run 'gradle wrapper' in $TARGET_DIR before ./gradlew works." >&2
    fi
fi

echo
echo "Done. $TARGET_DIR is ready."
