#!/usr/bin/env bash
# Ubuntu 23.10+ blocks unprivileged user namespaces for apps without an AppArmor
# profile, so Electron's sandbox can't start and it aborts with:
#   "The SUID sandbox helper binary was found, but is not configured correctly"
# This installs a profile (same approach Ubuntu uses for VS Code / Chrome) that
# lets this project's Electron binary use user namespaces, keeping the sandbox on.
#
# Usage:  sudo ./scripts/setup-sandbox.sh            (install)
#         sudo ./scripts/setup-sandbox.sh --remove   (uninstall)
set -euo pipefail

PROFILE_NAME=wikirand-electron
PROFILE_FILE=/etc/apparmor.d/$PROFILE_NAME

if [[ $EUID -ne 0 ]]; then
  echo "Run with sudo: sudo $0 $*" >&2
  exit 1
fi

if [[ "${1:-}" == "--remove" ]]; then
  if [[ -f $PROFILE_FILE ]]; then
    apparmor_parser -R "$PROFILE_FILE" 2>/dev/null || true
    rm -f "$PROFILE_FILE"
  fi
  echo "Removed $PROFILE_FILE"
  exit 0
fi

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ELECTRON="$ROOT/node_modules/electron/dist/electron"
if [[ ! -x $ELECTRON ]]; then
  echo "Electron not found at $ELECTRON — run 'npm install' (and 'npm start' once) first." >&2
  exit 1
fi

cat > "$PROFILE_FILE" <<EOF
# Lets WikiRand's Electron create user namespaces for its sandbox.
abi <abi/4.0>,
include <tunables/global>

profile $PROFILE_NAME "$ELECTRON" flags=(unconfined) {
  userns,

  include if exists <local/$PROFILE_NAME>
}
EOF

apparmor_parser -r "$PROFILE_FILE"
echo "Installed AppArmor profile for: $ELECTRON"
echo "Now run: npm start"
