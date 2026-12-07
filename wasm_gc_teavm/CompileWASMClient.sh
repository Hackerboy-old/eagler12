#!/bin/sh
set -eu

cd "$(dirname "$0")"

sh CompileEPK.sh
sh CompileWASM.sh
sh CompileEagRuntimeJS.sh
sh MakeWASMClientBundle.sh
