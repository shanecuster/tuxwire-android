#!/usr/bin/env bash
# Points tuxwire-android at a new tuxwire-core commit.
# Usage: scripts/bump-core.sh <full 40-character commit hash from the tuxwire repo>
# It rewrites the pinned `rev` in rust/Cargo.toml and in rust/Cargo.lock, so
# the two always agree, then lets Cargo check the lock file is consistent.
set -euo pipefail

NEW="${1:?usage: bump-core.sh <40-character commit hash>}"
# A full hash is exactly 40 hex digits; anything else would break the pin.
[[ "$NEW" =~ ^[0-9a-f]{40}$ ]] || { echo "not a full 40-character hash: $NEW" >&2; exit 1; }

cd "$(dirname "$0")/../rust"
# The hash currently pinned: the value after `rev = "` in Cargo.toml.
OLD="$(grep -oP 'tuxwire-core = \{ git = "[^"]+", rev = "\K[0-9a-f]{40}' Cargo.toml)"
[[ -n "$OLD" ]] || { echo "could not find the current rev in Cargo.toml" >&2; exit 1; }
echo "old: $OLD"
echo "new: $NEW"

# Replace the old hash with the new one in both files (it appears twice in
# Cargo.lock: once after `rev=` and once after the `#`).
sed -i "s/$OLD/$NEW/g" Cargo.toml Cargo.lock

# `--locked` fails if Cargo.lock doesn't match Cargo.toml, and fetching the new
# commit proves it exists on GitHub (so push the tuxwire repo first).
cargo metadata --locked --format-version 1 >/dev/null
echo "ok: pinned tuxwire-core to $NEW"
