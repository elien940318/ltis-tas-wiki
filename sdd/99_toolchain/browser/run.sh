#!/bin/bash
# 브라우저 확인 실행기. 저장소 루트에서: bash sdd/99_toolchain/browser/run.sh <phase> [VAR=값 ...]
# Playwright 공식 이미지(Chromium 포함)를 compose 네트워크에 붙여 http://app:8080 으로 접속한다. 앱이 떠 있어야 한다.
set -e
export MSYS_NO_PATHCONV=1
PW_VERSION=1.49.1
DIR="$(cd "$(dirname "$0")" && (pwd -W 2>/dev/null || pwd))"
NET="${NET:-ltis-tas-wiki_default}"
phase="$1"; shift || true
envs=(); for e in "$@"; do envs+=(-e "$e"); done
docker run --rm --network "$NET" "${envs[@]}" -v "$DIR:/work:ro" \
  "mcr.microsoft.com/playwright:v${PW_VERSION}-jammy" \
  sh -c "cd /tmp && npm init -y >/dev/null && npm i playwright@${PW_VERSION} --no-audit --no-fund >/dev/null 2>&1 && NODE_PATH=/tmp/node_modules node /work/csrf-check.js $phase"
