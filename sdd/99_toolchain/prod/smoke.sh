#!/bin/bash
# 운영 이미지 확인 (R-020·R-028, 2026-11-26 sdd 51-production-image). 저장소 루트에서:
#   bash sdd/99_toolchain/prod/smoke.sh            # 운영 이미지를 만들고(build.sh, 테스트 포함) 확인
#   SKIP_BUILD=1 bash sdd/99_toolchain/prod/smoke.sh   # 이미 만든 ltis-tas-wiki:latest로 확인
# 운영 이미지를 개발 compose 네트워크에 붙여 개발 MySQL의 새 빈 DB(glider_prodcheck)로 띄운다(운영처럼 앱 하나 + 밖의 DB).
# 개발 DB(glider)와 개발 앱은 건드리지 않는다. 끝나면 컨테이너·볼륨·DB를 지운다. 마지막 줄 "합계 OK n, !! 0"이어야 한다.
set -u
export MSYS_NO_PATHCONV=1
cd "$(dirname "$0")/../../.."
IMG="${IMG:-ltis-tas-wiki:latest}"; NET="${NET:-ltis-tas-wiki_default}"; NAME=taswiki-prodcheck; VOL=taswiki-prodcheck-data
# MSYS_NO_PATHCONV=1이라 Windows용 curl·docker에는 /tmp/… 경로가 그대로 간다. 임시 폴더는 처음부터 C:/… 형식으로 잡는다
B=http://127.0.0.1:8092; J=$(mktemp -d); J=$(cygpath -m "$J" 2>/dev/null || echo "$J"); ok=0; bad=0
chk(){ exp=$1; got=$2; label=$3; if [ "$got" = "$exp" ]; then ok=$((ok+1)); m=OK; else bad=$((bad+1)); m='!!'; fi; echo "$m 기대 $exp 실제 $got  $label"; }
q(){ docker compose exec -T mysql mysql -uroot -ppass -N -e "$1" 2>/dev/null; }
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$J/c"; }
cleanup(){ docker rm -f $NAME >/dev/null 2>&1; docker volume rm $VOL >/dev/null 2>&1; q "DROP DATABASE IF EXISTS glider_prodcheck"; rm -rf "$J"; }
trap cleanup EXIT

if [ "${SKIP_BUILD:-}" != "1" ]; then
  echo "== 운영 이미지 빌드 (docker/prod/build.sh)"
  bash docker/prod/build.sh || { echo "!! 빌드 실패"; exit 1; }
fi
echo "== 이미지: $(docker image inspect $IMG -f '{{.Config.User}} {{.Config.Env}}' | grep -o 'taswiki\|SPRING_PROFILES_ACTIVE=prod\|TASWIKI_DATA_DIR=/data' | tr '\n' ' ')"
chk "app.war" "$(docker run --rm --entrypoint sh $IMG -c 'ls -A /app' | tr '\n' ' ' | sed 's/ $//')" "이미지 /app에는 WAR만(시크릿·설정 파일 없음)"
# WAR 안 목록은 개발 이미지의 jar로 본다(JRE 이미지에는 jar·unzip이 없다)
docker run --rm --entrypoint cat $IMG /app/app.war > "$J/app.war"
WL=$(docker run --rm -v "$J:/w:ro" ltis-tas-wiki-dev-app jar tf /w/app.war)
chk "1 0" "$(echo "$WL" | grep -c 'WEB-INF/classes/app/index.html') $(echo "$WL" | grep -c 'flyway-dev\|R__dev_seed\|activekey\|\.env$')" "WAR에 화면 있음, 개발 계정 시드·옛 키·.env 없음"
echo "     config.properties: $(unzip -p "$J/app.war" WEB-INF/classes/spring/properties/config/config.properties 2>/dev/null | grep -v '^#' | tr '\n' ' ')"
q "DROP DATABASE IF EXISTS glider_prodcheck; CREATE DATABASE glider_prodcheck DEFAULT CHARACTER SET utf8 COLLATE utf8_general_ci"

