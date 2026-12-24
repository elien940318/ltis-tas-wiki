# 검증 하네스 (현재 기준)

빌드는 Maven(`pom.xml`)으로 한다. 로컬에 JDK·Maven이 없어도 되도록 **앱 컨테이너 이미지**(`docker/app/Dockerfile`: Tomcat 9 이미지 + JDK 11 + Maven. 5단계부터 외장 Tomcat은 쓰지 않고 `java -jar`로 실행)로 실행한다.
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
판정: `mvn exit=0`이면 통과. 2026-11-24(R-019)부터 React 화면 빌드가 들어 있어 로그에 `vite v8.3.7 building …`·`✓ built in`이 나오고, WAR에 `app/index.html`·`app/assets/*`가 들어간다(`jar tf … | grep ^app/`, 컨테이너에 `unzip`은 없다).

## B4. 단위 테스트 (`mvn test`)
`docker/app/run.sh`는 테스트를 생략하고 빌드한다(`-DskipTests`). 그래서 `src/test`가 깨져도 앱은 뜬다. **코드를 지우거나 시그니처를 바꾼 작업은 반드시 이 단계를 돌린다.** (참조 grep 범위에 `src/test`를 포함한다.)
```bash
mvnc test | grep -E "Tests run:|FAIL|BUILD"
```
- **PC에 `frontend/node_modules`가 있으면(화면 개발 서버용 `npm ci`) 화면 파일 복사(`copy-frontend`)가 그 폴더를 훑느라 수십 분 걸린다**(2026-12-15 88에서 40분 넘게 멈춘 것처럼 보임. 제외 설정이 있어도 Maven이 폴더를 탐색한다). 컨테이너 안에서만 빈 볼륨으로 가리면 몇 분이면 끝난다: `docker compose --profile app run --rm --no-deps -T -v /src/frontend/node_modules app mvn …`(B1도 같다). PC의 `node_modules`는 그대로다.
판정 (2026-12-24, `97-semu-menu-tree-tooltip-perf` 기준선): 자바 `Tests run: 195, Failures: 0, Errors: 0, Skipped: 0`, 화면(Vitest) `Test Files  24 passed (24)`·`Tests  173 passed (173)`, `BUILD SUCCESS`. (97 기준선: 자바 195, 화면 173 = 96의 171 + `DashboardPage.test.tsx` 툴팁 1·처음 펼침 깊이 1.) (96 기준선: 자바 195 = 92의 190 + 새 파일 `SemuMenuBIZTest` 5, 화면 171 = 167 + `DashboardPage.test.tsx` 메뉴별 위키 4.) (92 기준선: 자바 190 = 91의 189 + `LayeringRuleTest` 1(`계층마다_정한_폴더에_있다`). `PasswordServiceTest`의 아이디 가리기 1건은 `LoginBIZTest`로 옮겨 건수는 그대로. 옮긴 클래스의 테스트는 그 클래스의 새 패키지(`…/biz` 등)로 옮겼다.) (91 기준선: 자바 189 = 90의 188 + 새 파일 `MybatisConfigTest` 1(MyBatis 설정·매퍼 XML 읽기).) (90 기준선: 자바 188 = 89의 186 + `LayeringRuleTest` 2(서비스 규칙). 서비스 테스트 이름은 `XxxServiceTest` → `XxxBIZTest`로 바뀌고 건수는 그대로.) (89 기준선: 자바 186 = 88의 185 + `LayeringRuleTest`의 SQL 폴더 XML 검사 1(7건), 화면 167. 88 기준선: 자바 185 = 87의 179 + 새 파일 `LayeringRuleTest` 6(계층 이름 규칙, R-091), `DashboardBIZTest`(5, 88 전 `DashboardServiceTest`), `LayeringRuleTest`(6, 88)는 `DashboardBIZTest`(5)로 이름만 바뀜. 87 기준선: 화면 167 = 82의 165 + 새 파일 `layout/MarkdownGuide.test.tsx` 2. 82 기준선: 자바 179 = 81의 175 + 새 파일 `MyGroupServiceTest` 2·`MyGroupApiControllerTest` 2, 화면 165 = 81의 162 + `MyInfoPages.test.tsx` 내 그룹 3. 81 기준선: 자바 175 = 76의 172 + 새 파일 `MarkdownTemplateServiceTest` 3, 화면 162 = 159 + `ListPages.test.tsx` 템플릿 수정 3. 80은 사례만 고쳐 76과 같다. 76 기준선: 자바 172 = 75의 173 − 잠금 판정 1, 화면 159. 75 기준선: 자바 173, 화면 159. 70 기준선: 자바 170, 화면 23파일·157건 = 69의 154 + 새 파일 `layout/ColorScheme.test.tsx` 3. 69 기준선: 자바 170, 화면 22파일·154건 = 68의 145 + 새 파일 `markdown/highlight.test.ts` 7 + `MarkdownView.test.tsx` 복사 1 + `exportHtml.test.ts` 코드 블록 1. 68 기준선: 자바 170, 화면 21파일·145건 = 66의 137 + 새 파일 `markdown/tablePaste.test.ts` 8. 67은 쿼리만 바꿔 66과 같다. 66 기준선: 자바 170 = 65의 167 + `WikiMoveServiceTest` 그룹 관리자 3, 화면 20파일·137건. 65 기준선: 자바 167 = 64의 154 + 새 파일 `WikiMoveServiceTest` 13, 화면 20파일·137건 = 64의 136 + `WikiPages.test.tsx` 이동 1. 64 기준선: 자바 154, 화면 20파일·136건 = 63의 125 + 새 파일 `markdown/wikiDraft.test.ts` 4 + `markdownCommands.test.ts` 접기 1 + `MarkdownView.test.tsx` 이미지 크게 보기 2 + `WikiPages.test.tsx` 임시 저장 3·태그 자동완성 1), `BUILD SUCCESS`. 앱 재빌드(화면 빌드)와 동시에 돌리면 `WikiPages.test.tsx`가 시간 초과로 실패할 수 있어 앱이 기동을 마친 뒤 돌린다(64에서 겪음). (63 기준선: 자바 154, 화면 19파일·125건. 60 기준선: 자바 154, 화면 18파일·112건. 59 기준선: 자바 154, 화면 18파일·111건. 58 기준선: 자바 154, 화면 18파일·109건. 57 기준선: 자바 154, 화면 18파일·108건. 56 기준선: 자바 154, 화면 18파일·104건. 51 기준선: 자바 153, 화면 17파일·95건. 47 기준선: 자바 151, 화면 17파일·95건. 46 기준선: 자바 153, 화면 17파일·94건. 45 기준선: 자바 145, 화면 16파일·89건. 43 기준선: 자바 139, 화면 15파일·86건. 42 기준선: 자바 136, 화면 15파일·85건. 41 기준선: 자바 131, 화면 14파일·79건. 40 기준선: 자바 125, 화면 13파일·74건. 39 기준선: 자바 117, 화면 12파일·69건. 38 기준선: 자바 112, 화면 11파일·66건. 37 기준선: 자바 107, 화면 10파일·59건. 36 기준선: 자바 106, 화면 10파일·59건. 35 기준선: 자바 97, 화면 9파일·54건. 34 기준선: 자바 83, 화면 8파일·46건)
- 테스트 클래스(2026-12-24 96, 44개: 새 `SemuMenuBIZTest`(5). 2026-12-16 92, 43개. 92에서 패키지만 옮긴 것은 이름 그대로, 새 `LoginBIZTest`(1)): `V2__bcrypt_passwordsTest`(4), `LayeringRuleTest`(10), `MybatisConfigTest`(1), `TransactionUtilTest`(3), `MetanetExceptionTest`(2), `MetanetHandlerExceptionResolverTest`(4), `TransactionLeakGuardFilterTest`(3), `ErrorPageControllerTest`(4), `MarkdownRendererTest`(10), `MarkdownTemplateBIZTest`(3), `WikiCommentBIZTest`(2), `MarkdownFileBIZTest`(7), `WikiDraftTest`(3), `WikiDeleteBIZTest`(3), `CommonBIZTest`(2), `LegacyWikiRedirectTest`(2), `WikiMoveBIZTest`(16), `WikiListBIZTest`(4), `ProdConfigCheckTest`(3), `PasswordChangeRequiredInterceptorTest`(7), `RememberMeKeyTest`(2), `SpaceViewBIZTest`(8), `WikiTreeTest`(6), `SpaceBoardTest`(5), `SpaceSettingsTest`(8), `SpacePermissionServiceTest`(10), `PasswordServiceTest`(4), `LoginBIZTest`(1), `AccountBIZTest`(6), `DevLoginAccountsTest`(3), `FrontendControllerTest`(2), `DashboardBIZTest`(5), `UserActionBIZTest`(2), `MyInfoBIZTest`(7), `MyGroupBIZTest`(2), `RequestManagerTest`(1), `AdminMemberBIZTest`(6), `AdminContentBIZTest`(5), `AccessControlBIZTest`(3), `MenuManageBIZTest`(5), `MyGroupApiControllerTest`(2), `MeApiVoTest`(3), `SpaceBoardApiControllerTest`(1), `SemuMenuBIZTest`(5).
- 화면 테스트 13개(`frontend/src`): `pages/MyInfoPages.test.tsx`(5: 프로필·탈퇴·비밀번호·공간 가입·인맥, 40), `pages/DashboardPage.test.tsx`(7: 첫 화면·상자·수·랭킹·키워드, 더 보기·접기, 별·인맥 추가, 39. 메뉴별 위키 트리 4: 자리·펼침·더블클릭 이동, 연결 없음 안내, 선택·저장 PUT·CSRF, 상자 접기 기억, 96), `pages/BoardPages.test.tsx`(7: 게시판 목록·403·보기·남의 글·댓글·삭제·쓰기·수정, 38), `pages/ListPages.test.tsx`(7: 내 위키·검색·키워드·템플릿, 34), `pages/SpacePages.test.tsx`(8: 공간 목록 탭·즐겨찾기, 메인 트리·페이지·버튼·가입 신청, 403 화면, 정보, 35), `pages/SpaceManagePages.test.tsx`(5: 공간 만들기·등급 안내·설정·로고·가입 관리, 36), `api/client.test.ts`(8: CSRF 헤더, 오류 해석, 401·비밀번호 변경 이동, 로그아웃), `pages/FavoritesPage.test.tsx`(4: 목록·링크, 빈 목록, 삭제 확인 → DELETE + CSRF → 다시 조회, 조회 실패 안내), `markdown/markdownCommands.test.ts`(7: 툴바 명령·첨부 문법), `markdown/MarkdownView.test.tsx`(2: 서버 html, Mermaid 블록 그림·오류 안내), `markdown/lineDiff.test.ts`(5: 리비전 줄 비교), `markdown/exportHtml.test.ts`(3: HTML 저장), `pages/WikiPages.test.tsx`(10: 보기·옛 형식 이동·수정 저장·409 안내·작성, 32에서 첨부·하위 글·템플릿·보기 링크·리비전 비교와 되돌리기. 편집기는 글상자로 바꿔 시험). `mvn test`의 `test` 단계에서 `npm test`로 돈다(`-DskipTests`·`-Dskip.frontend=true`면 건너뜀).
- **테스트가 하나라도 실패하면 빌드가 실패한다**(`BUILD FAILURE`, exit 1). 실패를 무시하는 설정은 없다.
- 테스트는 DB·네트워크 없이 돈다(Mockito, 순수 단위 테스트). `src/test`에 `main` 프로그램이나 `@Ignore`를 두지 않는다.

