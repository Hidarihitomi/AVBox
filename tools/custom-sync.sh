#!/usr/bin/env bash
set -euo pipefail
repo=$(git rev-parse --show-toplevel)
cd "$repo"
source custom/config.env
upstream_sha=${1:-}
mode=${2:-}
[[ -z "$mode" || "$mode" == --push ]] || { echo 'Usage: tools/custom-sync.sh [upstream-SHA] [--push]' >&2; exit 1; }
[[ -z "$(git status --porcelain)" ]] || { echo 'Worktree must be clean.' >&2; exit 1; }
[[ $(git branch --show-current) == main ]] || { echo 'Run from main.' >&2; exit 1; }
fork=$(git rev-parse HEAD)
git fetch --no-tags origin main
[[ $(git rev-parse origin/main) == "$fork" ]] || { echo 'Local main differs from origin/main; update it first.' >&2; exit 1; }
git fetch --no-tags "$UPSTREAM_URL" main
latest=$(git rev-parse FETCH_HEAD)
if [[ -z "$upstream_sha" ]]; then upstream_sha=$latest; fi
[[ "$upstream_sha" =~ ^[0-9a-f]{40}$ ]] || { echo 'Expected a full upstream commit SHA.' >&2; exit 1; }
git merge-base --is-ancestor "$upstream_sha" "$latest" || { echo 'SHA is not on fetched upstream main.' >&2; exit 1; }
mapfile -t patches < <(find custom/patches -maxdepth 1 -type f -name '*.patch' -printf '%f\n' | LC_ALL=C sort)
(( ${#patches[@]} > 0 )) || { echo 'No patches: refusing to discard customizations.' >&2; exit 1; }
temp_root=${CUSTOM_TEMP_ROOT:-${RUNNER_TEMP:-$(dirname "$repo")}}
mkdir -p "$temp_root"
work=$(mktemp -d "$temp_root/custom-sync.XXXXXX")
rmdir "$work"
git worktree add --detach "$work" "$fork"
trap 'echo "Sync stopped; inspect worktree: $work (main was not changed)." >&2' ERR
(
    cd "$work"
    git read-tree --reset -u "$upstream_sha"
    for patch in "${patches[@]}"; do
        git apply --3way --index "$repo/custom/patches/$patch"
        [[ -z "$(git ls-files -u)" ]]
    done
    git rm -r -f --ignore-unmatch -- .github/workflows custom ':(glob)tools/custom*'
    while IFS= read -r -d '' path; do
        case "$path" in
            .github/workflows/*|custom/*|tools/custom*) git restore --source="$fork" --staged --worktree -- "$path" ;;
        esac
    done < <(git ls-tree -r -z --name-only "$fork" -- .github/workflows custom tools)
    python3 tools/custom-version.py
    printf '%s\n' "$upstream_sha" > custom/upstream-sha.txt
    git add -A
    if git diff --cached --quiet; then
        echo 'Snapshot unchanged; using the existing fork commit.'
    else
        git -c user.name="${GIT_AUTHOR_NAME:-github-actions[bot]}" -c user.email="${GIT_AUTHOR_EMAIL:-41898282+github-actions[bot]@users.noreply.github.com}" commit -m "Sync upstream $upstream_sha and replay customizations"
    fi
)
commit=$(git -C "$work" rev-parse HEAD)
branch="custom-sync-${commit:0:12}"
if git show-ref --verify --quiet "refs/heads/$branch"; then
    [[ $(git rev-parse "refs/heads/$branch") == "$commit" ]] || { echo 'Result branch already points to a different commit.' >&2; exit 1; }
else
    git branch "$branch" "$commit"
fi
if [[ "$mode" == --push ]]; then
    git push origin "$commit:refs/heads/main"
fi
if [[ -n "${GITHUB_OUTPUT:-}" ]]; then printf 'commit=%s\nupstream_sha=%s\n' "$commit" "$upstream_sha" >> "$GITHUB_OUTPUT"; fi
git worktree remove "$work"
trap - ERR
printf 'Created %s at %s\n' "$branch" "$commit"