echo "== 시크릿이 빠지면 기동하지 않는다"
run_fail(){ # $@: docker run 환경 인자
  docker rm -f $NAME >/dev/null 2>&1
  docker run -d --name $NAME --network $NET "$@" $IMG >/dev/null || echo "     docker run 실패"
  for i in $(seq 1 60); do [ "$(docker inspect -f '{{.State.Running}}' $NAME 2>/dev/null)" = false ] && break; sleep 2; done
  code=$(docker inspect -f '{{.State.Running}}/{{.State.ExitCode}}' $NAME); logs=$(docker logs $NAME 2>&1); docker rm -f $NAME >/dev/null 2>&1
}
run_fail -e DB_HOST=mysql -e DB_NAME=glider_prodcheck
chk "false/1" "$code" "DB_USERNAME·DB_PASSWORD·키 환경 변수 없음 → 종료"
echo "     이유: $(echo "$logs" | grep -o "Could not resolve placeholder '[A-Z_]*'" | head -1)"
run_fail -e DB_HOST=mysql -e DB_NAME=glider_prodcheck -e DB_USERNAME=root -e DB_PASSWORD=pass -e TASWIKI_REMEMBER_ME_KEY=
chk "false/1" "$code" "TASWIKI_REMEMBER_ME_KEY 빈 값 → 종료"
echo "     이유: $(echo "$logs" | grep -o '운영 설정이 빠졌습니다[^.]*' | head -1)"
run_fail -e DB_HOST=mysql -e DB_NAME=glider_prodcheck -e DB_USERNAME=root -e DB_PASSWORD=pass -e TASWIKI_REMEMBER_ME_KEY=short
chk "false/1" "$code" "TASWIKI_REMEMBER_ME_KEY 32자 미만 → 종료"
chk 0 "$(echo "$logs" | grep -c 'pass\b\|=short')" "로그에 비밀번호·키 값 없음"

echo "== 정상 기동 (빈 DB, 초기 관리자는 환경 변수)"
KEY=$(head -c 48 /dev/urandom | base64 | tr -d '\n=+/' | head -c 48); APW="Prod$(head -c 12 /dev/urandom | base64 | tr -d '\n=+/' | head -c 12)9"
printf 'DB_HOST=mysql\nDB_NAME=glider_prodcheck\nDB_USERNAME=root\nDB_PASSWORD=pass\nTASWIKI_REMEMBER_ME_KEY=%s\nTASWIKI_ADMIN_ID=prodadmin\nTASWIKI_ADMIN_PASSWORD=%s\n' "$KEY" "$APW" > "$J/env"
ENVF="$J/env"
start(){ docker run -d --name $NAME --network $NET -p 127.0.0.1:8092:8080 --env-file "$ENVF" -v $VOL:/data $IMG >/dev/null
  for i in $(seq 1 90); do [ "$(curl -s -o /dev/null -w '%{http_code}' $B/actuator/health)" = 200 ] && break; sleep 2; done
  [ "$(curl -s -o /dev/null -w '%{http_code}' $B/actuator/health)" = 200 ] || { echo "     기동 실패 로그:"; docker logs $NAME 2>&1 | grep -E " ERROR |Caused by|운영 설정" | head -5 | cut -c1-250; }; }
