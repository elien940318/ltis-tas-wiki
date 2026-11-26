#!/bin/bash
# 옛 JSP 화면과 지금 화면 비교 (R-052, 2026-11-26 50). 저장소 루트에서:
#   bash sdd/99_toolchain/browser/look.sh          # 옛 앱을 띄우고(처음만 빌드) 두 화면을 찍고 메뉴를 비교한다
#   bash sdd/99_toolchain/browser/look.sh clean    # 옛 앱 컨테이너·작업 폴더·DB(glider_old)를 지운다
# 옛 앱: React 도입 직전 커밋(OLD_COMMIT, 기본 fb32561)을 git worktree로 꺼내 별도 컨테이너(taswiki-oldui, 127.0.0.1:8081)와
# 별도 DB(glider_old, 그 커밋의 Flyway가 빈 DB에 만듦)로 띄운다. 지금 개발 앱·개발 DB는 건드리지 않는다. 앱(compose app)이 떠 있어야 한다.
# 그림은 OUT(기본 .playwright-mcp/look, git에 넣지 않음)에 둔다.
set -e
export MSYS_NO_PATHCONV=1
OLD_COMMIT="${OLD_COMMIT:-fb32561}"
WORK="${WORK:-${TMPDIR:-/tmp}/taswiki-oldui}"
OUT="${OUT:-.playwright-mcp/look}"
NET="${NET:-ltis-tas-wiki_default}"
PW_VERSION=1.49.1
winpath(){ (cd "$1" && (pwd -W 2>/dev/null || pwd)); }

if [ "$1" = "clean" ]; then
  docker rm -f taswiki-oldui >/dev/null 2>&1 || true
  git worktree remove --force "$WORK" 2>/dev/null || true
  docker compose exec -T mysql mysql -uroot -ppass -e "DROP DATABASE IF EXISTS glider_old" 2>/dev/null
  echo "정리함: 컨테이너 taswiki-oldui, 작업 폴더 $WORK, DB glider_old"
  exit 0
fi

[ -d "$WORK" ] || git worktree add -q --detach "$WORK" "$OLD_COMMIT"
docker compose exec -T mysql mysql -uroot -ppass -e "CREATE DATABASE IF NOT EXISTS glider_old DEFAULT CHARACTER SET utf8 COLLATE utf8_general_ci" 2>/dev/null
if [ -z "$(docker ps -q -f name=^taswiki-oldui$)" ]; then
  docker rm -f taswiki-oldui >/dev/null 2>&1 || true
  docker run -d --name taswiki-oldui --network "$NET" -p 127.0.0.1:8081:8080 -v "$(winpath "$WORK"):/src:ro" -v ltis-tas-wiki_m2-cache:/root/.m2 \
    -e DB_HOST=mysql -e DB_NAME=glider_old -e TASWIKI_DATA_DIR=/tmp/data -e TZ=Asia/Seoul \
    -e SPRING_FLYWAY_LOCATIONS=classpath:db/migration,filesystem:/src/docker/flyway-dev \
    ltis-tas-wiki-dev-app bash -c "tr -d '\r' < /src/docker/app/run.sh > /tmp/run.sh && exec bash /tmp/run.sh" >/dev/null
  echo "옛 앱($OLD_COMMIT) 빌드·기동 중..."
fi
for i in $(seq 1 60); do [ "$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8081/actuator/health)" = 200 ] && break; sleep 5; done
mkdir -p "$OUT"
DIR="$(winpath "$(dirname "$0")")"
docker run --rm --network "$NET" -v "$DIR:/work:ro" -v "$(winpath "$OUT"):/out" "mcr.microsoft.com/playwright:v${PW_VERSION}-jammy" \
  sh -c "cd /tmp && npm init -y >/dev/null && npm i playwright@${PW_VERSION} --no-audit --no-fund >/dev/null 2>&1 && NODE_PATH=/tmp/node_modules node /work/look-compare.js"
echo "그림 폴더: $OUT"