실패·오류가 하나라도 있거나 실행 수가 줄면 회귀다. 테스트를 추가하면 이 판정 숫자를 함께 갱신한다.
- 이력: 2026-11-22 `09-test-cleanup` 기준선은 16건(클래스 8개). 2026-11-23 R-040에서 6건, R-025에서 2건(`gf:js`) 추가, R-043에서 9건(공간 권한 판정), 2026-11-24 R-044에서 5건(화면 오류 응답) 추가, R-018·R-034에서 `SecretKeyPBECipherTest`(4)를 지우고 17건(V2 변환·비밀번호·변경 강제·자동 로그인 키) 추가, R-019에서 자바 5건(새 API VO·React 시작 파일)과 화면 테스트 12건 추가, 2026-11-25 R-016에서 13건(마크다운 렌더링·새니타이저·링크 목록, 저장 값 검사) 추가, 31에서 자바 3건(댓글 값·잠금 판정)과 화면 13건 추가, 32에서 자바 7건(첨부 이름·종류, 하위 글 자리, 템플릿)과 화면 14건 추가, 34에서 자바 4건(검색어·LIKE·옛 주소)과 화면 7건, 35에서 자바 14건(위키 트리·공간 보기)과 화면 8건, 36에서 `SpaceServiceTest`(1, 지운 옛 공간 저장)를 지우고 자바 10건(공간 설정·로고 검사·초대 수락 규칙·그룹 공개의 회원 권한)과 화면 5건, 37에서 자바 1건(디스크에 쓴 업로드 읽기, commons-io 버전), 38에서 자바 5건(게시글 입력 검사·쪽 계산·옛 주소·작성자 판정)과 화면 7건, 39에서 자바 5건(대시보드 구간·쪽·요약)과 화면 3건, 40에서 자바 8건(내 정보 7, 비밀번호 강제 변경 허용 목록 1)과 화면 5건 추가.
- 이력: Maven 도입 직후(`07-maven`)는 `Tests run: 30, Failures: 2, Skipped: 4`였다. 실패 2건(예제 `CalculatorTest`)과 Skipped 4건(동작하지 않는 Spring 컨텍스트 테스트)은 `09-test-cleanup`에서 테스트가 아닌 파일과 함께 지웠다.

