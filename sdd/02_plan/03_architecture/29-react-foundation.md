# 29. React 프런트엔드 기반 (7단계) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 7단계 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-24) |
| 선행 작업 | `24-spring-boot`(실행형 WAR, `TasWikiWebConfig`), `22-csrf`(쿠키 토큰), `23-space-permission`(R-043), `28-ui-dev-mcp`(PC Node, MCP) |
| 작성일 | 2026-11-24 |
| 구현 기록 | `03_build/03_architecture/29-react-foundation.md` |
| 검증 기록 | `04_verify/03_architecture/29-react-foundation.md` |
| 이후 변경 | `34-wiki-list-screens`(공통 레이아웃에 검색창과 내 위키·키워드·템플릿 메뉴), `35-space-view-screens`(공통 레이아웃에 공간 메뉴, 즐겨찾기의 공간 링크를 React 공간 메인으로), `39-dashboard-screen`(`/app` 첫 화면을 대시보드로, 헤더의 대시보드 링크를 React로), `40-my-info-screens`(`PASSWORD_CHANGE_PATH`를 `/app/my/password`로, 헤더 "내 정보"), `41-login-join-screens`(로그인·가입 React 화면, 보안 규칙에 `/app/login`·`/app/join`·`/app/assets/**` 비로그인 허용), `46-admin-system-screens`(React 헤더 주 메뉴를 메뉴 데이터 `/api/menus`로), `49-war-webapp-cleanup`(화면 빌드 결과를 WAR 루트 `/app/` 대신 클래스패스 `app/`로), `86-titles-local-tax-wiki`(탭 제목 "TAS Wiki" → "Wiki - LTIS", R-089) |

## 사용자 결정 (7장 미결 사항, 모두 2026-11-24)
| 항목 | 결정 |
|---|---|
| 배포 | React를 별도 서버로 띄우지 않고 **Spring Boot 앱에 묶는다**(같은 출처, CORS 없음, 기존 세션·CSRF·보안 규칙 유지) |
| 빌드 | **Maven 플러그인**(`frontend-maven-plugin`)으로 `mvn package`에 포함 |
| 개발 | PC의 **Vite 개발 서버**(앱으로 프록시) |
| 순서 | 일반 사용자 화면 먼저, 관리자 화면은 그 뒤 |
| 라이브러리 | 서버 데이터 조회 **TanStack Query**, UI **Mantine**. 전역 상태 라이브러리는 두지 않음(필요해지면 정함) |

## 범위
### A. 프런트엔드 프로젝트 `frontend/`
- Vite 8 + React 19 + TypeScript + React Router 7(선언형 `BrowserRouter`, `basename="/app"`) + TanStack Query 5 + Mantine 9(+ notifications)
- 버전은 정확한 값으로 고정하고 `package-lock.json`을 커밋한다. 공개 후 2주 넘은 버전만 쓴다(기준일 2026-11-10). React Router 8·TypeScript 7은 공개됐지만 이번에는 7.x·5.x(문서·도구 호환이 확인된 쪽)
- 구성
  - `src/api/client.ts`: `fetch` 감싸기. 같은 출처 쿠키, GET 외에는 쿠키 `XSRF-TOKEN` → 헤더 `X-XSRF-TOKEN`, 응답 `{data}`·`{error:{code,message}}` 해석(`ApiError`). `401` → 다시 열어 서버가 로그인 화면으로 보내게(개발 서버에서는 `/`), `PASSWORD_CHANGE_REQUIRED` → `/user/password`
  - 공통 레이아웃 `AppLayout`(Mantine `AppShell`): 제목, 메뉴(대시보드·내 즐겨찾기, 관리자면 관리자 화면 — 모두 JSP 주소는 일반 링크), 닉네임, 로그아웃(`POST /logout`)
  - 오류 처리: 조회 실패 화면(`QueryError`), 변경 실패는 알림(`@mantine/notifications`), 없는 경로는 404 화면
  - 첫 화면 **내 즐겨찾기** `/app/favorites`: 공간·위키 목록, 제목은 기존 JSP 화면 링크, 삭제(확인 모달 → 기존 `DELETE /api/favorites/{SPACE|WIKI}/{idx}` → 목록 다시 조회)
- 테스트: Vitest(jsdom) — API 클라이언트(CSRF 헤더, 오류 해석, 401·비밀번호 변경 이동), 즐겨찾기 화면(목록·빈 목록·삭제 요청)

