# 로컬 개발·검증용 앱 이미지 (운영용 아님. 운영 이미지는 로드맵 10단계)
# Tomcat 7 + JDK 8에 Maven을 더한다. 소스는 실행 시 /src로 마운트하고 run.sh가 빌드·배포한다.
# 설계: sdd/02_plan/03_architecture/07-maven.md
FROM tomcat:7-jdk8

COPY --from=maven:3.9.9-eclipse-temurin-8 /usr/share/maven /usr/share/maven
RUN ln -s /usr/share/maven/bin/mvn /usr/bin/mvn
ENV MAVEN_HOME=/usr/share/maven
