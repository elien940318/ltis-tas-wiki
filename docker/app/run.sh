#!/usr/bin/env bash
# 로컬 개발·검증용 앱 실행 스크립트 (docker-compose.yml의 app 서비스가 실행함)
# /src(저장소, 읽기 전용 마운트)를 Maven으로 빌드해서 Tomcat ROOT로 배포한 뒤 포그라운드로 실행한다.
set -euo pipefail

SRC=/src
APP=/usr/local/tomcat/webapps/ROOT
BUILD=/tmp/target            # 소스가 읽기 전용이라 빌드 출력은 컨테이너 안에 둔다 (pom.xml의 build.dir)
DB_HOST="${DB_HOST:-mysql}"

echo "[taswiki] build (mvn clean package, 테스트 생략)"
rc=0
# clean: 지운 소스의 .class가 이전 빌드 출력(${BUILD})에 남아 기동이 깨지지 않도록 매번 새로 빌드한다 (2026-11-23, R-033)
mvn -B -q -f "${SRC}/pom.xml" -Dbuild.dir="${BUILD}" -DskipTests clean package > /tmp/mvn.log 2>&1 || rc=$?
if [ "${rc}" -ne 0 ]; then
  grep -E "ERROR|BUILD FAILURE" /tmp/mvn.log | head -40 || cat /tmp/mvn.log
  # 일부 클래스만 있는 상태로 Tomcat을 띄우지 않는다. 위 에러를 고친 뒤 다시 실행한다.
  echo "[taswiki] BUILD FAILED (mvn exit ${rc}) - Tomcat을 시작하지 않습니다."
  exit 1
fi

echo "[taswiki] deploy to ${APP}"
rm -rf /usr/local/tomcat/webapps/*
mkdir -p "${APP}"
cp -r "${BUILD}/ltis-tas-wiki/." "${APP}/"

# 저장소의 jdbc.properties는 로컬 실행 기준(127.0.0.1)이라 컨테이너 안의 복사본에서만 호스트를 바꾼다.
JDBC="${APP}/WEB-INF/spring/properties/jdbc/jdbc.properties"
sed -i "s#jdbc:mysql://[^:/]*:3306#jdbc:mysql://${DB_HOST}:3306#" "${JDBC}"
echo "[taswiki] $(grep '^jdbc.url' "${JDBC}")"

if [ "${TASWIKI_DEBUG:-false}" = "true" ]; then
  # 원격 디버깅(JPDA). JDK 9+는 포트만 쓰면 localhost에만 바인딩되므로 *:포트로 모든 인터페이스에 연다.
  # 호스트 쪽 공개 범위는 docker-compose.yml에서 127.0.0.1로 제한한다.
  export JPDA_ADDRESS="${JPDA_ADDRESS:-*:8000}" JPDA_TRANSPORT=dt_socket JPDA_SUSPEND=n
  echo "[taswiki] debug mode: JPDA listening on ${JPDA_ADDRESS}"
  exec /usr/local/tomcat/bin/catalina.sh jpda run
fi
exec /usr/local/tomcat/bin/catalina.sh run
