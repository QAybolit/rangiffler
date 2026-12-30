#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

main=master
git rev-parse -q --verify "$main" > /dev/null || main=origin/master
base=$(git merge-base "$main" HEAD)

declared() {
    case "$1" in
        *.json) sed -n 's/^  "version": "\([^"]*\)".*/\1/p' ;;
        *) sed -n "s/^version = '\([^']*\)'.*/\1/p" ;;
    esac
}

failed=0
for manifest in rfr-gql-client/package.json rfr-api/build.gradle rfr-auth/build.gradle; do
    module=${manifest%/*}
    if git diff --quiet "$base" -- "$module" && [ -z "$(git ls-files -o --exclude-standard -- "$module")" ]; then
        continue
    fi
    old=$(git show "$main:$manifest" | declared "$manifest")
    new=$(declared "$manifest" < "$manifest")
    IFS=. read -r major minor _ <<< "$old"
    IFS=. read -r head tail _ <<< "$new"
    if ! (( head > major || (head == major && tail > minor) )); then
        echo "$module has changes, so raise its version in $manifest from $new to at least $major.$((minor + 1)).0"
        failed=1
    fi
    if [ "$module" = rfr-gql-client ]; then
        # npm keeps the version of the package twice in the lock file, near its top
        locked=$(sed -n '1,12s/^ *"version": "\([^"]*\)".*/\1/p' "$module/package-lock.json" | sort -u)
        if [ "$locked" != "$new" ]; then
            echo "$module/package-lock.json does not have the version $new of package.json, so run npm install in $module"
            failed=1
        fi
    fi
done
exit "$failed"
