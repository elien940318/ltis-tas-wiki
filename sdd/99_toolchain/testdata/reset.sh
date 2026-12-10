#!/bin/bash
# 시험 데이터 정리 (R-079). 저장소 루트에서, 앱과 DB가 떠 있을 때: bash sdd/99_toolchain/testdata/reset.sh
# 기본공간(1번)과 회원·그룹은 남기고 공간·위키·게시판·템플릿을 실제로 지운다(reset.sql). 개발 DB 전용, 먼저 백업한다(README).
# 지우는 행이 가리키던 첨부·로고 파일만 데이터 폴더에서 지우고, 저장 전 임시 첨부(temp)는 모두 지운다. 회원 사진은 남긴다.
set -e
export MSYS_NO_PATHCONV=1
DIR="$(cd "$(dirname "$0")" && pwd)"
q() { docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 -N glider -e "$1" 2>/dev/null; }

if [ "$CONFIRM" != "1" ]; then
  echo "개발 DB의 공간·위키·게시판을 지웁니다. 백업했으면 CONFIRM=1을 붙여 다시 실행하세요."
  q "SELECT CONCAT('지금 공간 ', (SELECT COUNT(*) FROM we_space), ', 위키 ', (SELECT COUNT(*) FROM we_wiki), ', 게시글 ', (SELECT COUNT(*) FROM we_bbs))"
  exit 2
fi

# 1. 지울 파일 목록(위키 첨부·썸네일, 다른 공간의 로고). 경로는 데이터 폴더 아래 real
files=$(q "SELECT CONCAT(WE_FILE_SAVE_PATH, WE_FILE_SAVE_NAME) FROM we_wiki_file WHERE WE_FILE_SAVE_NAME IS NOT NULL
           UNION SELECT CONCAT(WE_THUMB_PATH, WE_THUMB_NAME) FROM we_wiki_file WHERE WE_THUMB_NAME IS NOT NULL
           UNION SELECT CONCAT(WE_IMG_PATH, WE_IMG_NAME) FROM we_space_image WHERE WE_SPACE_IDX <> 1 AND WE_IMG_NAME IS NOT NULL")

# 2. 행 지우기
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < "$DIR/reset.sql" 2>/dev/null

# 3. 파일 지우기(앱 컨테이너의 데이터 폴더). 경로에 .. 이 든 값은 건너뛴다
printf '%s\n' "$files" | docker compose exec -T app sh -c '
  n=0
  while IFS= read -r f; do
    case "$f" in ""|*..*) continue ;; esac
    p="$TASWIKI_DATA_DIR/real/${f#/}"
    [ -f "$p" ] && rm -f "$p" && n=$((n+1))
  done
  rm -rf "$TASWIKI_DATA_DIR"/temp/*
  find "$TASWIKI_DATA_DIR/real" -mindepth 1 -type d -empty -delete 2>/dev/null || true
  echo "지운 파일 $n개, 임시 첨부 폴더 비움"'
echo "정리 끝. 이어서: bash sdd/99_toolchain/testdata/run.sh MODE=organized"