## B2. 기동 (DB 연결)
`docker-compose.yml`로 MySQL과 앱을 함께 띄운다. 앱 컨테이너가 Maven으로 실행형 WAR(`/tmp/target/ltis-tas-wiki.war`, Spring Boot 2.7.18)를 빌드해 `java -jar`로 실행한다(2026-11-24 5단계. 그 전에는 펼친 웹앱을 외장 Tomcat ROOT로 복사했다). 자세한 내용은 `03_build/03_architecture/24-spring-boot.md`, `01_planning/06_iac/local-dev-environment.md`를 참고한다.
```bash
docker compose --profile app up -d          # DB를 새로 만들려면 먼저 docker compose --profile app down -v (업로드 볼륨도 지워짐)
until docker compose logs app 2>&1 | grep -qE 'Started TasWikiApplication|BUILD FAILED|APPLICATION FAILED'; do sleep 3; done
docker compose logs app 2>&1 | grep -E '\[taswiki\]|Started TasWikiApplication| ERROR '
curl -s http://localhost:8080/actuator/health                       # {"status":"UP"} (DB 포함, 비로그인)
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/     # 200
```
판정 (2026-11-24): `Started TasWikiApplication in N seconds`가 나오고 기동 중 `ERROR`가 없으며, `/actuator/health`가 `{"status":"UP"}`, `/`가 200이면 통과. `docker compose ps`의 app이 `healthy`가 된다. (4단계 외장 Tomcat 때는 `Root WebApplicationContext initialized`·`Server startup in`, Spring 3 때는 `initialization completed` 3줄이었다)
- 앱 컨테이너는 기본으로 디버그 모드(JDWP 8000)로 뜬다. 빌드에 실패하면 `[taswiki] BUILD FAILED`를 출력하고 컨테이너가 종료된다.
- 코드를 바꾼 뒤에는 `docker compose restart app`. 로그에 이전 기동 기록이 남아 있으므로 `Started TasWikiApplication`이 하나 더 늘었는지로 판단한다.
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
**CSRF (2026-11-23 R-026)**: GET·HEAD·OPTIONS·TRACE 외의 요청에는 토큰이 필요하다(없으면 403, `/api/**`는 `CSRF_INVALID`). 아래 `pc`는 쿠키 파일의 `XSRF-TOKEN`을 읽어 `X-XSRF-TOKEN` 헤더로 보내는 curl이다. 쿠키 파일에 토큰이 없으면 먼저 `/`를 GET으로 불러 받는다. 로그인하면 토큰이 바뀌므로 쿠키 파일을 계속 갱신한다(`-c`).
```bash
B=http://localhost:8080; A=/tmp/admin.jar; U=/tmp/user.jar; G=/tmp/guest.jar
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }   # pc <쿠키 파일> [curl 인자]
# F1 로그인: 302면 성공. 실패를 확인할 때는 -H 'Referer: http://localhost:8080/'를 붙여야 함 (없으면 500)
pc $A -o /dev/null -w '%{http_code}\n' -d 'j_username=admin@taswiki.local&j_password=taswiki1234' $B/user/login
pc $U -o /dev/null -w '%{http_code}\n' -d 'j_username=user@taswiki.local&j_password=taswiki1234'  $B/user/login

# F2 위키 등록(관리자) / 수정(테스트 사용자)
pc $A -d 'we_space_idx=1&we_wiki_title=test&we_wiki_text=body&we_wiki_markup=body&weTag=' $B/wiki/new        # "SUCCESS"
pc $U -d 'we_wiki_idx=1&we_space_idx=1&we_ins_user=1&we_wiki_title=test&we_wiki_text=edited&we_wiki_markup=edited&we_wiki_revision=1&weTag=' $B/wiki/edit

# F3 공감 (REST API, 2026-11-23 R-022에서 DWR 대체). 관리자가 쓴 위키에 테스트 사용자가 공감
pc $U -X POST $B/api/wikis/1/agree                                    # {"data":1} (공감 수. -1 이미 공감, -3 본인 글)

# F3 즐겨찾기 / 인맥 추가(R-026부터 POST), F4 공간 가입·초대
pc $U -d 'favoriteType=WIKI&spaceIdx=1&wikiIdx=1' $B/space/addFavorite      # 1
pc $A -d 'arrayCheckId=2' $B/user/addfriend                                 # SUCCESS (이미 인맥이면 ALREADY)
pc $U -d 'spaceIdx=1' $B/space/joinRequest                                  # 1
pc $A -d 'spaceIdx=1&arrUserIdx=2' $B/space/inviteRequest                   # "SUCCESS"

# F15 CSRF (R-026). 토큰이 없거나 틀리면 403, 붙이면 성공. GET으로 상태를 바꾸던 주소는 GET으로 실행되지 않는다
rm -f $G; curl -s -c $G -b $G -o /dev/null $B/; [ -n "$(tok $G)" ] && echo cookie   # cookie (첫 화면에서 XSRF-TOKEN 쿠키)
curl -s -b $G -o /dev/null -w '%{http_code}\n' -d 'j_username=admin@taswiki.local&j_password=taswiki1234' $B/user/login             # 403
curl -s -b $G -o /dev/null -w '%{http_code}\n' -d 'j_username=admin@taswiki.local&j_password=taswiki1234&_csrf=bad' $B/user/login   # 403
curl -s -b $U -X POST $B/api/wikis/1/agree                            # {"error":{"code":"CSRF_INVALID",...}} (403)
curl -s -b $U -o /dev/null -w '%{http_code}\n' -d 'spaceIdx=1' $B/space/addFavorite                    # 403
for p in "/user/addfriend?arrayCheckId=2" "/admin/group/adduser?checkGroupIdx=1&arrayCheckId=2" "/wiki/removeFile?chkType=0&weFileIdx=0" /template/delete/1 /wiki/replace/1/1/1 /logout; do curl -s -b $A -o /dev/null -w "%{http_code} $p\n" "$B$p"; done   # 실행 안 됨: /logout 404, /wiki/removeFile 400(/wiki/{번호} 매핑과 겹쳐 타입 오류), 나머지 405 (2026-11-24 R-044 전에는 오류 화면을 못 찾아 모두 404)
# 로그아웃은 POST만. remember-me 쿠키도 지운다 (이 단계는 시나리오 끝에서. 아래 명령은 관리자 쿠키 파일을 로그아웃시킨다)
# pc $A -o /dev/null -w '%{http_code} %{redirect_url}\n' -X POST $B/logout                       # 302 http://localhost:8080/

# 메뉴: '내 정보'(부모 12번) 하위 메뉴는 AJAX로 그려진다
curl -s -b $A "$B/menu/headerMenu?weMenuIdx=12&menuId=head_12&weUserIdx=1" | grep -o 'we_menu_url[^,]*'

# REST API (R-022). 규칙: sdd/01_planning/05_api/api-conventions.md
curl -s -w ' [%{http_code}]\n' $B/api/users                                   # 401 {"error":{"code":"UNAUTHORIZED",...}}
curl -s -b $U $B/api/users | grep -c 'pwd\|key'                               # 0 (회원 목록에 비밀번호·키 없음)
pc $U -X DELETE -w ' [%{http_code}]\n' "$B/api/wikis/1?revision=1"   # 403 (일반 사용자는 위키 삭제 불가)
pc $U -o /dev/null -w '%{http_code}\n' -H 'Content-Type: text/plain' -d x $B/dwr/call/plaincall/CommonService.getWeUserList.dwr   # 404 (DWR은 2026-11-23 삭제)

# F12 접근 제어 기본 거부 (R-036). 302는 로그인 화면으로
curl -s -o /dev/null -w '%{http_code}\n' $B/template/list                          # 302 (목록에 없는 경로는 로그인 필요)
curl -s -o /dev/null -w '%{http_code}\n' "$B/admin/group/adduser?arrayCheckId=2&checkGroupIdx=1"   # 302 (전에는 비로그인으로 실행됨)
pc $U -o /dev/null -w '%{http_code}\n' -d weUserIdx=2 $B/admin/user/approve   # 403 (전에는 500)
curl -s -o /dev/null -w '%{http_code}\n' $B/wiki/2                                # 302 (R-041: 비로그인은 공간·위키도 로그인 화면으로)
curl -s -o /dev/null -w '%{http_code}\n' $B/resource/glider/common/tas-api.js     # 200 (로그인 화면의 정적 파일만 비로그인 허용)
curl -s -o /dev/null -w '%{http_code}\n' $B/join                                  # 200 (로그인·가입·아이디 찾기는 비로그인 허용)

# 화면 오류 응답 (2026-11-24 R-044). 오류 안내 화면과 상태 코드, GET 외 요청은 레이아웃 없음, 화면에 스택 없음
curl -s -b $U -o /tmp/e.html -w '%{http_code}\n' $B/wiki/abc; grep -c '에러가 발생하였습니다' /tmp/e.html; grep -c 'Exception\|at com\.' /tmp/e.html   # 400, 1, 0
curl -s -b $U -o /dev/null -w '%{http_code}\n' $B/wiki/999999                    # 404 (자원이 존재하지 않습니다)
pc $U -o /tmp/e.html -w '%{http_code}\n' -d we_wiki_idx=abc $B/wiki/edit; grep -c 'GliderWiki.logout' /tmp/e.html   # 400, 0 (레이아웃 없음, 500 아님)

# F13 트랜잭션 누수 없음 (R-040). 실패하는 요청 뒤에도 열린 트랜잭션이 없어야 한다
for i in 1 2 3 4; do pc $U -o /dev/null -X POST $B/wiki/new; done
pc $U -H 'Content-Type: application/json' -d '{"password":"WRONG"}' $B/api/me/away   # 400 (2026-11-25 40: 옛 /user/updateUserProfile을 지워 탈퇴 API로)
docker compose exec -T mysql mysql -uroot -ppass -N -e "select count(*) from information_schema.innodb_trx"   # 0
docker compose logs app 2>&1 | grep -c '트랜잭션 누수'                         # 0

# F14 출력 이스케이프 (R-025). 개발 DB를 백업하고 표시용 값을 넣은 뒤 화면을 연다. 끝나면 백업으로 되돌린다
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction glider > backup.sql
docker compose exec -T mysql mysql -uroot -ppass glider -e "update we_wiki set we_wiki_title='t''\"<i>X03</i>' where we_wiki_idx=2"
for p in /dashboard /wiki/2 /wiki/pdf/2 /space/main/1; do curl -s -b $U $B$p | grep -cE '<i>X[0-9]+</i>'; done   # 모두 0
curl -s -b $U $B/wiki/2 | grep -o "htmlDownload([^)]*)"                       # 't'"<i>X03...'
docker compose exec -T mysql mysql -uroot -ppass glider < backup.sql
```
### 가입·승인, 메일 제거, 로그 (2026-11-23, `10-security-cleanup`, `11-remove-mail`)
```bash
q(){ docker compose exec -T mysql mysql -uroot -ppass glider -N -e "$1" 2>/dev/null; }
L0=$(docker compose logs app 2>&1 | wc -l)      # 이 시점 이후의 로그만 본다 (위 시나리오보다 먼저 실행)

# F7 메일 기능·정보관리(패치·확장 기능·라이선스)·업체 서버 REST 없음, 시스템관리는 접근 제어
for p in /admin/mail /admin/mail/sendtest /authUser/1-1234 /admin/patch /admin/extension /admin/license /service/patchService; do curl -s -b $A -o /dev/null -w "%{http_code} $p\n" $B$p; done   # 모두 404
curl -s -b $A -o /dev/null -w '%{http_code}\n' $B/admin/filter                                               # 200

# F9 가입 → 승인 대기 → 관리자 승인 → 로그인 (2026-11-26 41: 가입은 POST /api/account/join, 로그인 화면은 React /app/login)
JH='Content-Type: application/json'
pc $G -H "$JH" -d '{"userId":"newbie@taswiki.local","name":"newbie","nick":"newbie","password":"taswiki1234"}' $B/api/account/join   # 200 "가입했습니다…"
q "select we_user_idx, we_user_auth_yn from we_user where we_user_id='newbie@taswiki.local'"                 # N
pc $G -o /dev/null -w '%{http_code}\n' -H "$JH" -d '{"userId":"newbie@taswiki.local","name":"x","nick":"newbie2","password":"taswiki1234"}' $B/api/account/join   # 409 (승인 대기도 중복)
N=/tmp/n.jar; rm -f $N; pc $N -o /dev/null -w '%{redirect_url}\n' -d 'j_username=newbie@taswiki.local&j_password=taswiki1234' $B/user/login   # …/app/login?error=disabled (승인 대기 안내는 React 화면)
IDX=$(q "select we_user_idx from we_user where we_user_id='newbie@taswiki.local'")
pc $G -o /dev/null -w 'anon %{http_code}\n' -d "weUserIdx=$IDX" $B/admin/user/approve                     # 302 (로그인으로), 승인 안 됨
pc $A -d "weUserIdx=$IDX" $B/admin/user/approve                                                      # "result":"SUCCESS"
q "select we_group_idx, we_use_yn from we_group_user where we_user_idx=$IDX"                              # 1 Y (기본 그룹, R-038)
pc $A -d "weUserIdx=$IDX" $B/admin/user/approve                                                      # "result":"FAIL" (이미 승인)
rm -f $N; pc $N -o /dev/null -w '%{http_code}\n' -d 'j_username=newbie@taswiki.local&j_password=taswiki1234' $B/user/login   # 302
curl -s -b $N $B/api/me | grep -o "\"userIdx\":$IDX"                                                               # 로그인됨
# 정리
q "delete from we_group_user where we_user_idx=$IDX"; q "delete from we_profile where we_user_idx=$IDX"; q "delete from we_user where we_user_idx=$IDX"

# F5 비밀번호 변경과 원복 (2026-11-25 40: 내 정보 API. 옛 /user/updateUserProfile은 지움)
pc $U -H 'Content-Type: application/json' -d '{"currentPassword":"taswiki1234","newPassword":"newpass5678"}' $B/api/me/password   # 200
pc $U -H 'Content-Type: application/json' -d '{"currentPassword":"newpass5678","newPassword":"taswiki1234"}' $B/api/me/password   # 200

# F8 웹 인스톨러가 없어야 한다 (2026-11-23 R-023). 관리자로 모두 404 (비로그인은 R-036 이후 로그인 화면으로 302)
for p in /admin/install '/admin/install/dropTables?charType=utf8' '/admin/install/jdbcConnection?jdbc_url=x&jdbc_id=x&jdbc_pw=x'; do curl -s -b $A -o /dev/null -w "%{http_code} $p\n" "$B$p"; done
pc $A -o /dev/null -w 'installUpload %{http_code}\n' -X POST $B/admin/installUpload

# F10 로그: SQL·조회 결과·비밀번호·키가 없어야 한다 (아이디 중복 가입 실패도 한 번 일으켜 SQL 오류 로그를 확인)
pc $G -H 'Content-Type: application/json' -d '{"userId":"admin@taswiki.local","name":"x","nick":"zz","password":"taswiki1234"}' $B/api/account/join   # 409 (41부터 저장 전에 중복을 본다)
docker compose logs app 2>&1 | tail -n +$((L0+1)) | grep -cE '\[###SQL|ResultSetCollectorPrinter|WE_USER_KEY|WE_USER_PWD|we_user_pwd|INSERT INTO WE_USER|taswiki1234|newpass5678'   # 0
```

