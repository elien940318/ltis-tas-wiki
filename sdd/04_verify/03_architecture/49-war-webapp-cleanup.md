# 49. 실행형 WAR 유지와 webapp 의존 정리 (9단계 9-5, 3/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015, R-019 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/49-war-webapp-cleanup.md` |
| 구현 | `03_build/03_architecture/49-war-webapp-cleanup.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 이미지 Tomcat 9.0.124 + JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S4, F11·F12·F16, F13, F21~F33, 새 F34.
- 스키마 변경은 없다(V10 그대로).
- 권한 행렬·브라우저 도구는 시드 `seed46.sql`에서 했다. 끝나고 사용자 DB를 시험 전 백업(`backup49pre.sql`)으로 되돌렸다. 외장 Tomcat 확인은 개발 DB에 로그인 기록만 남긴다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 150, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  17 passed (17)`·`Tests  95 passed (95)`, `BUILD SUCCESS`(48과 같은 수. `FrontendControllerTest` 2건은 클래스 로더 방식으로 바뀜) |
| F34 | `bash sdd/99_toolchain/war/external-tomcat.sh` | ✅ `합계 OK 14, !! 0`. 판정 줄 원문은 아래에 적는다 |
| B3 | webapp·WAR 루트 참조 | ✅ `src/main/webapp` 없음. 코드에 `ServletContext.getResourceAsStream`·`ServletContextResource`·`webResources` 없음 |
| S4·B2 | `docker compose restart app`(내장 Tomcat, `java -jar`) | ✅ `/actuator/health` 200, `/app/login` 200, 화면 파일 200 |
| F11·F12·F16·F33·F32 | `bash sdd/99_toolchain/permission/all.sh seed46.sql` | ✅ `OK` 290, `!!` 0(48과 같다). `OK guest 기대 200 실제 200  화면 파일 /app/assets/index-8magCv7p.js`, `OK guest 기대 404 실제 404  비로그인의 없는 화면 파일 /app/assets/r048-none.js (HTML)` |
| F21~F31 | 시드에서 브라우저 도구 전 단계(48과 같은 순서) | ✅ 모두 FAIL 0, 17단계 모두 "403 또는 토큰 없음 0". `OK` 수는 48과 같다: join 8, main 8, rest 6, account 5, legacy 3, system 5, members 6, admin 8, wikidelete 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6(프로필 사진 올리기·보기 포함, `/resource/real` 리소스 핸들러) |
| 콘솔 오류 | 위 단계 | 48과 같은 세 건뿐이다(일부러 보내는 `POST /api/wikis/1/agree` 404, 시드의 프로필 사진 파일 없음 404, wikidelete가 확인하는 404) |
| F13 | 이번 기동 이후 앱 로그 | ✅ `트랜잭션 누수` 0. ERROR 7건은 48과 같이 권한 행렬이 일부러 보낸 요청 값 오류 1건·405 6건이다 |
| 되돌리기 | `backup49pre.sql` 복원 | ✅ `공간 3, 회원 3, V10` |

외장 Tomcat 확인(F34)의 판정 줄 원문:
- `WAR 안: 화면 시작 파일 1, WAR 루트 app/ 0, JSP 0`
- `== 외장 Tomcat 시작 (Server number: 9.0.124.0)`, `기동 로그: Started TasWikiApplication in 14.508 seconds`
- `OK 기대 200 실제 200  헬스 /actuator/health`
- `OK 기대 200 실제 200  로그인 화면 /app/login (비로그인)`
- `OK 기대 200 실제 200  화면 파일 /app/assets/index-8magCv7p.js (비로그인)`, `화면 파일 캐시: Cache-Control: max-age=31536000, public`
- `OK 기대 302 실제 302  다른 React 화면 (비로그인 → 로그인)`, `OK 기대 404 실제 404  없는 화면 파일 (비로그인, 오류 화면)`
- `OK 기대 302 실제 302  로그인 POST /user/login`, `로그인 뒤 이동: http://localhost:8080/app/dashboard`
- `OK 기대 200 실제 200  대시보드 화면 (로그인)`, `OK 기대 200 실제 200  내 정보 API /api/me`
- `OK 기대 404 실제 404  없는 화면 주소 (HTML 오류 화면)`, `제목: 페이지를 찾을 수 없습니다`
- `OK 기대 404 실제 404  없는 API 주소 (JSON)`, `본문: {"error":{"code":"NOT_FOUND","message":"주소가 바뀌었거나 지워졌습니다."}}`
- `OK 기대 403 실제 403  일반 회원의 관리자 화면 (403 오류 화면)`, `OK 기대 403 실제 403  토큰 없는 POST (CSRF 403)`
- `OK 기대 404 실제 404  WEB-INF 직접 열기 (Tomcat이 막음)`, `OK 기대 404 실제 404  옛 정적 파일 (48에서 지움)`
- `세션 쿠키 이동 주소의 jsessionid: 0`, `오류 로그(ERROR·SEVERE): 0`, `합계 OK 14, !! 0`

### 고친 것 (검증에서 찾음)
- 첫 외장 Tomcat 확인에서 `!! 기대 200 실제 500  화면 파일 …`, `!! 기대 404 실제 500  없는 화면 파일`이었다. 로그: `No adapter for handler [ResourceHttpRequestHandler [classpath [app/assets/]]]`.
  - 원인: 지운 `<resources mapping="/resource/**">` 태그가 `HttpRequestHandlerAdapter`를 몰래 등록하고 있었다. 외장 Tomcat만의 문제가 아니라 내장 Tomcat에서도 리소스 핸들러(화면 파일·업로드 파일)가 모두 깨지는 문제였다.
  - 고침: `applicationContext-servlet.xml`에 어댑터를 명시했다. 다시 실행해 14건 모두 OK, 내장 Tomcat의 권한 행렬·브라우저 도구도 통과했다.

## 남은 위험
- 외장 Tomcat에서는 내장 Tomcat 전용 `server.*` 설정이 적용되지 않는다(포트·커넥터는 Tomcat `server.xml`). 운영을 외장 Tomcat으로 할 때 따로 정한다.
- 외장 Tomcat 확인은 curl 수준이다. 화면 동작(브라우저 도구)은 내장 Tomcat에서만 돌렸다.
- 배포하지 않았다.
