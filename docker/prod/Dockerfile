# 운영용 앱 이미지 (R-020·R-028, 2026-11-26 sdd 51-production-image)
# 사용자 결정: JRE 11 + 실행형 WAR(java -jar), 컨테이너 1개. WAR는 밖에서 빌드해 이 폴더에 둔 뒤 이미지를 만든다(build.sh).
# 이미지에는 시크릿·설정 값·업로드가 없다. 모두 환경 변수(.env)와 데이터 볼륨(/data)으로 넘긴다. 규칙: sdd/01_planning/06_iac/production-image.md
# 개발 이미지(docker/app, Tomcat + JDK + Maven, 실행할 때마다 소스 빌드)와는 다르다.
FROM eclipse-temurin:11.0.33_10-jre-jammy

# 루트가 아닌 사용자로 실행한다. 데이터 폴더(업로드·임시 파일·방문 기록)는 볼륨으로 붙인다
RUN groupadd --system --gid 10001 taswiki \
 && useradd --system --uid 10001 --gid taswiki --home-dir /app --shell /usr/sbin/nologin taswiki \
 && mkdir -p /app /data \
 && chown taswiki:taswiki /data

COPY --chown=taswiki:taswiki ltis-tas-wiki.war /app/app.war

ENV SPRING_PROFILES_ACTIVE=prod \
    TASWIKI_DATA_DIR=/data \
    TZ=Asia/Seoul \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"

USER taswiki
WORKDIR /app
VOLUME ["/data"]
EXPOSE 8080

# 기동(Flyway 포함)에 시간이 걸려 시작 대기를 길게 둔다
HEALTHCHECK --interval=30s --timeout=5s --start-period=120s --retries=3 \
  CMD curl -fs http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.war"]
