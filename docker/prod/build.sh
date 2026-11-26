#!/bin/bash
# 운영 이미지 만들기 (R-020, 2026-11-26 sdd 51-production-image). 저장소 루트에서:
#   bash docker/prod/build.sh                 # 개발 앱 이미지로 mvn package(테스트 포함)를 돌려 WAR를 만들고 이미지를 만든다(인터넷 필요)
#   bash docker/prod/build.sh <WAR 경로>      # 이미 만든 WAR로 이미지만 만든다(사내망: 인터넷이 되는 PC에서 만든 WAR를 가져와서)
# 태그: ltis-tas-wiki:<pom 버전>-<git 짧은 해시>(WAR를 주면 <pom 버전>-war)와 ltis-tas-wiki:latest. IMAGE로 이름을 바꿀 수 있다.
# 이미지를 다른 서버로 옮길 때: docker save ltis-tas-wiki:<태그> | gzip > taswiki.tar.gz → 서버에서 docker load < taswiki.tar.gz
set -euo pipefail
export MSYS_NO_PATHCONV=1
cd "$(dirname "$0")/../.."
IMAGE="${IMAGE:-ltis-tas-wiki}"
CTX=docker/prod
VERSION=$(grep -m1 -oE '<version>[^<]+</version>' pom.xml | sed -E 's#</?version>##g')

if [ $# -ge 1 ]; then
  cp "$1" "$CTX/ltis-tas-wiki.war"
  TAG="$VERSION-war"
else
  echo "[prod] WAR 빌드 (mvn package, 테스트 포함. 개발 앱 이미지 사용)"
  docker compose --profile app run --rm --no-deps -T app bash -c \
    "mvn -B -q -f /src/pom.xml -Dbuild.dir=/tmp/prodbuild clean package > /tmp/mvn.log 2>&1 || { grep -E 'ERROR|FAIL|Tests run:' /tmp/mvn.log | head -40; exit 1; }; cat /tmp/prodbuild/ltis-tas-wiki.war" > "$CTX/ltis-tas-wiki.war"
  TAG="$VERSION-$(git rev-parse --short HEAD)"
  if [ -n "$(git status --porcelain -- src frontend pom.xml)" ]; then TAG="$TAG-dirty"; fi
fi
[ -s "$CTX/ltis-tas-wiki.war" ] || { echo "[prod] WAR가 비어 있습니다"; exit 1; }
echo "[prod] 이미지 빌드 $IMAGE:$TAG"
docker build -q -t "$IMAGE:$TAG" -t "$IMAGE:latest" "$CTX"
docker image ls "$IMAGE:$TAG" --format '[prod] {{.Repository}}:{{.Tag}} {{.Size}}'