알림 기능은 2026-11-22에 제거했다(`03-remove-notification`). `/user/alarm`, `/noti/newNotiCount`가 404이고 `we_alarm_info`에 행이 생기지 않는 것이 정상이다.

## 브라우저 확인 (2026-11-23 R-026)
화면의 JS(폼 제출·AJAX·업로드)가 CSRF 토큰을 붙이는지는 curl로 확인할 수 없다. `sdd/99_toolchain/browser/`의 Playwright 스크립트(headless Chromium, Docker로 실행)로 확인한다. GET 외 요청을 모두 기록해서 403이나 토큰 없는 요청이 있으면 표시한다. 실행 방법은 그 폴더의 README.

## 한계
- 화면 자동화는 위 브라우저 확인 스크립트뿐이다(CI·회귀 자동 실행 없음, 개발 DB를 바꾸므로 백업 후 실행). 그 밖의 화면은 HTML 응답 내용으로 확인한다.
- 초기 관리자 자동 생성(F8)은 사용자가 없는 DB가 있어야 해서 위 시나리오에 넣지 않았다. 확인할 때는 아래 "초기 관리자 확인"을 따른다.
- curl에 쿠키·본문 파일 경로를 줄 때 `MSYS_NO_PATHCONV=1`을 켠 Git Bash에서는 `/tmp/...` 같은 경로를 curl(Windows 프로그램)이 읽지 못한다. 그때는 `cygpath -m`으로 바꾼 경로를 쓴다.

