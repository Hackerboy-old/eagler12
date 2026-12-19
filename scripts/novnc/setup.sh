#!/bin/sh
# One-time setup in a plain Codespace (no rebuild needed): virtual X display + VNC + noVNC (browser viewer) + software OpenGL.
# Picks the package manager of whatever image this Codespace uses. Not every distro packages everything (see the end).
if [ "$(id -u)" = "0" ]; then SUDO=""; else SUDO="sudo"; fi
echo "OS: $(. /etc/os-release 2>/dev/null; echo "$PRETTY_NAME")"
have() { command -v "$1" >/dev/null 2>&1; }

if have apt-get; then
  $SUDO apt-get update
  $SUDO apt-get install -y xvfb x11vnc novnc websockify fluxbox libgl1-mesa-dri libegl1 libgles2 libx11-6 mesa-utils imagemagick
elif have dnf; then
  $SUDO dnf install -y xorg-x11-server-Xvfb x11vnc novnc python3-websockify fluxbox mesa-dri-drivers mesa-libEGL mesa-libGLES libX11 ImageMagick
elif have yum; then
  $SUDO yum install -y xorg-x11-server-Xvfb x11vnc novnc python3-websockify fluxbox mesa-dri-drivers mesa-libEGL mesa-libGLES libX11 ImageMagick
elif have apk; then
  $SUDO apk add xvfb x11vnc novnc websockify fluxbox mesa-dri-gallium mesa-egl mesa-gles libx11 imagemagick
elif have zypper; then
  $SUDO zypper --non-interactive install xorg-x11-server-Xvfb x11vnc novnc python3-websockify fluxbox Mesa-dri Mesa-libEGL1 Mesa-libGLESv2-2 libX11-6 ImageMagick
elif have pacman; then
  $SUDO pacman -Sy --noconfirm xorg-server-xvfb x11vnc novnc python-websockify fluxbox mesa libx11 imagemagick
elif have tdnf; then
  echo "This image uses tdnf (Azure Linux / CBL-Mariner). It does not package x11vnc or noVNC, so setup cannot continue here."
  echo "Use the other route: rebuild the Codespace from .devcontainer/devcontainer.json in this branch (Debian based, includes noVNC)."
  exit 1
else
  echo "No supported package manager found (looked for apt-get, dnf, yum, apk, zypper, pacman)."
  echo "Use the other route: rebuild the Codespace from .devcontainer/devcontainer.json in this branch (Debian based, includes noVNC)."
  exit 1
fi

for t in Xvfb x11vnc websockify; do
  have "$t" || echo "WARNING: '$t' is still missing, start-desktop.sh will fail. Install it by hand or use the devcontainer route."
done
echo "setup done. Next: sh scripts/novnc/start-desktop.sh"
