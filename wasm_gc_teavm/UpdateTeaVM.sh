#!/bin/sh
# Updates the TeaVM version used by the WASM GC build.
#
#   sh UpdateTeaVM.sh               update to the newest release (Maven Central)
#   sh UpdateTeaVM.sh --dev         update to the newest development build, made from the latest
#                                   TeaVM commits (teavm.org/maven/repository)
#   sh UpdateTeaVM.sh --check       only report the current and newest version (add --dev for dev builds)
#   sh UpdateTeaVM.sh 0.17.0        switch to one specific version, also works as a rollback
#   sh UpdateTeaVM.sh 0.18.0-dev-3  switch to one specific development build
#   sh UpdateTeaVM.sh --no-verify   edit the Gradle files but skip the Gradle check
#
# Only wasm_gc_teavm/build.gradle and settings.gradle are changed. The JS build in the repository
# root stays on its own TeaVM version (0.9.2). Development builds are newer than releases but less
# stable. If the check fails, both files are put back the way they were.

set -eu

cd "$(dirname "$0")"

BUILD_FILE="build.gradle"
SETTINGS_FILE="settings.gradle"
BACKUP_BUILD="build.gradle.teavm-backup"
BACKUP_SETTINGS="settings.gradle.teavm-backup"
RELEASE_METADATA_URL="${TEAVM_METADATA_URL:-https://repo1.maven.org/maven2/org/teavm/teavm-core/maven-metadata.xml}"
DEV_METADATA_URL="${TEAVM_DEV_METADATA_URL:-https://teavm.org/maven/repository/org/teavm/teavm-core/maven-metadata.xml}"
DEV_REPO_URL="https://teavm.org/maven/repository/"
DEV_MARKER="teavm-dev-repo--UpdateTeaVM"
RELEASES_URL="https://github.com/konsoletyper/teavm/releases"

CHECK_ONLY=0
VERIFY=1
DEV=0
WANTED=""

for arg in "$@"; do
	case "$arg" in
		--check) CHECK_ONLY=1 ;;
		--no-verify) VERIFY=0 ;;
		--dev) DEV=1 ;;
		-h|--help)
			sed -n '2,/^$/p' "$0" | sed 's/^# \{0,1\}//'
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
	if ! printf '%s' "$WANTED" | grep -Eq '^[0-9]+\.[0-9]+\.[0-9]+(-[A-Za-z0-9.-]+)?$'; then
		echo "'$WANTED' is not a version number like 0.17.1 or 0.18.0-dev-3" >&2
		exit 2
	fi
	# a development build name always means the development repository
	case "$WANTED" in
		*-dev-*) DEV=1 ;;
	esac
fi

if [ "$DEV" -eq 1 ]; then
	METADATA_URL="$DEV_METADATA_URL"
	KIND="development build"
else
	METADATA_URL="$RELEASE_METADATA_URL"
	KIND="release"
fi

for f in "$BUILD_FILE" "$SETTINGS_FILE"; do
	if [ ! -f "$f" ]; then
		echo "Cannot find $f here. Run this from the wasm_gc_teavm folder." >&2
		exit 1
	fi
done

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
	echo "Could not download the TeaVM $KIND list from $METADATA_URL." >&2
	echo "Check your internet connection, or allow the site if you are behind a filter." >&2
	exit 1
fi

LATEST="$(printf '%s' "$METADATA" | grep -o '<release>[^<]*</release>' | head -n 1 | sed -E 's/<[^>]*>//g')"
if [ -z "$LATEST" ]; then
	LATEST="$(printf '%s' "$METADATA" | grep -o '<latest>[^<]*</latest>' | head -n 1 | sed -E 's/<[^>]*>//g')"
fi
if [ -z "$LATEST" ]; then
	echo "The $KIND list did not contain a version number." >&2
	exit 1
fi

echo "Newest $KIND: $LATEST"

if [ "$CHECK_ONLY" -eq 1 ]; then
	if [ "$CURRENT" = "$LATEST" ]; then
		echo "Already up to date."
	elif [ "$DEV" -eq 1 ]; then
		echo "An update is available. Run: sh UpdateTeaVM.sh --dev"
	else
		echo "An update is available. Run: sh UpdateTeaVM.sh"
		echo "Release notes: $RELEASES_URL"
	fi
	exit 0
fi

TARGET="${WANTED:-$LATEST}"

if [ -n "$WANTED" ]; then
	if ! printf '%s' "$METADATA" | grep -o '<version>[^<]*</version>' | sed -E 's/<[^>]*>//g' | grep -qx "$WANTED"; then
		echo "TeaVM $WANTED is not in the $KIND list." >&2
		exit 1
	fi
