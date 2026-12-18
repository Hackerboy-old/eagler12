#!/bin/sh
# One-time setup in a plain Codespace (no rebuild needed): virtual X display + VNC + noVNC (browser viewer) + software OpenGL.
set -e
sudo apt-get update
sudo apt-get install -y xvfb x11vnc novnc websockify fluxbox libgl1-mesa-dri libegl1 libgles2 libx11-6 mesa-utils imagemagick
echo "setup done. Next: sh scripts/novnc/start-desktop.sh"
