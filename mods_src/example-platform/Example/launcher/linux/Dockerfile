FROM rust:1.90-bookworm
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends libwebkit2gtk-4.1-dev libgtk-3-dev libssl-dev librsvg2-dev patchelf python3-venv python3-dev nodejs npm xvfb xauth dbus-x11 libsecret-tools gnome-keyring mesa-utils xdg-utils ca-certificates && rm -rf /var/lib/apt/lists/*
WORKDIR /work