## 계정·비밀번호 확인 (F17, 2026-11-24 R-018·R-034)
위 시나리오의 `B`·`tok`·`pc`·`q`와 관리자 쿠키 `$A`를 쓴다. 개발 DB를 바꾸므로 먼저 백업하고 끝나면 되돌린다.
```bash
q "select count(*), sum(we_user_pwd like '{bcrypt}%') from we_user where we_user_auth_yn='Y'"                    # 같은 두 수 (모두 BCrypt)
q "select count(*) from information_schema.columns where table_schema='glider' and column_name='we_user_key'"     # 0
pc $G -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' -d '{"userId":"a b c","name":"k","nick":"abc","password":"kcgpass01"}' $B/api/account/join   # 400 (허용 문자 아님)
pc $G -H 'Content-Type: application/json' -d '{"userId":"meta_kcg_01","name":"k","nick":"kcg01","password":"kcgpass01"}' $B/api/account/join   # 200 (이메일이 아닌 아이디)
K=$(q "select we_user_idx from we_user where we_user_id='meta_kcg_01'"); pc $A -o /dev/null -d "weUserIdx=$K" $B/admin/user/approve
TMP=$(pc $A -d "weUserIdx=$K" $B/admin/user/resetPassword | grep -o '"tempPassword":"[^"]*"' | cut -d'"' -f4); echo ${#TMP}   # 12
M=/tmp/m.jar; rm -f $M; pc $M -o /dev/null -d "j_username=meta_kcg_01&j_password=$TMP" $B/user/login
curl -s -b $M -o /dev/null -w '%{http_code} %{redirect_url}\n' $B/dashboard                                     # 302 …/app/my/password (40)
pc $M -X POST $B/api/wikis/1/agree                                                                               # PASSWORD_CHANGE_REQUIRED (403)
pc $M --data-urlencode "currentPassword=$TMP" -d 'newPassword=newpass99' $B/user/password                         # "result":"SUCCESS"
curl -s -b $M -o /dev/null -w '%{http_code}\n' $B/dashboard                                                     # 200
# 자동 로그인: 옛 키·상수 비밀번호로 위조한 쿠키는 거부
EXP=$(( ($(date +%s) + 86400) * 1000 )); SIG=$(printf '%s' "admin@taswiki.local:$EXP:PASSWORD:gliderWikiUser" | md5sum | cut -d' ' -f1)
curl -s -o /dev/null -w '%{http_code}\n' -b "SPRING_SECURITY_REMEMBER_ME_COOKIE=$(printf '%s' "admin@taswiki.local:$EXP:$SIG" | base64 -w0 | tr -d '=')" $B/admin/index   # 302
```
판정: 위 기대값. 로그에 평문·임시 비밀번호·저장 값(`$2a$10`)이 없고 초기화 로그는 `비밀번호 초기화 : weUserIdx=…, 결과=true`만. 화면 JS는 `99_toolchain/browser/run.sh account`.
- 로그인 실패를 Referer 없이 curl로 보내면 `/user/null`로 이동한다(기존 실패 처리 동작).

