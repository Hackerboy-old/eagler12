# Testing the desktop runtime in Codespaces with noVNC

A Codespace has no screen, so the desktop runtime is shown through a virtual display that you view in the browser (noVNC).

1. `sh scripts/novnc/setup.sh` (once). It detects apt, dnf, yum, apk, zypper or pacman. On other images (for example Azure Linux with `tdnf`) use the devcontainer route below.
2. `sh scripts/novnc/start-desktop.sh`
3. In the **PORTS** tab open port **6080**, add `/vnc.html` to the URL, click **Connect**.
4. `sh scripts/novnc/run-client.sh` (first run compiles; the game appears in the noVNC window)

Alternative (works on any image; the noVNC password is `vscode`): in the Codespace press F1, run **Codespaces: Rebuild Container**, with `.devcontainer/devcontainer.json` from this branch (adds the `desktop-lite` noVNC desktop on port 6080).

Join a server from the in-game Multiplayer screen. The log line `Connection closed: ... (code=..., reason=...)` in the terminal says why a connection ended.

## Known limits
- Software OpenGL (llvmpipe) is slow: expect low FPS. It is only for functional testing (menus, joining servers), not performance.
- In the sandbox this was prepared in, the runtime started and created a GL context over Xvfb, then crashed natively in libX11 (`_XSend`) right after audio init. That has not been seen on a real Codespace yet. If it happens: run `sh scripts/novnc/screenshot.sh`, and send the first lines of `desktopRuntime/hs_err_pid*.log`.

- **Alpine Linux images (musl):** `setup.sh` and `start-desktop.sh` work there, but the game's native libraries are built for glibc, so the client crashes at startup (tested: SIGSEGV in libjemalloc.so). Use the Debian-based devcontainer route (F1 -> Codespaces: Rebuild Container).