### B. 서버
- `GET /api/me`(로그인 회원 요약: 번호·아이디·닉네임·등급·비밀번호 변경 필요), `GET /api/me/favorites`(`{spaces:[…], wikis:[…]}`). **새 API는 camelCase 이름의 전용 VO**로 내보낸다(api-conventions의 "React 전환에서 정함" 결정). 날짜는 기존 쿼리의 문자열(`yyyy-MM-dd HH:mm:ss`) 그대로
- **즐겨찾기 조회 쿼리에 공간 권한 조각(`SpaceManage.viewableSpace`)을 넣는다**(조사에서 발견: 권한을 잃은 비공개 공간의 이름·위키 제목이 즐겨찾기 목록에 보인다. R-043 규칙 위반)
- React 화면 제공: 빌드 결과를 WAR의 `/app/`에 넣는다. `/app/assets/**`는 `TasWikiWebConfig`의 리소스 핸들러(해시 이름이라 오래 캐시), 그 밖의 `GET /app`·`/app/**`는 `index.html`을 돌려주는 컨트롤러(`getResourceAsStream`, 캐시 안 함). 빌드 결과가 없으면 안내 문장과 404
- 보안 규칙은 바꾸지 않는다(`/app/**`도 맨 끝 `/**` 로그인 필요, 저장된 요청으로 로그인 뒤 돌아옴). SiteMesh 제외에 `/app/*`
- `GET /user/favorite` → `/app/favorites`로 이동(DB 메뉴 주소 그대로). `userFavorite.jsp` 삭제
- 비밀번호 변경이 필요한 회원: 인터셉터가 `/app` 화면을 `/user/password`로 보내고, `/api/me/**`는 403 `PASSWORD_CHANGE_REQUIRED`(기존 동작 그대로)

### C. 빌드·개발 환경
- `pom.xml`: `maven-resources-plugin`으로 `frontend/`를 빌드 폴더에 복사(소스 마운트가 읽기 전용이라 `node_modules`를 거기 만들 수 없다) → `frontend-maven-plugin` 1.15.1: Node 26.13.1 설치(내려받은 파일은 Maven 로컬 저장소 = 볼륨 `m2-cache`에 캐시), `npm ci`(npm 캐시도 `m2-cache` 안), `npm run build`(출력 `${build.dir}/frontend-dist`), `test` 단계에서 `npm test`(`-DskipTests`면 건너뜀) → `maven-war-plugin` `webResources`로 `app/`에 넣음. `-Dskip.frontend=true`면 화면 빌드 전체를 건너뜀(자바만 고칠 때)
- `frontend/vite.config.ts`: `base: '/app/'`, 개발 서버는 `/app` 밖의 모든 요청을 `http://localhost:8080`으로 프록시(호스트 헤더 유지 → 로그인 뒤 이동 주소가 5173에 머묾)
- `.gitignore`: `frontend/node_modules/`, `frontend/dist/`

### D. 도구·문서
- `99_toolchain/browser`: 단계 `react`(로그인 → `/user/favorite` → `/app/favorites` → 삭제 → CSRF 헤더 포함·목록 갱신, 콘솔 오류 0)
- `99_toolchain/permission`: 권한 없는 회원(stranger)에게 비공개 공간·위키 즐겨찾기를 넣고 `lists.sh`에 `/api/me/favorites`
- `runtime-architecture.md`(프런트엔드 절), `api-conventions.md`(새 API, camelCase), `local-dev-environment.md`(개발 서버), `04_verify/10_test/README.md`(B4 기준선에 화면 테스트, F18), `regression_verification.md`(F18), CLAUDE.md, README, 로드맵·대장

## 제외
- 다른 화면 전환(9단계). "내 인맥"은 인맥 추가 레이어(jQuery 플러그인)·프로필 팝업에 묶여 있어 9단계에서
- 비밀번호 변경·로그인 화면의 React 전환(6단계 흐름 유지, 9단계)
- 기존 API의 snake_case·배열 응답 정리(그 API를 쓰는 화면을 옮길 때)
- 운영 이미지(10단계)

