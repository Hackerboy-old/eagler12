#!/bin/sh
# Runs the desktop runtime on the noVNC display. Extra game args can be passed, e.g.: sh scripts/novnc/run-client.sh fullscreen
cd "$(dirname "$0")/../.." || exit 1
export DISPLAY="${DISPLAY:-:1}"
export LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe
export LD_LIBRARY_PATH="$PWD/desktopRuntime:$LD_LIBRARY_PATH"
# hide-renderdoc: skip the RenderDoc dialog. opengles + gles=300: ANGLE on the system Mesa (software) GL, the only combination that gets a context without a GPU.
ARGS="hide-renderdoc opengles gles=300 $*"
exec ./gradlew runclient -PeaglerArgs="$ARGS"