## React 화면 확인 (F18, 2026-11-24 R-019)
앱이 화면 빌드를 포함해 떠 있어야 한다(`TASWIKI_SKIP_FRONTEND`가 아님). 즐겨찾기를 바꾸므로 개발 DB를 백업한 뒤 실행한다. 위 `tok`·`pc`를 쓴다.
```bash
G=/tmp/g; U=/tmp/u; rm -f $G $U
curl -s -c $G -b $G -o /dev/null -w '%{http_code} %{redirect_url}\n' $B/app/favorites      # 302 http://localhost:8080/
curl -s -b $G -w ' %{http_code}\n' $B/api/me                                               # UNAUTHORIZED 401
pc $G -o /dev/null -w '%{redirect_url}\n' -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login   # .../app/favorites (저장된 요청)
pc $U -o /dev/null -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}\n' $B/user/favorite             # 302 .../app/favorites
curl -s -b $U -D - -o /tmp/i.html $B/app/favorites | grep -i '^cache-control'                 # no-cache
grep -c 'id="root"' /tmp/i.html; grep -c 'name="Subject"' /tmp/i.html                         # 1, 0 (SiteMesh 레이아웃 없음)
JS=$(grep -o '/app/assets/[^"]*\.js' /tmp/i.html); curl -s -b $U -D - -o /dev/null $B$JS | grep -iE '^HTTP|^cache-control'   # 200, max-age=31536000
curl -s -b $U -o /dev/null -w '%{http_code}\n' $B/app/no/such                              # 200 (화면이 404 안내)
curl -s -b $U $B/api/me; curl -s -b $U $B/api/me/favorites                                    # camelCase, 비밀번호 값 없음
curl -s -b $U -X DELETE -w ' %{http_code}\n' $B/api/favorites/SPACE/1                         # CSRF_INVALID 403
pc $U -X DELETE -w ' %{http_code}\n' $B/api/favorites/SPACE/1                                  # {"data":…} 200
```
- 비밀번호 변경 필요 회원(`WE_USER_PWD_RESET_YN='Y'`로 바꾸고 다시 로그인): `/app/favorites` → 302 `/user/password`, `/api/me/favorites` → 403 `PASSWORD_CHANGE_REQUIRED`.
- 권한: `99_toolchain/permission/all.sh`의 목록 실측에서 `/api/me/favorites`가 `stranger[]`(권한 잃은 비공개 공간 즐겨찾기가 보이지 않음).
- 화면 동작: `bash sdd/99_toolchain/browser/run.sh react`(로그인 → `/user/favorite` → 삭제 → 화면 안 이동·404 → 로그아웃 → 비로그인 접근 → 로그인 뒤 복귀). 판정 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0.
- 개발 서버: PC에서 `npm run dev` 뒤 `http://localhost:5173/app/favorites`가 같은 데이터로 열리고 삭제가 된다(프록시, CSRF). 로그인 뒤 이동이 5173에 머문다.