## 완료 기준
- `mvn package`(컨테이너) 한 번에 화면 빌드까지 들어가 WAR에 `app/index.html`·`app/assets/*`가 있다. `-Dskip.frontend=true`면 화면 빌드 없이 성공
- `mvn test`: 자바 51건 + 화면 테스트 모두 실패 0
- 로그인 상태에서 `/user/favorite` → `/app/favorites`가 열리고 목록·삭제가 된다(CSRF 헤더). 비로그인은 로그인 화면 → 로그인 뒤 `/app/favorites`로 돌아옴
- 권한 없는 회원의 `/api/me/favorites`에 비공개 공간 이름·위키 제목이 없다. 권한 행렬 OK 38 그대로
- Vite 개발 서버(5173)에서 같은 화면이 동작한다(로그인·API·CSRF)
- 기존 JSP 회귀(아래) 그대로, `build_index.py --check` 통과

## 체크리스트
- [x] 1. 서버: 즐겨찾기 권한 조각, `/api/me`·`/api/me/favorites`, `/app` 제공, `/user/favorite` 이동, SiteMesh 제외
- [x] 2. `frontend/` 프로젝트와 화면, 화면 테스트
- [x] 3. `pom.xml` 빌드 연동, `.gitignore`
- [x] 4. 도구(browser `react`, permission 즐겨찾기)
- [x] 5. 검증(아래 회귀 범위)
- [x] 6. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 빌드에 화면 빌드가 더해지고 컨트롤러·핸들러 매핑이 바뀜. B4 기준선에 화면 테스트 |
| B3 | `userFavorite.jsp`, 매퍼 시그니처(`getMyFavorite*`) 참조 |
| S1·S3·S4 | `decorators.xml`을 바꿈(기존 JSP 레이아웃이 그대로인지) |
| F1 | React 화면의 로그아웃 |
| F5 | `/user/favorite`이 React로 바뀜, 다른 내 정보 화면은 그대로 |
| F11·F12 | 새 API의 401·JSON, `/app/**` 로그인 필요 |
| F15 | React 화면의 CSRF(삭제) |
| F16 | 즐겨찾기 쿼리 권한 조각, 권한 행렬 |
| F17 | 비밀번호 변경 필요 회원의 `/app`·`/api/me` |
| D1 | 매퍼 파라미터 변경 |
| (새) F18 | React 화면: 빌드 포함, 로그인 이동, 목록·삭제, 개발 서버 |

## 위험
- 빌드 시간이 늘어난다(처음 Node·npm 패키지 내려받기, 이후 `npm ci` + 빌드). `m2-cache` 볼륨에 캐시하고, 자바만 고칠 때는 `-Dskip.frontend=true`
- 빌드할 때 nodejs.org·npm 레지스트리 접속이 필요하다(사내망에서 막히면 미러)
- `maven-war-plugin`이 없는 `webResources` 폴더를 어떻게 다루는지(건너뛸 때) 확인 필요

## 진행 메모 (구현 중 정한 것)
- 즐겨찾기 쿼리의 조회자는 `<bind name="viewerIdx" value="_parameter"/>`로 즐겨찾기 주인 번호를 쓴다(DAO 시그니처 그대로).
- `CacheControl.immutable()`은 Spring 6에만 있어 빼고 `max-age=31536000, public`만 쓴다.
- 앱 이미지(Ubuntu)에 Node 26이 쓰는 `libatomic.so.1`이 없어 `npm ci`가 종료 코드 127로 실패했다 → `docker/app/Dockerfile`에 `libatomic1`. 이미지를 다시 만들어야 하므로 `restart`가 아니라 `build` 뒤 `up -d`.
- `-Dskip.frontend=true`면 WAR 플러그인이 없는 `webResources` 폴더를 실패로 처리한다 → 건너뛰기 프로필에서 `webResources`를 비운다(`combine.self="override"`).
- 앱 컨테이너에 `TASWIKI_SKIP_FRONTEND`(compose, `run.sh` → `-Dskip.frontend=true`).
- Vitest 5는 setup 파일에서 `afterEach`를 등록할 수 없어 각 테스트 파일에서 `cleanup()`. Mantine 알림 저장소는 전역이라 테스트마다 `notifications.clean()`.
- Windows에서 소문자 드라이브 경로(`c:\…`)로 Vitest를 실행하면 모든 테스트가 실패한다 → 대문자 경로에서 실행(문서에 적음). 컨테이너의 `mvn test`는 해당 없음.
- 브라우저 도구 main 단계의 "인맥 추가"가 한 번 `ERR_ABORTED`(앞 스텝 뒤 자동 이동과 겹침), 다시 실행해 통과. README에 적음.
