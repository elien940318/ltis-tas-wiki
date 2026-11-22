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

## B2+. DB가 연결된 기동 (권장)
`docker-compose.yml`로 MySQL과 앱을 함께 띄운다. 자세한 내용은 `03_build/06_iac/02-local-mysql-container.md`를 참고한다.
```bash
docker compose --profile app down -v && docker compose --profile app up -d
until docker compose logs app 2>&1 | grep -q 'Server startup in'; do sleep 3; done
docker compose logs app 2>&1 | grep -E '\[glider\]|initialization completed|SEVERE'
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/     # 200
```

## DB 확인
```bash
q(){ docker compose exec -T mysql mysql -uroot -ppass glider -N -e "$1" 2>/dev/null; }
q "select count(*) from information_schema.tables where table_schema='glider'"   # 43
q "select hex(left(we_space_name,1)) from we_space"                                  # EAB8B0 (한글 정상)
```

## 시나리오 (로그인과 알림)
Git Bash 기준이다. 쿠키 파일은 임시 디렉터리에 둔다.
```bash
B=http://localhost:8080; A=/tmp/admin.jar; U=/tmp/user.jar
# F1 로그인: 302면 성공. 실패를 확인할 때는 -H 'Referer: http://localhost:8080/'를 붙여야 함 (없으면 500)
curl -s -c $A -b $A -o /dev/null -w '%{http_code}\n' -d 'j_username=admin@glider.local&j_password=glider1234' $B/user/login
curl -s -c $U -b $U -o /dev/null -w '%{http_code}\n' -d 'j_username=user@glider.local&j_password=glider1234'  $B/user/login

# F3 알림 발생 준비: 관리자가 쓴 검증용 위키 1건 (테스트 데이터, 시드에는 없음)
q "INSERT INTO we_wiki (we_space_idx, we_wiki_title, we_wiki_text, we_wiki_revision, we_wiki_status, we_wiki_agree, we_wiki_view_cnt, we_use_yn, we_ins_user, we_ins_date) VALUES (1,'알림 검증용 위키','본문',1,'S',0,0,'Y',1,NOW())"

# F3 테스트 사용자가 공감 (DWR plaincall). httpSessionId는 user 쿠키의 JSESSIONID
JS=$(awk '$6=="JSESSIONID"{print $7}' $U | tail -1)
printf 'callCount=1\nwindowName=\nc0-scriptName=WikiFunctionService\nc0-methodName=updateAgreeUserInsert\nc0-id=0\nc0-param0=string:1\nc0-param1=number:2\nbatchId=0\ninstanceId=0\npage=%%2Fwiki%%2F1\nscriptSessionId=\nhttpSessionId=%s\n' "$JS" > /tmp/dwr.txt
curl -s -b $U -H 'Content-Type: text/plain' --data-binary @/tmp/dwr.txt $B/dwr/call/plaincall/WikiFunctionService.updateAgreeUserInsert.dwr

# F5 수신자(관리자) 배지와 목록
q "select we_meta_idx, we_user_idx, we_target_user_idx, we_alarm_text from we_alarm_info"
curl -s -b $A $B/noti/newNotiCount            # 1
curl -s -b $A $B/user/alarm | grep -o 'tester[^<]*'
curl -s -b $A $B/noti/newNotiCount            # 0 (목록 조회 시 모두 읽음)
```
주의: 인맥 추가(`/user/addfriend`)는 알림 검증에 쓰지 않는다. 기존 버그(`WE_SPACE_IDX` NOT NULL) 때문에 알림이 저장되지 않는다. `01_planning/03_architecture/runtime-architecture.md`를 참고한다.

## 한계
- 화면 자동화 테스트(Playwright 등)는 없다. 화면은 HTML 응답 내용으로만 확인한다.
- 웹 인스톨러(F8)는 메일 발송이 성공해야 끝나서 로컬에서 완료할 수 없다.
