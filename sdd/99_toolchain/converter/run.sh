# 옛 위키 변환기 실행 (R-017, sdd 33-glider-converter). 로컬 개발 DB(compose의 mysql)에 쓴다.
# 사용(저장소 루트, Git Bash):
#   bash sdd/99_toolchain/converter/run.sh build                 # 빌드·테스트 → Maven 캐시 볼륨(m2-cache)에 설치
#   bash sdd/99_toolchain/converter/run.sh report [옵션]           # 시험 실행(DB를 바꾸지 않음)
#   bash sdd/99_toolchain/converter/run.sh convert|restore [옵션]  # 먼저 DB를 백업한다
# 옵션: --only=wiki,bak,template  --wiki=번호  --report=/tmp/파일(컨테이너 안 경로)
# 앱 컨테이너 이미지(JDK 11 + Maven)로 실행한다. 저장소는 읽기 전용(/src)이라 빌드 결과는 /tmp, 실행 jar는 m2-cache에 둔다.
export MSYS_NO_PATHCONV=1
JAR=/root/.m2/repository/com/ltis/ltis-tas-wiki-converter/0.1.0-SNAPSHOT/ltis-tas-wiki-converter-0.1.0-SNAPSHOT.jar
if [ "$1" = build ]; then
  docker compose --profile app run --rm --no-deps -T app mvn -B -q -f /src/converter/pom.xml -Dbuild.dir=/tmp/converter-target install
  echo "build exit=$?"
  exit
fi
# 개발 DB 비밀번호는 앱 기본값(application.yml의 DB_PASSWORD 기본 pass)과 같다
docker compose --profile app run --rm --no-deps -T -e DB_PASSWORD="${DB_PASSWORD:-pass}" app java -jar $JAR "$@"