## 마크다운 위키 확인 (F19, 2026-11-25 R-016)
앱이 떠 있어야 한다. 위키를 만들고 고치므로 개발 DB를 백업한 뒤 실행하고 끝나면 되돌린다. `MSYS_NO_PATHCONV=1`을 켜지 않는다.
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/markdown/api.sh | tee f19.txt
grep -c "^OK" f19.txt; grep "^!!" f19.txt          # 120, 없음 (30 기준 53, 31 기준 68, 32 기준 118)
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
판정(2026-11-25): `!!` 없음. 미리보기(표·알림 블록·Mermaid 코드 블록, script·onerror·javascript: 없음), 작성(형식 `MARKDOWN`, 원문 md5가 보낸 값과 같음, 제목·링크·각주·태그 파생 행), 조회(원문·html·태그, html에 위험 값 없음), 수정(리비전 2, `WE_WIKI_BAK`에 형식 `MARKDOWN`과 이전 원문, 이전 리비전 파생 행 `N`), 옛 리비전 409 `CONFLICT`, 비로그인 401, CSRF 없음 403, 빈 제목·`baseRevision` 없음·200,000자 초과 400, 없는 위키 404, 옛 편집기로 만든 문서 `GLIDER`(조회 API는 HTML을 내보내지 않음, 마크다운 API 수정 400, 옛 편집기 수정은 그대로). 31: 옛 보기·편집·새 문서 주소가 React 화면으로 302, PDF용 JSP 보기 200, 조회 API는 조회수 그대로·조회수 API +1, 댓글 쓰기(원문 그대로, 이름은 닉네임)·목록·수정·빈 댓글 400·삭제(사용 N), 즐겨찾기 추가·이미 있음. 32: 첨부(올린 사람만 열림 → 저장 뒤 조회 권한, 읽을 수 없는 이미지 400, 남의 임시 첨부 400, 원문 주소 그대로, `WE_WIKI_FILE`·임시 행, 이미지 `image/png`·`nosniff`·`sandbox`, HTML 첨부 `octet-stream`+`attachment`, 지운 첨부 404), 템플릿(형식 `MARKDOWN`, 옛 템플릿 화면에 없음), 하위 글(옛 주소 302, 글타래·순서·깊이), 리비전(목록·원문, 409, 되돌리기 md5, 옛 주소 302, 옛 되돌리기 무시).
- 권한: `99_toolchain/permission/all.sh`의 "마크다운 위키 API" 11줄(stranger·viewer 작성·수정 403, stranger 조회 403, editor 작성·수정 200·옛 리비전 409, 옛 편집기 열기 302·저장 FAIL)과 "위키 보기 화면 API" 13줄(31: 댓글 목록·쓰기 stranger 403, 남의 댓글 수정·삭제 viewer 403, 다른 위키 경로 404, 공간 개설자 수정 200, 즐겨찾기·조회수 stranger 403, 잠금 뒤 등급 1 수정 403), "첨부·하위 글·리비전·템플릿 API" 22줄(32: 남의 임시 첨부 열기 404·붙이기 400, 볼 수 없는 공간의 첨부·목록·리비전 403, 첨부 지우기 viewer 403·다른 위키 경로 404, 다른 공간 경로의 하위 글 400, 리비전 되돌리기 viewer 403, 남의 템플릿 지우기 403).
- 화면: `bash sdd/99_toolchain/browser/run.sh markdown`(31: 새 문서 주소 → React 작성, CodeMirror 입력·툴바, 미리보기 Mermaid SVG, 저장 뒤 보기에서 Mermaid SVG·원문 스크립트 실행 안 됨, 댓글, 즐겨찾기, 옛 주소 이동, 수정, 다른 탭 저장 뒤 409 안내. 32: 첨부 → 이미지 표시·첨부 목록, HTML 저장 파일의 SVG·data URI, 템플릿, 하위 글, 옛 리비전 주소 → 비교·되돌리기). 판정: 모든 줄 `OK`, "403 또는 토큰 없음 0", 콘솔 오류 0(일부러 낸 409는 도구가 뺀다).
- 렌더링 결과의 모양과 XSS 사례는 단위 테스트 `MarkdownRendererTest`(B4)가 고정한다.

