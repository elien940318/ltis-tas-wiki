# 로컬 개발·검증용 앱 이미지 (운영용 아님. 운영 이미지는 로드맵 10단계)
# Tomcat 9 + JDK 11에 Maven을 더한다. 소스는 실행 시 /src로 마운트하고 run.sh가 빌드·배포한다.
# 설계: sdd/02_plan/03_architecture/07-maven.md, 21-spring5-java11.md (2026-11-23 Tomcat 7 + JDK 8에서 올림, R-015)
FROM tomcat:9.0-jdk11-temurin

COPY --from=maven:3.9.9-eclipse-temurin-11 /usr/share/maven /usr/share/maven
RUN ln -s /usr/share/maven/bin/mvn /usr/bin/mvn
ENV MAVEN_HOME=/usr/share/maven

# React 화면 빌드(frontend-maven-plugin이 내려받는 Node 26)가 libatomic을 쓴다. 베이스 이미지에는 없다 (2026-11-24 7단계, R-019)
RUN apt-get update \
 && apt-get install -y --no-install-recommends libatomic1 \
 && rm -rf /var/lib/apt/lists/*
