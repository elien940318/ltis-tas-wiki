# 검증 하네스 (현재 기준)

빌드 도구가 없고 로컬에 JDK가 없을 수 있다. 그래서 `tomcat:7-jdk8` Docker 이미지로 컴파일(B1)과 기동(B2)을 재현한다.
아래 명령은 저장소 루트에서 Git Bash로 실행한다. 저장소는 컨테이너에 읽기 전용으로 마운트된다.

## B1. 전체 컴파일
```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W)":/src:ro tomcat:7-jdk8 bash -c '
mkdir -p /tmp/out; find /src/src -name "*.java" > /tmp/files
javac -nowarn -encoding UTF-8 -source 1.6 -target 1.6 \
  -cp "/src/WebContent/WEB-INF/lib/*:/usr/local/tomcat/lib/*" -d /tmp/out @/tmp/files
echo "javac exit=$?"'
```
판정: `javac exit=0`이면 통과.

## B2. Tomcat 기동 (MySQL 없이 Spring 컨텍스트만 확인)
```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W)":/src:ro tomcat:7-jdk8 bash -c '
APP=/usr/local/tomcat/webapps/ROOT; rm -rf /usr/local/tomcat/webapps/*; mkdir -p $APP/WEB-INF/classes
cp -r /src/WebContent/. $APP/
find /src/src -name "*.java" > /tmp/files
javac -nowarn -encoding UTF-8 -source 1.6 -target 1.6 -cp "$APP/WEB-INF/lib/*:/usr/local/tomcat/lib/*" -d $APP/WEB-INF/classes @/tmp/files >/dev/null 2>&1
(cd /src/src && find . -type f ! -name "*.java" -exec cp --parents {} $APP/WEB-INF/classes/ \;)
/usr/local/tomcat/bin/catalina.sh start >/dev/null 2>&1
for i in $(seq 1 60); do grep -q "Server startup in" /usr/local/tomcat/logs/catalina.*.log 2>/dev/null && break; sleep 2; done; sleep 3
grep -hiE "initialization completed|BeanCreationException|Could not resolve placeholder|ClassNotFound|NoSuchBean|Error creating" /usr/local/tomcat/logs/catalina.out'
```
판정: `initialization completed`가 3줄(Root, `applicationContext`, `rest`) 나오고 오류 줄이 없으면 통과.

## 한계
- MySQL이 없어서 DB를 쓰는 화면과 기능은 확인할 수 없다. 이 부분은 MySQL 컨테이너를 추가하는 작업이 끝나면 하네스에 넣는다.
- 화면 자동화 테스트(Playwright 등)는 없다.
