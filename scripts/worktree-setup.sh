#!/usr/bin/env bash
# Run inside a new `git worktree`: copies git-ignored local config files (local.properties,
# signing, IDE run configs, ...) from the main worktree, keeping relative paths.
# Never overwrites an existing file unless --force. Safe to re-run.
set -euo pipefail

force=0
case "${1:-}" in
  --force) force=1 ;;
  "") ;;
  *) echo "usage: $0 [--force]" >&2; exit 2 ;;
esac

target=$(git rev-parse --show-toplevel)
common=$(cd "$(git rev-parse --git-common-dir)" && pwd -P)
main=$(dirname "$common")
if [ "$(cd "$target" && pwd -P)" = "$main" ]; then
  echo "this is the main worktree; run this script inside a new git worktree" >&2
  exit 1
fi

# Regenerable output is skipped.
skip='(^|/)(build|\.gradle|\.kotlin|\.idea|xcuserdata|captures|\.cxx|\.externalNativeBuild|node_modules)/|(^|/)\.DS_Store$'

if [ "$(git -C "$main" rev-parse --is-inside-work-tree 2>/dev/null)" != true ]; then
  echo "resolved main worktree '$main' is not a git work tree" >&2
  exit 1
fi

# Read the list into a file first so a git failure is not hidden by process substitution.
list=$(mktemp)
trap 'rm -f "$list"' EXIT
git -C "$main" ls-files --others --ignored --exclude-standard -z > "$list"

copied=0
while IFS= read -r -d '' rel; do
  [[ "$rel" =~ $skip ]] && continue
  dest="$target/$rel"
  if [ -e "$dest" ] && [ "$force" -eq 0 ]; then continue; fi
  mkdir -p "$(dirname "$dest")"
  cp -p "$main/$rel" "$dest"
  echo "copied $rel"
  copied=$((copied + 1))
done < "$list"

echo "done: $copied file(s) copied"
