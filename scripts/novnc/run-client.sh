#!/bin/sh
# Runs the desktop runtime on the noVNC display. Extra game args can be passed, e.g.: sh scripts/novnc/run-client.sh fullscreen
cd "$(dirname "$0")/../.." || exit 1
export DISPLAY="${DISPLAY:-:1}"

if ! command -v java >/dev/null 2>&1; then
  echo "Java is not installed. Install JDK 17 or newer first:"
  echo "  Alpine:  sudo apk add openjdk17      Debian/Ubuntu: sudo apt-get install -y openjdk-17-jdk"
  exit 1
fi
if [ -f /etc/alpine-release ]; then
  echo "WARNING: this is Alpine Linux (musl libc). The game's bundled native libraries (LWJGL, ANGLE) are built for glibc and will most likely"
  echo "fail to load with 'Error loading shared library ld-linux-x86-64.so.2'. Trying gcompat as a compatibility layer (untested);"
  echo "if it still fails, use the Debian-based devcontainer route: F1 -> Codespaces: Rebuild Container."
  sudo apk add gcompat libgcc libstdc++ >/dev/null 2>&1 || apk add gcompat libgcc libstdc++ >/dev/null 2>&1
fi

export LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe
export LD_LIBRARY_PATH="$PWD/desktopRuntime:$LD_LIBRARY_PATH"
# hide-renderdoc: skip the RenderDoc dialog. opengles + gles=300: ANGLE on the system Mesa (software) GL, the only combination that gets a context without a GPU.
ARGS="hide-renderdoc opengles gles=300 $*"
# 'sh ./gradlew' instead of './gradlew': the wrapper file is not marked executable in git
exec sh ./gradlew runclient -PeaglerArgs="$ARGS"
