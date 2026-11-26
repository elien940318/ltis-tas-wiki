#!/usr/bin/env bash
# 외장 Tomcat 배포 확인 (2026-11-26 49, 사용자 결정: 실행형 WAR와 함께 외장 Tomcat 배포를 유지한다)
# 앱 이미지(Tomcat 9 + JDK 11 + Maven) 안에서 WAR를 빌드해 Tomcat webapps/ROOT.war로 띄우고, 개발 DB(compose 네트워크의
# mysql)에 붙여 curl로 확인한다. 실행 중인 앱 컨테이너와는 다른 컨테이너라 포트가 겹치지 않는다. 저장소 루트에서 실행한다.
#   bash sdd/99_toolchain/war/external-tomcat.sh
# 마지막 줄 "합계 OK n, !! 0"이어야 한다. 처음 실행은 Maven·Node 캐시(볼륨 m2-cache)가 있으면 몇 분 걸린다.
set -u
cd "$(dirname "$0")/../../.."
MSYS_NO_PATHCONV=1 docker compose --profile app run --rm --no-deps -T app bash -s <<'INNER'
set -u
B=http://localhost:8080; J=/tmp/jar; ok=0; bad=0
chk(){ exp=$1; got=$2; label=$3; if [ "$got" = "$exp" ]; then ok=$((ok+1)); m=OK; else bad=$((bad+1)); m='!!'; fi; echo "$m 기대 $exp 실제 $got  $label"; }
echo "== 빌드 (mvn package, 테스트 생략)"
mvn -B -q -f /src/pom.xml -Dbuild.dir=/tmp/t -DskipTests clean package > /tmp/mvn.log 2>&1 || { grep -E "ERROR" /tmp/mvn.log | head -20; exit 1; }
W=/tmp/t/ltis-tas-wiki.war
jar tf $W > /tmp/war.txt
echo "     WAR 안: 화면 시작 파일 $(grep -c '^WEB-INF/classes/app/index.html$' /tmp/war.txt), WAR 루트 app/ $(grep -c '^app/' /tmp/war.txt), JSP $(grep -c '\.jsp$' /tmp/war.txt)"
rm -rf "$CATALINA_HOME"/webapps/*
cp "$W" "$CATALINA_HOME/webapps/ROOT.war"
V=$("$CATALINA_HOME/bin/version.sh" 2>/dev/null | grep 'Server number' | tr -s ' ')
echo "== 외장 Tomcat 시작 ($V)"
"$CATALINA_HOME/bin/catalina.sh" start > /dev/null 2>&1
for i in $(seq 1 90); do [ "$(curl -s -o /dev/null -w '%{http_code}' $B/actuator/health)" = 200 ] && break; sleep 2; done
chk 200 "$(curl -s -o /dev/null -w '%{http_code}' $B/actuator/health)" "헬스 /actuator/health"
echo "     기동 로그: $(grep -h -o 'Started TasWikiApplication in [0-9.]* seconds' "$CATALINA_HOME"/logs/catalina.out 2>/dev/null | head -1)"
A=$(curl -s $B/app/login | grep -o '/app/assets/[^"]*\.js' | head -1)
chk 200 "$(curl -s -o /dev/null -w '%{http_code}' $B/app/login)" "로그인 화면 /app/login (비로그인)"
chk 200 "$(curl -s -o /dev/null -w '%{http_code}' $B$A)" "화면 파일 $A (비로그인)"
echo "     화면 파일 캐시: $(curl -s -o /dev/null -D - $B$A | grep -i '^cache-control' | tr -d '\r')"
chk 302 "$(curl -s -o /dev/null -w '%{http_code}' $B/app/dashboard)" "다른 React 화면 (비로그인 → 로그인)"
chk 404 "$(curl -s -o /dev/null -w '%{http_code}' $B/app/assets/r049-none.js)" "없는 화면 파일 (비로그인, 오류 화면)"
# 로그인 (폼 + CSRF 필드)
rm -f $J; curl -s -c $J -b $J -o /dev/null $B/
T=$(awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' $J)
chk 302 "$(curl -s -c $J -b $J -o /dev/null -w '%{http_code}' -d "j_username=user@taswiki.local&j_password=taswiki1234&_csrf=$T" $B/user/login)" "로그인 POST /user/login"
echo "     로그인 뒤 이동: $(curl -s -c $J -b $J -o /dev/null -w '%{redirect_url}' $B/)"
chk 200 "$(curl -s -b $J -o /dev/null -w '%{http_code}' $B/app/dashboard)" "대시보드 화면 (로그인)"
chk 200 "$(curl -s -b $J -o /dev/null -w '%{http_code}' $B/api/me)" "내 정보 API /api/me"
chk 404 "$(curl -s -b $J -o /tmp/e.html -w '%{http_code}' $B/r049/no-such)" "없는 화면 주소 (HTML 오류 화면)"
echo "     제목: $(grep -o '<h1>[^<]*' /tmp/e.html | sed 's/<h1>//')"
chk 404 "$(curl -s -b $J -o /tmp/e.json -w '%{http_code}' $B/api/r049-no-such)" "없는 API 주소 (JSON)"
echo "     본문: $(cat /tmp/e.json)"
chk 403 "$(curl -s -b $J -o /tmp/e.html -w '%{http_code}' $B/app/admin)" "일반 회원의 관리자 화면 (403 오류 화면)"
T=$(awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' $J)
chk 403 "$(curl -s -b $J -o /dev/null -w '%{http_code}' -X POST $B/api/me/away)" "토큰 없는 POST (CSRF 403)"
chk 404 "$(curl -s -b $J -o /dev/null -w '%{http_code}' $B/WEB-INF/classes/app/index.html)" "WEB-INF 직접 열기 (Tomcat이 막음)"
chk 404 "$(curl -s -b $J -o /dev/null -w '%{http_code}' $B/resource/libs/jquery/jquery-1.7.2.js)" "옛 정적 파일 (48에서 지움)"
echo "     세션 쿠키 이동 주소의 jsessionid: $(curl -s -o /dev/null -w '%{redirect_url}' $B/app/dashboard | grep -c jsessionid)"
"$CATALINA_HOME/bin/catalina.sh" stop > /dev/null 2>&1
LOGS=$(cat "$CATALINA_HOME"/logs/catalina.out "$CATALINA_HOME"/logs/catalina.*.log 2>/dev/null)
echo "     오류 로그(ERROR·SEVERE): $(echo "$LOGS" | grep -c ' ERROR \|SEVERE')"
echo "$LOGS" | grep ' ERROR \|SEVERE' | cut -c1-200 | head -5
echo "합계 OK $ok, !! $bad"
INNER
