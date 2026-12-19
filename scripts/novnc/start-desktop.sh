#!/bin/sh
# Starts Xvfb (:1) + fluxbox + x11vnc + noVNC on port 6080. Open the forwarded port 6080 -> /vnc.html -> Connect.
RES="${RES:-1280x720x24}"
pkill -f "Xvfb :1" 2>/dev/null; pkill x11vnc 2>/dev/null; pkill websockify 2>/dev/null; sleep 1
Xvfb :1 -screen 0 "$RES" +extension GLX >/tmp/xvfb.log 2>&1 &
sleep 2
DISPLAY=:1 fluxbox >/tmp/fluxbox.log 2>&1 &
x11vnc -display :1 -forever -shared -nopw -rfbport 5900 -localhost >/tmp/x11vnc.log 2>&1 &
sleep 1
NOVNC_DIR=""
for d in /usr/share/novnc /usr/share/webapps/novnc /opt/novnc "$HOME/noVNC"; do [ -f "$d/vnc.html" ] && NOVNC_DIR="$d" && break; done
if [ -z "$NOVNC_DIR" ]; then
  echo "noVNC web files not found, downloading them from GitHub..."
  git clone --depth 1 https://github.com/novnc/noVNC "$HOME/noVNC" >/dev/null 2>&1 && NOVNC_DIR="$HOME/noVNC"
fi
websockify --web "$NOVNC_DIR" 6080 localhost:5900 >/tmp/novnc.log 2>&1 &
sleep 1
echo "noVNC is up. In the Codespaces PORTS tab open port 6080, then add /vnc.html (or /vnc_lite.html) and click Connect."
