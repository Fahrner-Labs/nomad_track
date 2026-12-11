#!/bin/sh
# Prepares a fresh checkout for work: git hooks and the Android SDK location.
# Paperclip agents run this when their workspace is created; humans run it once per clone.
set -eu
cd "$(dirname "$0")/.."

git config core.hooksPath .githooks
chmod +x .githooks/pre-commit

if [ ! -f local.properties ] && [ -n "${ANDROID_HOME:-}" ]; then
  printf 'sdk.dir=%s\n' "$ANDROID_HOME" > local.properties
fi
