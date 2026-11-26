#!/bin/bash
# 대량 시험 데이터 만들기 (R-053). 저장소 루트에서, 앱이 떠 있을 때:
#   bash sdd/99_toolchain/testdata/run.sh                 # 공간 20개, 공간마다 위키 35(하위 글 10)·게시글 15, 댓글 10
#   bash sdd/99_toolchain/testdata/run.sh SPACES=5 WIKIS=10 POSTS=5 COMMENTS=2
# 먼저 개발 DB를 백업한다(README). Playwright 공식 이미지(브라우저 도구와 같음)의 Node로 compose 네트워크의 http://app:8080에 붙는다.
set -e
export MSYS_NO_PATHCONV=1
DIR="$(cd "$(dirname "$0")" && (pwd -W 2>/dev/null || pwd))"
NET="${NET:-ltis-tas-wiki_default}"
envs=(); for e in "$@"; do envs+=(-e "$e"); done
docker run --rm --network "$NET" "${envs[@]}" -v "$DIR:/work:ro" mcr.microsoft.com/playwright:v1.49.1-jammy node /work/make.js
