#!/usr/bin/env bash
# 로컬 개발·검증용 앱 실행 스크립트 (docker-compose.yml의 app 서비스가 실행함)
# /src(저장소, 읽기 전용 마운트)를 Maven으로 빌드해서 실행형 WAR(Spring Boot, 내장 Tomcat)를 포그라운드로 실행한다.
# 2026-11-24 5단계(R-015): 전에는 외장 Tomcat ROOT에 펼친 WAR를 복사하고 jdbc.properties의 호스트를 sed로 바꿨다.
# DB 접속은 환경 변수(DB_HOST 등, application.yml)로 정한다.
set -euo pipefail

SRC=/src
BUILD=/tmp/target            # 소스가 읽기 전용이라 빌드 출력은 컨테이너 안에 둔다 (pom.xml의 build.dir)
WAR="${BUILD}/ltis-tas-wiki.war"

MVN_ARGS=()
if [ "${TASWIKI_SKIP_FRONTEND:-false}" = "true" ]; then
  # React 화면 빌드를 건너뛴다(자바만 고칠 때 빠르게). /app 화면은 404가 된다 (2026-11-24 7단계, R-019)
  MVN_ARGS+=("-Dskip.frontend=true")
fi

echo "[taswiki] build (mvn clean package, 테스트 생략${MVN_ARGS[*]:+, 화면 빌드 생략})"
rc=0
# clean: 지운 소스의 .class가 이전 빌드 출력(${BUILD})에 남아 기동이 깨지지 않도록 매번 새로 빌드한다 (2026-11-23, R-033)
# React 화면(frontend/)도 함께 빌드한다(frontend-maven-plugin. Node·npm 캐시는 볼륨 m2-cache, R-019)
mvn -B -q -f "${SRC}/pom.xml" -Dbuild.dir="${BUILD}" -DskipTests "${MVN_ARGS[@]}" clean package > /tmp/mvn.log 2>&1 || rc=$?
if [ "${rc}" -ne 0 ]; then
  grep -E "ERROR|BUILD FAILURE" /tmp/mvn.log | head -40 || cat /tmp/mvn.log
  # 일부 클래스만 있는 상태로 앱을 띄우지 않는다. 위 에러를 고친 뒤 다시 실행한다.
  echo "[taswiki] BUILD FAILED (mvn exit ${rc}) - 앱을 시작하지 않습니다."
  exit 1
fi

JAVA_OPTS=()
if [ "${TASWIKI_DEBUG:-false}" = "true" ]; then
  # 원격 디버깅(JDWP). JDK 9+는 포트만 쓰면 localhost에만 바인딩되므로 *:포트로 모든 인터페이스에 연다.
  # 호스트 쪽 공개 범위는 docker-compose.yml에서 127.0.0.1로 제한한다.
  JAVA_OPTS+=("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=${DEBUG_ADDRESS:-*:8000}")
  echo "[taswiki] debug mode: JDWP listening on ${DEBUG_ADDRESS:-*:8000}"
fi

echo "[taswiki] start ${WAR} (DB ${DB_HOST:-127.0.0.1})"
exec java "${JAVA_OPTS[@]}" -jar "${WAR}"
