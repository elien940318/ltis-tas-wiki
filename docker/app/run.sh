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
rc=0
javac -nowarn -encoding UTF-8 -source 1.6 -target 1.6 \
  -cp "${APP}/WEB-INF/lib/*:/usr/local/tomcat/lib/*" \
  -d "${APP}/WEB-INF/classes" @/tmp/sources > /tmp/javac.log 2>&1 || rc=$?
grep -vE "^Note:|bootstrap class path|^warning|^[0-9]+ warnings?$" /tmp/javac.log || true
if [ "${rc}" -ne 0 ]; then
  # 일부 클래스만 있는 상태로 Tomcat을 띄우지 않는다. 위 에러를 고친 뒤 다시 실행한다.
  echo "[glider] COMPILE FAILED (javac exit ${rc}) - Tomcat을 시작하지 않습니다."
  exit 1
fi
# src 아래의 비-Java 리소스(MyBatis 매퍼, 메시지, 보안 설정 XML)도 classpath로 복사
(cd "${SRC}/src" && find . -type f ! -name "*.java" -exec cp --parents {} "${APP}/WEB-INF/classes/" \;)

# 저장소의 jdbc.properties는 Eclipse 실행 기준(127.0.0.1)이라 컨테이너 안의 복사본에서만 호스트를 바꾼다.
JDBC="${APP}/WEB-INF/spring/properties/jdbc/jdbc.properties"
sed -i "s#jdbc:mysql://[^:/]*:3306#jdbc:mysql://${DB_HOST}:3306#" "${JDBC}"
echo "[glider] $(grep '^jdbc.url' "${JDBC}")"

if [ "${GLIDER_DEBUG:-false}" = "true" ]; then
  # 원격 디버깅(JPDA). JDK 8에서는 포트만 쓰면 모든 인터페이스에 바인딩된다.
  # 호스트 쪽 공개 범위는 docker-compose.yml에서 127.0.0.1로 제한한다.
  export JPDA_ADDRESS="${JPDA_ADDRESS:-8000}" JPDA_TRANSPORT=dt_socket JPDA_SUSPEND=n
  echo "[glider] debug mode: JPDA listening on ${JPDA_ADDRESS}"
  exec /usr/local/tomcat/bin/catalina.sh jpda run
fi
exec /usr/local/tomcat/bin/catalina.sh run
