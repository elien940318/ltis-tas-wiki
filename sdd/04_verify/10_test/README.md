# 검증 하네스 (현재 기준)

빌드는 Maven(`pom.xml`)으로 한다. 로컬에 JDK·Maven이 없어도 되도록 **앱 컨테이너 이미지**(`docker/app/Dockerfile`: Tomcat 7 + JDK 8 + Maven)로 실행한다.
저장소는 컨테이너의 `/src`에 읽기 전용으로 마운트되므로 빌드 출력은 `-Dbuild.dir=/tmp/target`으로 컨테이너 안에 둔다. Maven 로컬 저장소는 named volume `m2-cache`에 캐시된다.
아래 명령은 저장소 루트에서 실행한다. Git Bash, PowerShell, Mac·Linux 셸 모두 같다.
- Git Bash가 `/src/pom.xml`을 `C:/Program Files/Git/src/pom.xml`로 바꿔서 "POM file ... does not exist"가 나오면 먼저 `export MSYS_NO_PATHCONV=1`을 실행한다(2026-11-23 확인. PC의 Git Bash 설정에 따라 다르다).
이미지가 없거나 `docker/app/Dockerfile`을 바꿨다면 먼저 `docker compose --profile app build app`을 실행한다.

```bash
# 이후 명령에서 쓰는 줄임 (Git Bash·Mac·Linux)
mvnc(){ docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target "$@"; }
```

## B1. 전체 빌드 (컴파일 + WAR 패키징)
```bash
mvnc -q -DskipTests package; echo "mvn exit=$?"
```
판정: `mvn exit=0`이면 통과.

## B4. 단위 테스트 (`mvn test`)
`docker/app/run.sh`는 테스트를 생략하고 빌드한다(`-DskipTests`). 그래서 `src/test`가 깨져도 앱은 뜬다. **코드를 지우거나 시그니처를 바꾼 작업은 반드시 이 단계를 돌린다.** (참조 grep 범위에 `src/test`를 포함한다.)
```bash
mvnc test | grep -E "Tests run:|FAIL|BUILD"
```
판정 (2026-11-22, `09-test-cleanup` 기준선): `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`과 `BUILD SUCCESS`.
- 테스트 클래스 8개: `GliderwikiExceptionTest`(2), `GliderWikiFunctionsTest`(2), `SecretKeyPBECipherTest`(4), `RequestManagerTest`(1), `CommonServiceTest`(2), `SpaceServiceTest`(1), `WikiControllerTest`(3), `WikiServiceTest`(1). 모두 테스트 대상 클래스와 같은 패키지에 있다.
- **테스트가 하나라도 실패하면 빌드가 실패한다**(`BUILD FAILURE`, exit 1). 실패를 무시하는 설정은 없다.
- 테스트는 DB·네트워크 없이 돈다(Mockito, 순수 단위 테스트). `src/test`에 `main` 프로그램이나 `@Ignore`를 두지 않는다.

실패·오류가 하나라도 있거나 실행 수가 줄면 회귀다. 테스트를 추가하면 이 판정 숫자를 함께 갱신한다.
- 이력: Maven 도입 직후(`07-maven`)는 `Tests run: 30, Failures: 2, Skipped: 4`였다. 실패 2건(예제 `CalculatorTest`)과 Skipped 4건(동작하지 않는 Spring 컨텍스트 테스트)은 `09-test-cleanup`에서 테스트가 아닌 파일과 함께 지웠다.

## B2. 기동 (DB 연결)
`docker-compose.yml`로 MySQL과 앱을 함께 띄운다. 앱 컨테이너가 Maven으로 빌드한 펼친 웹앱(`/tmp/target/ltis-tas-wiki`)을 Tomcat ROOT로 복사해 실행한다. 자세한 내용은 `03_build/06_iac/02-local-mysql-container.md`, `03_build/03_architecture/07-maven.md`를 참고한다.
```bash
docker compose --profile app up -d          # DB를 새로 만들려면 먼저 docker compose --profile app down -v
until docker compose logs app 2>&1 | grep -qE 'Server startup in|BUILD FAILED'; do sleep 3; done
docker compose logs app 2>&1 | grep -E '\[taswiki\]|initialization completed|SEVERE'
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/     # 200
```
판정: `initialization completed`가 3줄(Root, `applicationContext`, `rest`) 나오고 `SEVERE`가 없으며 `/`가 200이면 통과.
- 앱 컨테이너는 기본으로 디버그 모드(JPDA 8000)로 뜬다. 빌드에 실패하면 `[taswiki] BUILD FAILED`를 출력하고 컨테이너가 종료된다.
- 코드를 바꾼 뒤에는 `docker compose restart app`. 로그에 이전 기동 기록이 남아 있으므로 `Server startup in`이 하나 더 늘었는지로 판단한다.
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
### 메일 설정·가입 인증·로그 (2026-11-23, `10-security-cleanup`)
```bash
q(){ docker compose exec -T mysql mysql -uroot -ppass glider -N -e "$1" 2>/dev/null; }
L0=$(docker compose logs app 2>&1 | wc -l)      # 이 시점 이후의 로그만 본다 (위 시나리오보다 먼저 실행)

# F7 메일 설정: 읽기 전용, 비밀번호·키 값이 HTML에 없음, 저장 경로는 404
curl -s -b $A $B/admin/mail | grep -ciE 'mailUserKey|mailUserPassword|mail/regist|<form'      # 0
curl -s -b $A -o /dev/null -w '%{http_code}\n' "$B/admin/mail/regist"                          # 404

# F9 가입 인증 링크: 틀린 코드는 N 그대로, 맞는 코드(앞자리 0 포함)는 Y
q "update we_user set we_user_auth='0123', we_user_auth_yn='N' where we_user_idx=2"
curl -s -o /dev/null $B/authUser/2-9999;  q "select we_user_auth_yn from we_user where we_user_idx=2"   # N
curl -s -o /dev/null $B/authUser/2-0123;  q "select we_user_auth_yn from we_user where we_user_idx=2"   # Y
q "update we_user set we_user_auth=NULL where we_user_idx=2"

# F5 비밀번호 변경과 원복 (isUpload가 없으면 NPE가 나는 기존 동작이 있어 화면처럼 0을 보낸다)
curl -s -b $U -d 'weUserIdx=2&weUserName=user&weUserNick=user&isUpload=0&userPassword=taswiki1234&weUserPwd=newpass5678' $B/user/updateUserProfile   # result "1"
curl -s -b $U -d 'weUserIdx=2&weUserName=user&weUserNick=user&isUpload=0&userPassword=newpass5678&weUserPwd=taswiki1234' $B/user/updateUserProfile   # result "1"

# F10 로그: SQL·조회 결과·비밀번호·키·인증 코드가 없어야 한다
docker compose logs app 2>&1 | tail -n +$((L0+1)) | grep -cE '\[###SQL|ResultSetCollectorPrinter|WE_USER_KEY|WE_USER_PWD|taswiki1234|newpass5678|0123'   # 0
```

알림 기능은 2026-11-22에 제거했다(`03-remove-notification`). `/user/alarm`, `/noti/newNotiCount`가 404이고 `we_alarm_info`에 행이 생기지 않는 것이 정상이다.

## 한계
- 화면 자동화 테스트(Playwright 등)는 없다. 화면은 HTML 응답 내용으로만 확인한다.
- 웹 인스톨러(F8)는 메일 발송이 성공해야 끝나서 로컬에서 완료할 수 없다.
