FROM mcr.microsoft.com/devcontainers/universal:2

# The universal image ships an apt source for Yarn whose signing key has expired. The desktop-lite feature runs
# "apt-get update", which aborts on that error ("NO_PUBKEY 62D54FD4003F6525") and fails the whole build.
# Nothing here needs Yarn from apt, so drop the source.
USER root
RUN rm -f /etc/apt/sources.list.d/yarn.list \
 && (grep -rl "dl.yarnpkg.com" /etc/apt/sources.list.d 2>/dev/null | xargs -r rm -f) \
 && sed -i '/dl.yarnpkg.com/d' /etc/apt/sources.list
USER codespace
