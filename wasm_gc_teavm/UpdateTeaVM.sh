#!/bin/sh
# Updates the TeaVM version used by the WASM GC build to the newest upstream release
# (konsoletyper/teavm, published on Maven Central).
#
#   sh UpdateTeaVM.sh               update to the newest release
#   sh UpdateTeaVM.sh --check       only report the current and newest version
#   sh UpdateTeaVM.sh 0.17.0        switch to one specific version (also works as a rollback)
#   sh UpdateTeaVM.sh --no-verify   edit build.gradle but skip the Gradle check
#
# Only wasm_gc_teavm/build.gradle is changed. The JS build in the repository root stays on its
# own TeaVM version (0.9.2) because the old JS runtime code is written for that version.
# If the check fails, build.gradle is put back the way it was.

set -eu

cd "$(dirname "$0")"

BUILD_FILE="build.gradle"
BACKUP_FILE="build.gradle.teavm-backup"
METADATA_URL="${TEAVM_METADATA_URL:-https://repo1.maven.org/maven2/org/teavm/teavm-core/maven-metadata.xml}"
RELEASES_URL="https://github.com/konsoletyper/teavm/releases"

CHECK_ONLY=0
VERIFY=1
WANTED=""

for arg in "$@"; do
	case "$arg" in
		--check) CHECK_ONLY=1 ;;
		--no-verify) VERIFY=0 ;;
		-h|--help)
			sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'
			exit 0
			;;
		-*)
			echo "Unknown option: $arg (try --help)" >&2
			exit 2
			;;
		*)
			if [ -n "$WANTED" ]; then
				echo "Only one version can be given." >&2
				exit 2
			fi
			WANTED="$arg"
			;;
	esac
done

if [ -n "$WANTED" ]; then
	if ! printf '%s' "$WANTED" | grep -Eq '^[0-9]+\.[0-9]+\.[0-9]+(-[A-Za-z0-9.]+)?$'; then
		echo "'$WANTED' is not a version number like 0.17.1" >&2
		exit 2
	fi
fi

if [ ! -f "$BUILD_FILE" ]; then
	echo "Cannot find $BUILD_FILE here. Run this from the wasm_gc_teavm folder." >&2
	exit 1
fi

CURRENT="$(grep -E 'id "org\.teavm" version "' "$BUILD_FILE" | head -n 1 | sed -E 's/.*version "([^"]*)".*/\1/' | tr -d '\r')"
if [ -z "$CURRENT" ]; then
	echo "Could not find the TeaVM plugin version in $BUILD_FILE." >&2
	exit 1
fi

fetch() {
	if command -v curl >/dev/null 2>&1; then
		curl -fsSL --retry 2 -m 30 "$1"
	elif command -v wget >/dev/null 2>&1; then
		wget -q -T 30 -O - "$1"
	else
		echo "Need curl or wget to look up the newest TeaVM version." >&2
		return 1
	fi
}

echo "Current TeaVM version: $CURRENT"

METADATA="$(fetch "$METADATA_URL" | tr -d '\r\n' || true)"
if [ -z "$METADATA" ]; then
	if [ -n "$WANTED" ] && [ "$CHECK_ONLY" -eq 0 ]; then
		echo "Could not reach $METADATA_URL, so '$WANTED' cannot be checked against the release list." >&2
		echo "Check your internet connection, or allow repo1.maven.org if you are behind a filter." >&2
		exit 1
	fi
	echo "Could not download the TeaVM release list from $METADATA_URL." >&2
	echo "Check your internet connection, or allow repo1.maven.org if you are behind a filter." >&2
	exit 1
fi

LATEST="$(printf '%s' "$METADATA" | grep -o '<release>[^<]*</release>' | head -n 1 | sed -E 's/<[^>]*>//g')"
if [ -z "$LATEST" ]; then
	LATEST="$(printf '%s' "$METADATA" | grep -o '<latest>[^<]*</latest>' | head -n 1 | sed -E 's/<[^>]*>//g')"
fi
if [ -z "$LATEST" ]; then
	echo "The release list did not contain a version number." >&2
	exit 1
fi

echo "Newest release:        $LATEST"

if [ "$CHECK_ONLY" -eq 1 ]; then
	if [ "$CURRENT" = "$LATEST" ]; then
		echo "Already up to date."
	else
		echo "An update is available. Run: sh UpdateTeaVM.sh"
		echo "Release notes: $RELEASES_URL"
	fi
	exit 0
fi

TARGET="${WANTED:-$LATEST}"

if [ -n "$WANTED" ]; then
	if ! printf '%s' "$METADATA" | grep -o '<version>[^<]*</version>' | sed -E 's/<[^>]*>//g' | grep -qx "$WANTED"; then
		echo "TeaVM $WANTED is not in the Maven Central release list." >&2
		exit 1
	fi
fi

if [ "$TARGET" = "$CURRENT" ]; then
	echo "Already on $CURRENT. Nothing to do."
	exit 0
fi

echo "Changing TeaVM $CURRENT -> $TARGET"

cp "$BUILD_FILE" "$BACKUP_FILE"

restore() {
	cp "$BACKUP_FILE" "$BUILD_FILE"
	rm -f "$BACKUP_FILE"
}

TMP_FILE="$BUILD_FILE.tmp"
sed -E \
	-e "s/(id \"org\\.teavm\" version \")[^\"]*(\")/\\1$TARGET\\2/" \
	-e "s/(\"org\\.teavm:teavm-core:)[^\"]*(\")/\\1$TARGET\\2/" \
	"$BACKUP_FILE" > "$TMP_FILE"
mv "$TMP_FILE" "$BUILD_FILE"

# Both places must carry the new number, otherwise the build would mix two versions.
HITS="$(grep -c "$TARGET" "$BUILD_FILE" || true)"
if [ "$HITS" -lt 2 ]; then
	echo "Could not update both version lines in $BUILD_FILE. Nothing was changed." >&2
	restore
	exit 1
fi

if [ "$VERIFY" -eq 0 ]; then
	rm -f "$BACKUP_FILE"
	echo "Updated $BUILD_FILE (not checked). Run: sh CompileWASMClient.sh"
	exit 0
fi

echo "Checking that Gradle can download TeaVM $TARGET and that the game still compiles."
echo "This can take a few minutes the first time..."

LOG_FILE="$(mktemp 2>/dev/null || echo "teavm-update.log")"
if sh ./gradlew --refresh-dependencies compileJava > "$LOG_FILE" 2>&1; then
	rm -f "$LOG_FILE" "$BACKUP_FILE"
	echo
	echo "TeaVM is now $TARGET."
	echo "Next: sh CompileWASMClient.sh   (the full build is the real test)"
	echo "If that build fails, go back with: sh UpdateTeaVM.sh $CURRENT"
	echo "Release notes: $RELEASES_URL"
	exit 0
fi

restore
echo
echo "The check failed, so build.gradle was put back to TeaVM $CURRENT."
echo "Last lines of the Gradle output:"
tail -n 25 "$LOG_FILE"
rm -f "$LOG_FILE"
exit 1
