#!/bin/sh
# Runs the desktop runtime on the noVNC display. Extra game args can be passed, e.g.: sh scripts/novnc/run-client.sh fullscreen
cd "$(dirname "$0")/../.." || exit 1
export DISPLAY="${DISPLAY:-:1}"

if ! command -v java >/dev/null 2>&1; then
  echo "Java is not installed. Install JDK 17 or newer first:"
  echo "  Alpine:  sudo apk add openjdk17      Debian/Ubuntu: sudo apt-get install -y openjdk-17-jdk"
  exit 1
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
exec sh ./gradlew runclient -PeaglerArgs="$ARGS"
