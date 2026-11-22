#!/usr/bin/env bash
# 로컬 개발·검증용 앱 실행 스크립트 (docker-compose.yml의 app 서비스가 실행함)
# /src(저장소, 읽기 전용 마운트)를 컴파일해서 Tomcat ROOT로 배포한 뒤 포그라운드로 실행한다.
set -euo pipefail

SRC=/src
APP=/usr/local/tomcat/webapps/ROOT
DB_HOST="${DB_HOST:-mysql}"

echo "[glider] deploy to ${APP}"
rm -rf /usr/local/tomcat/webapps/*
mkdir -p "${APP}/WEB-INF/classes"
cp -r "${SRC}/WebContent/." "${APP}/"

echo "[glider] compile (javac -source 1.6 -target 1.6)"
find "${SRC}/src" -name "*.java" > /tmp/sources
javac -nowarn -encoding UTF-8 -source 1.6 -target 1.6 \
  -cp "${APP}/WEB-INF/lib/*:/usr/local/tomcat/lib/*" \
  -d "${APP}/WEB-INF/classes" @/tmp/sources 2>&1 | grep -vE "^Note:|bootstrap class path|^warning|^[0-9]+ warnings?$" || true
# src 아래의 비-Java 리소스(MyBatis 매퍼, 메시지, 보안 설정 XML)도 classpath로 복사
(cd "${SRC}/src" && find . -type f ! -name "*.java" -exec cp --parents {} "${APP}/WEB-INF/classes/" \;)

# 저장소의 jdbc.properties는 Eclipse 실행 기준(127.0.0.1)이라 컨테이너 안의 복사본에서만 호스트를 바꾼다.
JDBC="${APP}/WEB-INF/spring/properties/jdbc/jdbc.properties"
sed -i "s#jdbc:mysql://[^:/]*:3306#jdbc:mysql://${DB_HOST}:3306#" "${JDBC}"
echo "[glider] $(grep '^jdbc.url' "${JDBC}")"

exec /usr/local/tomcat/bin/catalina.sh run