start
chk 200 "$(curl -s -o /dev/null -w '%{http_code}' $B/actuator/health)" "헬스 /actuator/health"
L=$(docker logs $NAME 2>&1)
# prod는 com.ltis.taswiki 로그가 WARN이라 "Started TasWikiApplication"은 남지 않는다. Tomcat·프로필 줄로 본다
echo "     기동: $(echo "$L" | grep -o 'Tomcat started on port[^ ]* [0-9]*' | head -1), 프로필: $(echo "$L" | grep -o 'profile[s]* [a-z]* *active: "[a-z]*"' | head -1)"
chk 0 "$(echo "$L" | grep -c '무작위 키')" "자동 로그인 키 경고 없음(설정한 키 사용)"
chk 10001 "$(docker exec $NAME id -u)" "실행 사용자(루트 아님)"
LATEST_V=$(ls src/main/resources/db/migration | sed -n 's/^V\([0-9]*\)__.*/\1/p' | sort -n | tail -1)  # 기대값은 마이그레이션 폴더의 마지막 V(83)
chk "$LATEST_V 1 prodadmin" "$(q "select max(cast(version as unsigned)) from glider_prodcheck.flyway_schema_history; select count(*) from glider_prodcheck.we_user; select we_user_id from glider_prodcheck.we_user" | tr '\n' ' ' | sed 's/ $//')" "Flyway 최신(V$LATEST_V), 회원은 초기 관리자 하나(개발 계정 시드 없음)"
A=$(curl -s $B/app/login | grep -o '/app/assets/[^"]*\.js' | head -1)
chk 200 "$(curl -s -o /dev/null -w '%{http_code}' $B$A)" "화면 파일 (비로그인)"
chk 302 "$(curl -s -o /dev/null -w '%{http_code}' $B/app/dashboard)" "다른 화면 (비로그인 → 로그인)"
curl -s -c $J/c -b $J/c -o /dev/null $B/
chk 302 "$(curl -s -c $J/c -b $J/c -o /dev/null -w '%{http_code}' --data-urlencode j_username=prodadmin --data-urlencode "j_password=$APW" --data-urlencode "_csrf=$(tok)" $B/user/login)" "초기 관리자 로그인"
ME=$(curl -s -b $J/c $B/api/me); echo "     /api/me: $(echo "$ME" | grep -o '"userId":"[^"]*"\|"admin":[a-z]*\|"passwordChangeRequired":[a-z]*' | tr '\n' ' ')"
chk 403 "$(curl -s -b $J/c -o /dev/null -w '%{http_code}' -X POST $B/api/me/away)" "토큰 없는 POST (CSRF 403)"
chk 404 "$(curl -s -b $J/c -o $J/e.html -w '%{http_code}' $B/r051/no-such)" "없는 화면 주소 (HTML 오류 화면)"
chk 404 "$(curl -s -b $J/c -o /dev/null -w '%{http_code}' $B/api/r051-no-such)" "없는 API 주소 (JSON)"
echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==' | base64 -d > $J/p.png
UPC=$(curl -s -b $J/c -c $J/c -o $J/up.json -w '%{http_code}' -H "X-XSRF-TOKEN: $(tok)" -F "file=@$J/p.png;type=image/png" $B/api/uploads)
chk 200 "$UPC" "첨부 올리기 /api/uploads"
echo "     응답: $(head -c 120 $J/up.json)"
SAVE=$(grep -o '"saveName":"[^"]*"' $J/up.json | cut -d'"' -f4)
chk 1 "$(docker exec $NAME sh -c "find /data -type f -name '$SAVE' | wc -l" | tr -d ' ')" "올린 파일($SAVE)이 데이터 볼륨(/data)에"
echo "== 컨테이너를 새로 만들어도 데이터가 남는다(볼륨)"
docker rm -f $NAME >/dev/null; start
chk 200 "$(curl -s -o /dev/null -w '%{http_code}' $B/actuator/health)" "다시 기동"
chk 1 "$(docker exec $NAME sh -c "find /data -type f -name '$SAVE' | wc -l" | tr -d ' ')" "볼륨의 파일 그대로"
chk 1 "$(q "select count(*) from glider_prodcheck.we_user")" "초기 관리자를 다시 만들지 않음(회원 1)"
L=$(docker logs $NAME 2>&1)
echo "     ERROR 로그: $(echo "$L" | grep -c ' ERROR ')"
echo "합계 OK $ok, !! $bad"
