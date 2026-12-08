#!/bin/bash
# 페르소나 시나리오 실행기. 저장소 루트에서: bash sdd/99_toolchain/persona/run.sh
# 개발 DB를 백업하고 → 시나리오를 돌리고 → DB와 이번에 올린 첨부 파일을 되돌린다. 캡처는 .playwright-mcp/persona/(git 제외)
set -e
export MSYS_NO_PATHCONV=1
PW_VERSION=1.49.1
DIR="$(cd "$(dirname "$0")" && (pwd -W 2>/dev/null || pwd))"
ROOT="$(pwd)"
OUT="$ROOT/.playwright-mcp/persona"
NET="${NET:-ltis-tas-wiki_default}"
mkdir -p "$OUT"
OUT_W="$(cd "$OUT" && (pwd -W 2>/dev/null || pwd))"
BACKUP="$OUT/backup_before.sql"

docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > "$BACKUP" 2>/dev/null
docker compose exec -T app sh -c 'touch /tmp/persona-mark'
echo "== DB 백업: $BACKUP"

set +e
docker run --rm --network "$NET" -v "$DIR:/work:ro" -v "$OUT_W:/out" \
  "mcr.microsoft.com/playwright:v${PW_VERSION}-jammy" \
  sh -c "cd /tmp && npm init -y >/dev/null && npm i playwright@${PW_VERSION} --no-audit --no-fund >/dev/null 2>&1 && NODE_PATH=/tmp/node_modules node /work/persona-walk.js"
code=$?
set -e

docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < "$BACKUP" 2>/dev/null
docker compose exec -T app sh -c 'find /data/real /data/temp -type f -newer /tmp/persona-mark -delete'
echo "== DB와 첨부 파일을 되돌림"
exit $code