fi

if [ "$TARGET" = "$CURRENT" ]; then
	echo "Already on $CURRENT. Nothing to do."
	exit 0
fi

echo "Changing TeaVM $CURRENT -> $TARGET"
if [ "$DEV" -eq 1 ]; then
	echo "Note: development builds are newer than releases but less stable."
fi

cp "$BUILD_FILE" "$BACKUP_BUILD"
cp "$SETTINGS_FILE" "$BACKUP_SETTINGS"

restore() {
	cp "$BACKUP_BUILD" "$BUILD_FILE"
	cp "$BACKUP_SETTINGS" "$SETTINGS_FILE"
	rm -f "$BACKUP_BUILD" "$BACKUP_SETTINGS"
}

DEV_REPO_LINE="maven { url \"$DEV_REPO_URL\" } // $DEV_MARKER"

# build.gradle: new version in both places, then the development repository added or removed
sed -E \
	-e "s/(id \"org\\.teavm\" version \")[^\"]*(\")/\\1$TARGET\\2/" \
	-e "s/(\"org\\.teavm:teavm-core:)[^\"]*(\")/\\1$TARGET\\2/" \
	-e "/$DEV_MARKER/d" \
	"$BACKUP_BUILD" > "$BUILD_FILE.tmp"
if [ "$DEV" -eq 1 ]; then
	awk -v line="$DEV_REPO_LINE" '
		{ print }
		/^[ \t]*mavenCentral\(\)[ \t\r]*$/ && !done {
			match($0, /^[ \t]*/)
			print substr($0, 1, RLENGTH) line
			done = 1
		}' "$BUILD_FILE.tmp" > "$BUILD_FILE"
	rm -f "$BUILD_FILE.tmp"
else
	mv "$BUILD_FILE.tmp" "$BUILD_FILE"
fi

# settings.gradle: the Gradle plugin itself is downloaded through pluginManagement
sed -E -e "/$DEV_MARKER/d" "$BACKUP_SETTINGS" > "$SETTINGS_FILE.tmp"
if [ "$DEV" -eq 1 ]; then
	awk -v line="$DEV_REPO_LINE" '
		/^[ \t]*gradlePluginPortal\(\)/ && !done {
			match($0, /^[ \t]*/)
			print substr($0, 1, RLENGTH) line
			done = 1
		}
		{ print }' "$SETTINGS_FILE.tmp" > "$SETTINGS_FILE"
	rm -f "$SETTINGS_FILE.tmp"
else
	mv "$SETTINGS_FILE.tmp" "$SETTINGS_FILE"
fi

# Everything must have landed, otherwise the build would mix two versions or miss the repository.
HITS="$(grep -c "$TARGET" "$BUILD_FILE" || true)"
if [ "$HITS" -lt 2 ]; then
	echo "Could not update both version lines in $BUILD_FILE. Nothing was changed." >&2
	restore
	exit 1
fi
if [ "$DEV" -eq 1 ]; then
	if ! grep -q "$DEV_MARKER" "$BUILD_FILE" || ! grep -q "$DEV_MARKER" "$SETTINGS_FILE"; then
		echo "Could not add the development repository to $BUILD_FILE and $SETTINGS_FILE. Nothing was changed." >&2
		restore
		exit 1
	fi
fi

if [ "$VERIFY" -eq 0 ]; then
	rm -f "$BACKUP_BUILD" "$BACKUP_SETTINGS"
	echo "Updated $BUILD_FILE and $SETTINGS_FILE (not checked). Run: sh CompileWASMClient.sh"
	exit 0
fi

echo "Checking that Gradle can download TeaVM $TARGET and that the game still compiles."
echo "This can take a few minutes the first time..."

LOG_FILE="$(mktemp 2>/dev/null || echo "teavm-update.log")"
if sh ./gradlew --refresh-dependencies compileJava > "$LOG_FILE" 2>&1; then
	rm -f "$LOG_FILE" "$BACKUP_BUILD" "$BACKUP_SETTINGS"
	echo
	echo "TeaVM is now $TARGET."
	echo "Next: sh CompileWASMClient.sh   (the full build is the real test)"
	echo "If that build fails, go back with: sh UpdateTeaVM.sh $CURRENT"
	if [ "$DEV" -eq 0 ]; then
		echo "Release notes: $RELEASES_URL"
	fi
	exit 0
fi

restore
echo
echo "The check failed, so the Gradle files were put back to TeaVM $CURRENT."
echo "Last lines of the Gradle output:"
tail -n 25 "$LOG_FILE"
rm -f "$LOG_FILE"
exit 1
