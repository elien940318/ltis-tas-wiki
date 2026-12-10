#!/bin/bash
# 대량 시험 데이터 만들기 (R-053). 저장소 루트에서, 앱이 떠 있을 때:
#   bash sdd/99_toolchain/testdata/run.sh                 # 공간 20개, 공간마다 위키 35(하위 글 10)·게시글 15, 댓글 10
#   bash sdd/99_toolchain/testdata/run.sh SPACES=5 WIKIS=10 POSTS=5 COMMENTS=2
#   bash sdd/99_toolchain/testdata/run.sh MODE=organized  # 정리한 시험 데이터(R-079): 공간·문서 → 실행 계획(explain.sh) → 화면 캡처·개선 보고서
# 먼저 개발 DB를 백업한다(README). Playwright 공식 이미지(브라우저 도구와 같음)의 Node로 compose 네트워크의 http://app:8080에 붙는다.
set -e
export MSYS_NO_PATHCONV=1
PW_VERSION=1.49.1
IMAGE="mcr.microsoft.com/playwright:v${PW_VERSION}-jammy"
HERE="$(cd "$(dirname "$0")" && pwd)"
DIR="$(cd "$(dirname "$0")" && (pwd -W 2>/dev/null || pwd))"
NET="${NET:-ltis-tas-wiki_default}"
envs=(); organized=0
for e in "$@"; do envs+=(-e "$e"); [ "$e" = "MODE=organized" ] && organized=1; done

# MODE=organized PHASE=sync(83, R-084): 이미 있는 개발자 위키에 빠진 보고서만 더하고 목록을 맞춘다. 캡처·실행 계획 없이 한 번에
sync=0; for e in "$@"; do [ "$e" = "PHASE=sync" ] && sync=1; done
if [ "$organized" = "1" ] && [ "$sync" = "1" ]; then
  docker run --rm --network "$NET" "${envs[@]}" -v "$DIR:/work:ro" "$IMAGE" node /work/make.js
  exit
fi

if [ "$organized" != "1" ]; then
  docker run --rm --network "$NET" "${envs[@]}" -v "$DIR:/work:ro" "$IMAGE" node /work/make.js
  exit
fi

# MODE=organized: 1) 공간·문서 2) 실행 계획 3) 화면 캡처(playwright 설치)·개선 보고서
docker run --rm --network "$NET" "${envs[@]}" -e PHASE=base -v "$DIR:/work:ro" "$IMAGE" node /work/make.js
PLANS="$(mktemp -d)"
bash "$HERE/explain.sh" "$PLANS"
PLANS_W="$(cd "$PLANS" && (pwd -W 2>/dev/null || pwd))"
# SHOTS_DIR(PC 폴더)을 주면 캡처 PNG도 거기에 남긴다(눈으로 확인용)
shots=(); [ -n "$SHOTS_DIR" ] && shots=(-v "$(cd "$SHOTS_DIR" && (pwd -W 2>/dev/null || pwd)):/shots" -e SHOTS_OUT=/shots)
docker run --rm --network "$NET" "${envs[@]}" "${shots[@]}" -e PHASE=dev -v "$DIR:/work:ro" -v "$PLANS_W:/plans:ro" "$IMAGE" \
  sh -c "cd /tmp && npm init -y >/dev/null && npm i playwright@${PW_VERSION} --no-audit --no-fund >/dev/null 2>&1 && NODE_PATH=/tmp/node_modules node /work/make.js"
rm -rf "$PLANS"
