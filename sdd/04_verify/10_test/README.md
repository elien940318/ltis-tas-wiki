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

## B4. 단위 테스트 (test/ 컴파일과 JUnit 실행)
`docker/app/run.sh`는 `src`만 컴파일하므로 `test/`가 깨져도 앱은 뜬다. **코드를 지우거나 시그니처를 바꾼 작업은 반드시 이 단계를 돌린다.** (`test/`는 `.gitignore`에 있지만 git이 추적하는 폴더다. 참조 grep에도 `test`를 포함한다.)
```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W)":/src:ro tomcat:7-jdk8 bash -c '
CP="/src/WebContent/WEB-INF/lib/*:/usr/local/tomcat/lib/*"; mkdir -p /tmp/main /tmp/test
find /src/src -name "*.java" > /tmp/m; javac -nowarn -encoding UTF-8 -source 1.6 -target 1.6 -cp "$CP" -d /tmp/main @/tmp/m >/dev/null 2>&1; echo "main javac=$?"
(cd /src/src && find . -type f ! -name "*.java" -exec cp --parents {} /tmp/main/ \;)
find /src/test -name "*.java" > /tmp/t; javac -nowarn -encoding UTF-8 -source 1.6 -target 1.6 -cp "$CP:/tmp/main" -d /tmp/test @/tmp/t > /tmp/tj.log 2>&1; echo "test javac=$? errors=$(grep -c error: /tmp/tj.log)"; grep -A2 error: /tmp/tj.log | head
(cd /src/test && find . -type f ! -name "*.java" -exec cp --parents {} /tmp/test/ \;)
classes=$(cd /tmp/test && find . -name "*Test.class" ! -name "*\$*" | sed "s#^\./##; s#\.class\$##; s#/#.#g" | sort | tr "\n" " ")
echo "test classes: $(echo $classes | wc -w)"
java -cp "$CP:/tmp/main:/tmp/test" org.junit.runner.JUnitCore $classes 2>&1 | grep -E "^Tests run|^OK \(|^[0-9]+\) "'
```
판정 (2026-11-22 기준선): `test javac=0 errors=0`, 테스트 클래스 23개, `Tests run: 30, Failures: 6`. 실패 6건은 원래부터 있던 것이다.
- `initializationError` 4건: `MailSendTest`, `PingTest`, `GliderTagParserTest`, `GliderTagParserMethodTest`. `@Test` 메서드가 없는 클래스다(`No runnable methods`).
- `CalculatorTest.sumTest`, `multiTest`: 예제 테스트의 assertion 실패

이 숫자보다 나빠지면(컴파일 오류, 클래스·실행 수 감소, 실패 증가) 회귀다.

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
- 앱 컨테이너는 기본으로 디버그 모드(JPDA 8000)로 뜬다. 컴파일에 실패하면 `[glider] COMPILE FAILED`를 출력하고 컨테이너가 종료된다(위 `until` 루프가 끝나지 않으면 `docker compose logs app`을 확인).
- VS Code에서는 작업 "TAS Wiki: 실행 (DB + 앱)"이 같은 일을 한다(`03_build/06_iac/04-vscode-run.md`).

## DB 확인
```bash
q(){ docker compose exec -T mysql mysql -uroot -ppass glider -N -e "$1" 2>/dev/null; }
q "select count(*) from information_schema.tables where table_schema='glider'"   # 43
q "select hex(left(we_space_name,1)) from we_space"                                  # EAB8B0 (한글 정상)
```

## 시나리오 (로그인과 사용자 간 기능)
Git Bash 기준이다. 쿠키 파일은 임시 디렉터리에 둔다.
**주의: curl 명령줄 인자로 한글을 보내면 Windows에서 CP949로 넘어가 저장 값이 깨진다.** 한글이 필요하면 UTF-8로 퍼센트 인코딩한 본문을 `--data-binary @file`로 보낸다.
```bash
B=http://localhost:8080; A=/tmp/admin.jar; U=/tmp/user.jar
# F1 로그인: 302면 성공. 실패를 확인할 때는 -H 'Referer: http://localhost:8080/'를 붙여야 함 (없으면 500)
curl -s -c $A -b $A -o /dev/null -w '%{http_code}\n' -d 'j_username=admin@taswiki.local&j_password=taswiki1234' $B/user/login
curl -s -c $U -b $U -o /dev/null -w '%{http_code}\n' -d 'j_username=user@taswiki.local&j_password=taswiki1234'  $B/user/login

# F2 위키 등록(관리자) / 수정(테스트 사용자)
curl -s -b $A -d 'we_space_idx=1&we_wiki_title=test&we_wiki_text=body&we_wiki_markup=body&weTag=' $B/wiki/new        # "SUCCESS"
curl -s -b $U -d 'we_wiki_idx=1&we_space_idx=1&we_ins_user=1&we_wiki_title=test&we_wiki_text=edited&we_wiki_markup=edited&we_wiki_revision=1&weTag=' $B/wiki/edit

# F3 공감 (DWR plaincall). httpSessionId는 user 쿠키의 JSESSIONID
JS=$(awk '$6=="JSESSIONID"{print $7}' $U | tail -1)
printf 'callCount=1\nwindowName=\nc0-scriptName=WikiFunctionService\nc0-methodName=updateAgreeUserInsert\nc0-id=0\nc0-param0=string:1\nc0-param1=number:2\nbatchId=0\ninstanceId=0\npage=%%2Fwiki%%2F1\nscriptSessionId=\nhttpSessionId=%s\n' "$JS" > /tmp/dwr.txt
curl -s -b $U -H 'Content-Type: text/plain' --data-binary @/tmp/dwr.txt $B/dwr/call/plaincall/WikiFunctionService.updateAgreeUserInsert.dwr   # handleCallback(...,1)

# F3 즐겨찾기 / 인맥 추가, F4 공간 가입·초대
curl -s -b $U -d 'favoriteType=WIKI&spaceIdx=1&wikiIdx=1' $B/space/addFavorite      # 1
curl -s -b $A "$B/user/addfriend?arrayCheckId=2"                                    # SUCCESS
curl -s -b $U -d 'spaceIdx=1' $B/space/joinRequest                                  # 1
curl -s -b $A -d 'spaceIdx=1&arrUserIdx=2' $B/space/inviteRequest                   # "SUCCESS"

# 메뉴: '내 정보'(부모 12번) 하위 메뉴는 AJAX로 그려진다
curl -s -b $A "$B/menu/headerMenu?weMenuIdx=12&menuId=head_12&weUserIdx=1" | grep -o 'we_menu_url[^,]*'
```
알림 기능은 2026-11-22에 제거했다(`03-remove-notification`). `/user/alarm`, `/noti/newNotiCount`가 404이고 `we_alarm_info`에 행이 생기지 않는 것이 정상이다.

## 한계
- 화면 자동화 테스트(Playwright 등)는 없다. 화면은 HTML 응답 내용으로만 확인한다.
- 웹 인스톨러(F8)는 메일 발송이 성공해야 끝나서 로컬에서 완료할 수 없다.
