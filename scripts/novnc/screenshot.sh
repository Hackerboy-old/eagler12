#!/bin/sh
# Saves what the virtual display shows to /tmp/eagler-screen.png (useful when noVNC looks black).
DISPLAY="${DISPLAY:-:1}" import -window root /tmp/eagler-screen.png && echo "saved /tmp/eagler-screen.png"
