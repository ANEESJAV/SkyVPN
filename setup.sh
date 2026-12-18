#!/usr/bin/env bash
# Sky VPN build ki tayyari: ics-openvpn (pinned) clone karo, overlay lagao, patches lagao.
set -euo pipefail

UPSTREAM_SHA="406ca60e28a6a927064539c32f97a0b6839f8d3f"
WORK="${1:-build-work}"
HERE="$(cd "$(dirname "$0")" && pwd)"

if [ ! -d "$WORK/.git" ]; then
  git clone https://github.com/schwabe/ics-openvpn.git "$WORK"
fi
cd "$WORK"
git checkout --quiet "$UPSTREAM_SHA"
git submodule update --init --recursive --depth 1

# Sky VPN overlay (flavor yourvpn)
cp -r "$HERE/overlay/main/src/yourvpn" main/src/

# Chhote badlaav: flavor, Compose, WireGuard, OpenVPN3/SWIG band
python3 "$HERE/patch.py" .

echo "Sky VPN source ready in $WORK"
