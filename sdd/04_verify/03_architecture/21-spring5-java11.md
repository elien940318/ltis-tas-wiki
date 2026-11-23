# 21. Java 11 + Spring 5.3 / Security 5.7 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015 (4단계 몫) |
| 계획 | `02_plan/03_architecture/21-spring5-java11.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 Tomcat 9.0 + JDK 11.0.33, MySQL 5.7). **배포하지 않음** |

## 방법
1. **변경 전 기준**(Spring 3.0.5, Tomcat 7에서 수집): 링크를 따라 GET 화면을 여는 크롤러로 관리자 70·사용자 62·비로그인 6개 화면의 상태 코드와 이동 주소, API 11개의 응답 본문, 로그인·로그아웃 흐름 11개(사용자·실패·저장된 요청·관리자 로그인과 로그아웃·자동 로그인·API 401·응답 헤더)를 저장했다.
2. 업그레이드 뒤 같은 방법으로 다시 수집해 비교했다.
3. 개발 DB를 백업하고 `04_verify/10_test/README.md`의 쓰기 시나리오(F2~F14)를 실행한 뒤 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| 환경 | 앱 컨테이너 `java -version` | ✅ 11.0.33 (Tomcat 9.0) |
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | ✅ BUILD SUCCESS, 24건 실패 0 |
| B2·S1 | `docker compose --profile app up -d app` | ✅ 기동 오류 없음, 기동 뒤 ERROR·WARN 0 |
| 화면 | 크롤링 138개 화면(관리자·사용자·비로그인)의 상태 코드·이동 주소 | ✅ 변경 전과 **모두 같음**(기존 400·404 화면 5개 포함). 처음에는 `/admin/index`가 404 → MyBatis 3.5의 Date 비교 예외를 고친 뒤 같음 |
| API | `/api/users`, `/api/groups`, `/api/spaces/1/authority/*`, `/api/admin/*` 등 11개 | ✅ 응답 본문 **바이트 단위로 같음**(Jackson 1 → 2) |
| F1·F12 | 로그인 흐름 11개 | ✅ 같음: 사용자 → `/dashboard`, 실패 → `/index?login_error=true`, 저장된 요청 → `/wiki/17`, 관리자 로그인 → `/admin/index`, 관리자 로그아웃 → `/admin/wikiadminlogin`, 자동 로그인 쿠키만으로 접근 200, 비로그인 API 401 |
| 헤더 | 응답 헤더 | 의도한 차이: `X-Frame-Options: SAMEORIGIN`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-cache, no-store, max-age=0, must-revalidate`(보호된 응답). 세션 쿠키 `HttpOnly`, 주소에 `;jsessionid=` 없음 |
| F2~F5 | 위키 저장·수정·보기, 공감, 즐겨찾기, 인맥 추가, 공간 가입 요청·초대, 비밀번호 변경·원복 | ✅ 모두 기대값. 인맥·가입은 이전 시험에서 남은 행을 잠시 지우고 확인(남아 있으면 "ALREADY"·"FAIL"이 정상) |
| F9 | 가입 → 승인 대기 → 관리자 승인(기본 그룹) → 로그인 | ✅. 처음에는 가입 실패 → 커넥터 `sendFractionalSeconds=false`로 고친 뒤 통과 |
| F6 | 파일 업로드(`/wiki/fileUpload`, commons-fileupload 1.5) | ✅ 업로드 성공, UTF-8 한글 파일 이름 그대로 |
| F7·F8 | 지운 경로(메일·인스톨러·패치) 404, 접근 제어 화면 200 | ✅ |
| F10 | 로그에 SQL·비밀번호·키 없음 | ✅ 0 |
| F12 | 비로그인 302, 사용자 → 관리자 403, 정적 파일 200, 업로드 파일 비로그인 302 | ✅ |
| F12 | JSP `sec:authorize access="… leastLevel(3)"` | ✅ 게시판 쓰기 버튼: 관리자(등급 9) 보임, 사용자(등급 1) 안 보임 |
| F13 | 실패하는 요청 뒤 `innodb_trx` 0, `트랜잭션 누수` 로그 0 | ✅ |
| F14 | JSP·EL 오류 | ✅ `JasperException`·`ELException` 0 |
| D | MyBatis·자체 ORM | ✅ 위 시나리오의 조회·저장·수정·삭제(가입 정리)가 정상 |
| 되돌리기 | 개발 DB를 시험 전 백업으로 복원 | ✅ 사용자 3명, 열린 트랜잭션 0 |
| 줄바꿈 | 바뀐 파일의 CR·LF 수 | ✅ 섞인 파일 없음 |
| 회귀 (사용자 발견) | 위키 새로 작성 → 저장 뒤 "확인" | ❌ → ✅. `POST /space/main/1` 500. 저장 뒤 이동하는 `$.form.get`이 POST 폼에 `_method=get`을 넣어 보냈고, Spring 3의 `HiddenHttpMethodFilter`는 GET으로 바꿨지만 5는 PUT·DELETE·PATCH만 바꾼다. GET만 받는 주소(공간 메인)가 405 → 오류 화면의 메뉴 `c:import`가 POST로 불려 500. `$.form.get`을 `location.href` 이동으로 바꿨다(위키 작성·수정·하위 위키·템플릿 저장 뒤 5곳). 확인: `GET /space/main/1` 200, headless Chrome에서 `$.form.get`이 폼 없이 이동. 크롤러(GET)와 시나리오(저장 JSON 응답)가 이 이동 단계를 확인하지 않아 놓쳤다 |

## 남은 위험
- **CSRF가 꺼져 있다**(Security 5 기본값을 끔). 바로 다음 작업 R-026에서 켠다. 그 전까지는 Spring 3 때와 같은 상태다.
- 브라우저 캐시에 예전 `wiki.js`가 남아 있으면 같은 오류가 다시 보인다. 강력 새로고침(Ctrl+F5)이 필요하다(정적 파일에 버전 쿼리가 없음).
- 크롤러는 링크로 닿는 GET 화면과 시나리오의 POST만 확인했다. 버튼으로만 부르는 AJAX(POST)는 R-026에서 토큰을 넣으며 화면별로 다시 확인한다.
- 브라우저로 직접 눌러 보지 않았다. 확인할 것: 로그인·자동 로그인·로그아웃, 위키 작성(파일·이미지 업로드), 관리자 엑셀 일괄 등록, 첨부 내려받기(iframe), 공간 설정.
- 보호된 응답에 `Cache-Control: no-store`가 붙어 업로드 이미지(`/resource/real`)도 브라우저가 캐시하지 않는다(성능만 영향).
- log4j 1.2.15, commons-dbcp 1.4, 커넥터 5.1은 그대로다(5단계: logback, Hikari, 커넥터 8).
- Tomcat 9의 엄격한 JSP 따옴표 처리·쿠키 규칙(RFC 6265)에 걸리는 화면은 크롤링 범위에서는 없었다.
