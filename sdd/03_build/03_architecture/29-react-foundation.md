# 29. React 프런트엔드 기반 (7단계) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `24-spring-boot`, `22-csrf`, `23-space-permission`, `28-ui-dev-mcp` |
| 계획 | `02_plan/03_architecture/29-react-foundation.md` |
| 검증 | `04_verify/03_architecture/29-react-foundation.md` |
| 날짜 | 2026-11-24 |
| 이후 변경 | `34-wiki-list-screens`(공통 레이아웃에 검색창과 내 위키·키워드·템플릿 메뉴), `35-space-view-screens`(공통 레이아웃에 공간 메뉴, 즐겨찾기의 공간 링크를 React 공간 메인으로), `39-dashboard-screen`(`/app` 첫 화면을 대시보드로, 헤더의 대시보드 링크를 React로), `40-my-info-screens`(`PASSWORD_CHANGE_PATH`를 `/app/my/password`로, 헤더 "내 정보"), `41-login-join-screens`(로그인·가입 React 화면, 보안 규칙에 `/app/login`·`/app/join`·`/app/assets/**` 비로그인 허용), `46-admin-system-screens`(React 헤더 주 메뉴를 메뉴 데이터 `/api/menus`로), `49-war-webapp-cleanup`(화면 빌드 결과를 WAR 루트 `/app/` 대신 클래스패스 `app/`로), `86-titles-local-tax-wiki`(탭 제목 "TAS Wiki" → "Wiki - LTIS", R-089) |

## 결과 요약
React 화면을 별도 서버 없이 Spring Boot 앱에 묶었다. `mvn package` 한 번에 `frontend/`(Vite)가 빌드되어 WAR의 `/app/`에 들어가고, 앱이 같은 주소·포트에서 내려 준다(CORS 없음, 세션·CSRF·보안 규칙 그대로). 첫 화면으로 "내 즐겨찾기"를 옮겼다(`/user/favorite` → `/app/favorites`). 조사에서 찾은 즐겨찾기 쿼리의 공간 권한 누락(R-043)을 고쳤다. 화면 개발은 PC의 Vite 개발 서버로 한다.

## A. 프런트엔드 `frontend/` (새)
| 파일 | 내용 |
|---|---|
| `package.json`, `package-lock.json` | 정확한 버전 고정(기준일 2026-11-10 이전 공개): react·react-dom 19.3.1, react-router 7.18.5, @tanstack/react-query 5.107.1, @mantine/core·hooks·notifications 9.8.0 / 개발: vite 8.3.7, @vitejs/plugin-react 6.3.0, typescript 5.9.3, postcss 8.5.32, postcss-preset-mantine 1.18.0, postcss-simple-vars 7.0.1, vitest 5.1.0, jsdom 31.0.0, @testing-library/react 16.3.3·dom 10.4.2·user-event 14.6.8, @types/react·react-dom 19.3.0. `engines.node` 26.13.x. 스크립트 `dev`·`build`(`tsc --noEmit && vite build`)·`typecheck`·`test` |
| `vite.config.ts` | `base: '/app/'`, 출력 `TASWIKI_FRONTEND_OUT_DIR`(Maven) 또는 `dist`, 개발 서버 5173(`strictPort`)에서 `^/(?!app(?:/\|$\|\?))`를 `TASWIKI_APP_URL`(기본 `http://localhost:8080`)로 프록시(Host 유지), Vitest(jsdom, setup) |
| `tsconfig.json`, `postcss.config.cjs`, `index.html` | strict, `src`만. Mantine 권장 PostCSS(중단점 변수). 제목 TAS Wiki |
| `src/main.tsx`, `src/App.tsx` | Mantine 스타일, `BrowserRouter basename="/app"`, `QueryClient`(4xx는 다시 시도 안 함, 창 포커스 때 다시 읽지 않음), `MantineProvider` + `Notifications`, 라우트: 레이아웃 아래 `/`→`/favorites`, `favorites`, `*`(404) |
| `src/api/client.ts` | `apiRequest`·`api.get/post/put/del`: 같은 출처 쿠키, GET 외 `X-XSRF-TOKEN`(쿠키 `XSRF-TOKEN`), JSON 본문, `{data}` 반환, 오류는 `ApiError(status, code, message)`(네트워크 오류 `NETWORK_ERROR`, JSON 아님 `INTERNAL_ERROR`). 401 → `navigation.toLogin()`(앱이면 다시 열기, 개발 서버면 `/`), `PASSWORD_CHANGE_REQUIRED` → `/user/password`. `logout()`: `POST /logout`(CSRF) 뒤 `/` |
| `src/api/me.ts` | 타입 `Me`·`Favorites`, `useMe`(5분 캐시), `useFavorites`, `useDeleteFavorite`(성공하면 즐겨찾기 다시 읽기) |
| `src/layout/AppLayout.tsx` | Mantine `AppShell` 헤더: TAS Wiki·대시보드(JSP 링크), 내 즐겨찾기(라우터 링크), 관리자(등급 9일 때 `/admin/index`), 닉네임, 로그아웃 |
| `src/pages/FavoritesPage.tsx` | 공간·위키 구역(`section` + 제목), 제목은 `/space/{idx}`·`/wiki/{idx}` 링크, 추가일, 삭제 → 확인 모달 → DELETE → 알림. 빈 목록 문장은 JSP와 같음. 불러오는 중·오류(`QueryError`, 다시 시도) |
| `src/pages/NotFoundPage.tsx`, `src/components/QueryError.tsx` | 없는 주소 안내, 조회 실패 안내 |
| `src/test/setup.ts`, `src/api/client.test.ts`(8), `src/pages/FavoritesPage.test.tsx`(4) | jsdom에 없는 `matchMedia`·`ResizeObserver` 등. 테스트 내용은 검증 기록 |