## 옛 위키 변환기 확인 (F20, 2026-11-25 R-017)
변환기(`converter/`)는 앱과 따로 빌드하는 jar라 앱의 `mvn test`(B4)에 들어 있지 않다. 렌더러·새니타이저나 옛 저장 경로를 바꾸면 함께 돌린다. 앱이 V5까지 마이그레이션된 상태로 떠 있어야 하고, 개발 DB를 바꾸므로 백업 뒤 실행한다.
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/converter/run.sh build          # 단위 테스트 포함, build exit=0
bash sdd/99_toolchain/converter/check.sh | tee f20.txt
grep -c "^OK" f20.txt; grep "^!!" f20.txt
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
판정(2026-11-25): 단위 테스트 실패 0(`GliderToMarkdownTest` 13), `check.sh`의 `!!` 없음.
- **V5보다 앞의 백업을 V5 뒤에 되돌리지 않는다.** `mysqldump` 백업은 자기 안의 테이블만 지우고 다시 만들어서 `WE_GLIDER_BACKUP`이 남고, 다음 기동 때 V5가 "이미 있음"으로 실패한다(2026-11-25 겪음). 그렇게 됐으면 `DROP TABLE WE_GLIDER_BACKUP`과 `DELETE FROM flyway_schema_history WHERE version='5' AND success=0` 뒤 다시 띄운다.

## 위키 목록 화면 확인 (F21, 2026-11-25 R-019 9-1·R-049)
React 내 위키·검색·키워드·템플릿의 API, 옛 주소 이동, 지운 시험 주소, 원본 홍보 자료 삭제를 curl로 본다. 개발 DB(공간 1)에 위키·템플릿을 만들므로 백업 뒤 실행한다. 비공개 공간의 제목·태그가 새 API에 나오지 않는지는 F16(`permission/lists.sh`), 화면 동작은 브라우저 `lists` 단계.
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/wikilist/api.sh | tee f21.txt
grep -c "^OK" f21.txt; grep "^!!" f21.txt
bash sdd/99_toolchain/browser/run.sh lists
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
판정(2026-11-25, 34): `api.sh` `OK` 74·`!!` 없음, 브라우저 `lists` FAIL 0·"403 또는 토큰 없음 0"·콘솔 오류 0.

## 초기 관리자 확인 (F8)

개발 DB의 사용자를 잠시 지우고 확인한 뒤 되돌린다. 되돌리기가 번거로우면 끝난 뒤 `docker compose --profile app down -v`로 DB를 새로 만들어도 된다(시드 계정으로 돌아감).
```bash
S=<임시 폴더>   # Git Bash
docker compose exec -T mysql mysqldump -uroot -ppass --no-create-info --skip-extended-insert glider we_user we_profile > $S/users_backup.sql
docker compose exec -T mysql mysql -uroot -ppass glider -e "DELETE FROM we_profile; DELETE FROM we_user;"
# 1) 값 없이 기동 → 경고 로그 "사용자가 한 명도 없습니다"
docker compose restart app
docker compose logs app | grep "초기 관리자"
# 2) 값을 주고 컨테이너를 다시 만든다 → "관리자 계정 ...을(를) 만들었습니다", we_user 1번(등급 9, 승인됨)
TASWIKI_ADMIN_ID=boot-admin@taswiki.local TASWIKI_ADMIN_PASSWORD='Init Pass 2026' docker compose --profile app up -d app
# 그 계정으로 로그인(302 → /), /admin/index 200. 틀린 비밀번호는 login_error
# 3) 다시 시작해도 사용자가 있으면 아무 로그도 없다
docker compose restart app
# 로그에 비밀번호·키·암호문이 없는지 (F10)
# 되돌리기: 사용자를 지우고 백업을 넣은 뒤, 환경 변수 없이 컨테이너를 다시 만든다
docker compose exec -T mysql mysql -uroot -ppass glider -e "DELETE FROM we_profile; DELETE FROM we_user;"
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < $S/users_backup.sql
docker compose --profile app up -d app
```
