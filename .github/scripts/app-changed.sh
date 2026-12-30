#!/usr/bin/env bash
# Prints false when a pull request changes only the website or the documentation, so nothing that Gradle builds.
# Needs a checkout with a depth of 2: the first parent of the merge commit is the target branch.
# Everything else prints true, also when the changes cannot be read.
set -euo pipefail

if [ "${GITHUB_EVENT_NAME:-}" != pull_request ]; then
  echo true
  exit
fi

# Without --no-renames, a source file moved to docs/ would show up only under its new path
if ! files="$(git -c core.quotePath=false diff --name-only --no-renames HEAD^1 HEAD)" || [ -z "$files" ]; then
  echo true
elif grep -qvE '^(website|docs)/|\.md$' <<< "$files"; then
  echo true
else
  echo false
fi