## B. 서버
| 파일 | 내용 |
|---|---|
| `api/MeApiController.java`(새) | `GET /api/me` → `MeVo`, `GET /api/me/favorites` → `FavoritesVo`. 회원은 `@LoginUser` + `requireLogin` |
| `api/MeVo.java`, `api/FavoritesVo.java`(새) | camelCase 전용 VO. `MeVo`: 번호·아이디·닉네임·등급·관리자 여부·비밀번호 변경 필요(값 자체는 없음). `FavoritesVo`: `spaces[{spaceIdx,name,addedAt}]`, `wikis[{wikiIdx,spaceIdx,title,addedAt}]` |
| `sql/MemberManage.xml` | `getMyFavoriteSpaceList`·`getMyFavoriteWikiList`에 `<bind name="viewerIdx" value="_parameter"/>` + `SpaceManage.viewableSpace`(공간은 `b.we_space_idx`, 위키는 위키의 공간 `b.we_space_idx`) |
| `web/frontend/FrontendController.java`(새) | `GET /app`, `/app/**` → WAR 안 `/app/index.html`(`getResourceAsStream`, `text/html;charset=UTF-8`, `Cache-Control: no-cache`). 없으면 WARN 로그와 404 |
| `TasWikiWebConfig.java` | 빈 `frontendAssetResourceHandler`(`ServletContextResource` `/app/assets/`, `max-age=31536000, public`), 기존 `uploadResourceHandlerMapping`(순서 0)에 `/app/assets/**` 추가(파라미터 `ServletContext`) |
| `MyInfoController.java` | `GET /user/favorite` → `redirect:/app/favorites`(메뉴 `we_menu`가 이 주소). 쓰지 않게 된 `UserFavorService`·`WikiFavoriteVo` import·필드 삭제 |
| `views/user/myinfo/userFavorite.jsp` | 삭제 |
| `WEB-INF/decorators.xml` | 제외 `/app/*` |

## C. 빌드·개발 환경
| 파일 | 내용 |
|---|---|
| `pom.xml` | 속성 `frontend.node.version` v26.13.1, `frontend.work.dir`(`${build.dir}/frontend`), `frontend.dist.dir`(`${build.dir}/frontend-dist`), `skipTests` false, `frontend.skip`, `frontend.test.skip`(`${skipTests}`). `maven-resources-plugin` `copy-frontend`(initialize, `node_modules`·`dist` 제외). `frontend-maven-plugin` 1.15.1(설치 위치 `${build.dir}`): `install-node`·`npm-ci`(`--cache ${settings.localRepository}/../npm-cache`)·`npm-build`(generate-resources, `TASWIKI_FRONTEND_OUT_DIR`)·`npm-test`(test). `maven-war-plugin` `webResources` → `app`. 프로필 `skip-frontend`(`-Dskip.frontend=true`: 모두 건너뛰고 `webResources` 비움) |
| `docker/app/Dockerfile` | `libatomic1` 설치(Node 26) |
| `docker/app/run.sh`, `docker-compose.yml` | `TASWIKI_SKIP_FRONTEND=true`면 `-Dskip.frontend=true` |
| `.gitignore` | `frontend/node_modules/`, `frontend/dist/` |

## D. 도구
| 파일 | 내용 |
|---|---|
| `99_toolchain/browser/csrf-check.js`, README | 단계 `react`. README에 판정 예, 파일 없는 프로필 사진의 콘솔 오류, main의 가끔 나는 `ERR_ABORTED` |
| `99_toolchain/permission/all.sh`, `lists.sh`, README | stranger(5)의 비공개 공간·위키 즐겨찾기를 SQL로 넣고 목록 실측에 `/api/me/favorites` |

## 단위 테스트
| 대상 | 건수 | 내용 |
|---|---|---|
| `api/MeApiVoTest`(새) | 3 | 관리자·비밀번호 변경 필요 값, 즐겨찾기 필드, 빈 목록 |
| `web/frontend/FrontendControllerTest`(새) | 2 | 시작 파일(내용·형식·no-cache), 없으면 404 |
| 화면(Vitest) | 12 | `client.test.ts` 8, `FavoritesPage.test.tsx` 4 |

자바 51 → 56, 화면 0 → 12.

## 문서 (현재 기준)
`runtime-architecture.md`("프런트엔드" 절, 스택 표), `api-conventions.md`(새 API, camelCase 결정, React 클라이언트), `local-dev-environment.md`("React 화면" 절), `04_verify/10_test/README.md`(B1 메모, B4 기준선, "React 화면 확인" F18), `regression_verification.md`(F5 메모, F18), CLAUDE.md(스택, 실행, "꼭 지킬 것" React 규칙), README, `sdd/README.md`, 대장 R-019, 로드맵 진행 현황. 앞 작업 07·23·24의 02_plan·03_build 헤더에 `이후 변경`.
