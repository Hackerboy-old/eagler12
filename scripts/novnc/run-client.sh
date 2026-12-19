#!/bin/sh
# Runs the desktop runtime on the noVNC display. Extra game args can be passed, e.g.: sh scripts/novnc/run-client.sh fullscreen
cd "$(dirname "$0")/../.." || exit 1
export DISPLAY="${DISPLAY:-:1}"

# Gradle 8.0 (this project's wrapper) cannot run on Java 20+ ("Unsupported class file major version 65" = Java 21), so use Java 17.
java_major() { "$1" -version 2>&1 | sed -n '1s/.*version "\([0-9]*\)\.*\([0-9]*\).*/\1 \2/p' | awk '{ if ($1 == 1) print $2; else print $1 }'; }
pick_java17() {
  for d in /usr/local/sdkman/candidates/java/17* "$HOME"/.sdkman/candidates/java/17* /usr/lib/jvm/*17* /usr/lib/jvm/*-17-*; do
    [ -x "$d/bin/java" ] && { echo "$d"; return 0; }
  done
  return 1
}
CUR=""
[ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ] && CUR="$JAVA_HOME/bin/java"
[ -z "$CUR" ] && command -v java >/dev/null 2>&1 && CUR="$(command -v java)"
MAJOR=""
[ -n "$CUR" ] && MAJOR="$(java_major "$CUR")"
if [ -z "$MAJOR" ] || [ "$MAJOR" -gt 19 ] || [ "$MAJOR" -lt 11 ]; then
  J17="$(pick_java17)"
  if [ -z "$J17" ] && command -v apt-get >/dev/null 2>&1; then
    echo "Java 17 not found, installing openjdk-17-jdk..."
    sudo apt-get update >/dev/null 2>&1; sudo apt-get install -y openjdk-17-jdk >/dev/null 2>&1
    J17="$(pick_java17)"
  fi
  if [ -z "$J17" ]; then
    echo "Need Java 17 (found: ${MAJOR:-none}). Install it, e.g.:"
    echo "  Debian/Ubuntu: sudo apt-get install -y openjdk-17-jdk      Alpine: sudo apk add openjdk17"
    exit 1
  fi
  export JAVA_HOME="$J17"
  export PATH="$JAVA_HOME/bin:$PATH"
  sh ./gradlew --stop >/dev/null 2>&1   # a daemon started earlier on Java 21 would be reused otherwise
  echo "Using Java 17 at $JAVA_HOME"
fi

if [ -f /etc/alpine-release ] && [ "$FORCE" != "1" ]; then
  echo "This is Alpine Linux (musl libc). The game's bundled native libraries (LWJGL, ANGLE) are built for glibc and crash at startup here"
  echo "(tested: SIGSEGV in libjemalloc.so right after 'Starting Desktop Runtime')."
  echo "Use the Debian-based devcontainer instead: press F1 -> 'Codespaces: Rebuild Container' on the test branch, then run this script again."
  echo "(Set FORCE=1 to try anyway.)"
  exit 1
fi

export LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe
export LD_LIBRARY_PATH="$PWD/desktopRuntime:$LD_LIBRARY_PATH"
# hide-renderdoc: skip the RenderDoc dialog. opengles + gles=300: ANGLE on the system Mesa (software) GL, the only combination that gets a context without a GPU.
ARGS="hide-renderdoc opengles gles=300 $*"
# 'sh ./gradlew' instead of './gradlew': the wrapper file is not marked executable in git
export EAGLER_PREFER_IPV4=1
exec sh ./gradlew runclient -PeaglerArgs="$ARGS"
