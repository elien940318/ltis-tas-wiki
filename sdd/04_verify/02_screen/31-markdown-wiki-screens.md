# 31. React 위키 화면 (8단계 2/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016, R-019 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/31-markdown-wiki-screens.md` |
| 구현 | `03_build/02_screen/31-markdown-wiki-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7. PC Node 26.13.1, Playwright MCP + Edge). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S4, F2, F3, F11·F12·F15, F16, F18, F19) 그대로. 권한 행렬·F19·브라우저는 시드 DB(`30`에서 만든 scratchpad `r016/seed.sql`, V3까지)에서 돌리고, 끝난 뒤 개발 DB를 `r016/orig.sql`(31 시작 전과 같은 상태)로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 화면(PC) | `C:\` 경로에서 `npx vitest run` | ❌ → ✅ 1차 `TypeError: Cannot read properties of undefined (reading 'addEventListener')`(Mantine Textarea autosize의 `document.fonts`, jsdom에 없음) → 준비 파일에 흉내. 2차 1건 실패(댓글의 "삭제" 버튼을 문서 동작의 삭제로 잘못 찾음 → 검사 범위를 "문서 동작"으로). 3차 `Test Files  5 passed (5)`·`Tests  25 passed (25)`. `tsc --noEmit` exit 0 |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ 자바 `Tests run: 72, Failures: 0, Errors: 0, Skipped: 0`(69 + `WikiCommentServiceTest` 3), 화면 `Test Files  5 passed (5)`·`Tests  25 passed (25)`, `BUILD SUCCESS` |
| B1 | 컨테이너 `mvn -DskipTests package` | ✅ (아래 "B1 메모") WAR에 `app/assets/index-*.js`·`WikiEditPage-*.js`·`mermaid-*.js`, WAR 54,636,536바이트 |
| 묶음 크기 | PC `vite build` | ✅ 작성 화면 지연 로딩 전 첫 화면 896KB(CodeMirror 포함) → 나눈 뒤 `index-*.js` 524KB, `WikiEditPage-*.js` 216.69kB, mermaid 본체·의존성은 별도 묶음(첫 화면 JS에 mermaid 코드 없음) |
| B2 | `docker compose restart app`(화면 빌드 포함) | ✅ `Started TasWikiApplication in 27.165 seconds`, health UP |
| B3 | `frontend/src`의 `dangerouslySetInnerHTML`, 새 코드의 `fetch(`(client.ts 밖), `getRealPath`, `src/test`의 `newForm` 참조 | ✅ `dangerouslySetInnerHTML`은 `markdown/MarkdownView.tsx` 1곳, `fetch(`은 `api/client.ts`와 테스트의 흉내뿐, `getRealPath` 0, `newForm` 참조 0. 바꾼 파일 줄바꿈 섞임 0 |
| F16 | `all.sh r016/seed.sql` | ❌ → ✅ 1차 `OK` 61, `!!` 1: "댓글 수정 API(다른 위키 경로)" stranger 기대 404 실제 403 — 경로의 위키(`$W`)도 비공개 공간이라 stranger는 위키 조회 권한에서 먼저 403(올바른 동작, 시험 기대값 잘못) → 그 위키를 볼 수 있는 viewer로 바꿈. 2차 `OK` 62(49 + 13), `!!` 0. `viewer 기대 404 실제 404 댓글 수정 API(다른 위키 경로, 볼 수 있는 위키)`, `owner 200 남의 댓글 수정 API(공간 개설자)`, `admin 200 잠금 API(등급 9) 잠금상태로 변경했습니다`, `editor 403 잠긴 문서 수정 API(등급 1)`. DB `댓글3=r016byowner 사용=Y`, `마크다운 위키3 … 리비전=2 본문=edited 보호=2`. 목록 실측 stranger 비공개 이름 없음(`/user/myspace`는 본인 가입 신청 공간, 이전과 같음) |
| F19 | `bash sdd/99_toolchain/markdown/api.sh`(시드 DB) | ❌ → ✅ 1차 `OK` 67, `!!` 1: 댓글 이름 기대 `사용자` 실제 `tester`(시드 DB의 user@ 닉네임. 기대값을 DB에서 읽게 고침). 2차 `OK` 68, `!!` 0. `옛 보기 주소 → React 보기(31) (302 http://localhost:8080/app/wikis/1)`, 옛 편집·새 문서 주소 302, `PDF용 JSP 보기는 그대로 (200)`, `조회 API는 조회수를 올리지 않음 (1)`, `조회수 API +1 (2)`, 댓글 원문 그대로·삭제 `r016 edited N`, 즐겨찾기 `added true` → `false` |
| F2·F3·S1·S4·F18 | 시드 DB에서 브라우저 `join` → `main` → `rest WIKI=1 NEWUSER=3` → `account NEWUSER=3` → `react` → `markdown` | ❌ → ✅ 1차: main "위키 작성: 첨부 업로드"·"저장" FAIL(옛 작성 화면 `/wiki/new/1`이 React로 이동 — 의도한 변경, 도구가 옛 화면을 쓰고 있었음), 그 결과 rest 4건 FAIL·콘솔 404 5건(위키가 없음). 도구를 고침(옛 형식 문서는 옛 저장 주소로 만들고 옛 편집기 수정 화면에서 첨부·저장). 2차: rest "리비전 되돌리기" FAIL(main이 한 번 더 고쳐 지금 리비전이 3인데 도구가 `2/1` 고정) → 지금 리비전을 API로 읽게 고침, "토큰이 바뀐 뒤" FAIL은 앞 실패의 여파. 3차(join~account): join 3·main 15·rest 10·account 6건 모두 "403 또는 토큰 없음 0", 콘솔 오류 0, FAIL 0(`위키 1 fileUpload: 200`, `wiki/edit: SUCCESS`, `지금 리비전 3`, `토큰 바뀜: true, 예전 화면의 AJAX: 200`). react 5·markdown 19건 "403 또는 토큰 없음 0", 콘솔 오류 0(2차 실행) |
| F19 화면 | 위 `markdown` 단계 | ✅ 10단계 모두 `OK`: `/wiki/new/1` → React 작성, 원문에 알림 `true`·mermaid `true`(툴바), 미리보기 `{"table":true,"alert":true,"task":true,"onerror":false,"script":false}` + Mermaid SVG, 저장 → `위키 2, Mermaid SVG 있음, 위험한 원문 실행 안 됨 true`, 댓글 쓰기·수정, 즐겨찾기, 옛 주소 2개 이동, 수정 → 리비전 2, `늦은 저장 409, 쓴 내용 남음 true`. GET 외 요청 19건 모두 CSRF 헤더 |
| 진단(MCP) | Playwright MCP + Edge로 로그인 → `/wiki/new/1` → 입력·Mermaid 버튼 → 미리보기 → 저장 → 보기 | 미리보기 `svg: true, alert: true, table: true, onerror: false`, 보기 `/app/wikis/23` Mermaid SVG, 콘솔 0. 자기 문서에 "관심인맥 추가"가 보이는 것을 찾아 고침. 진단용(R-048), 재실행 증거는 위 `markdown` 단계 |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0, `innodb_trx` 0. 앱 로그 `ERROR` 2건(`GliderwikiException: null`)은 권한 행렬 두 번의 `/common/download` 경로 조작 시험 시각(06:50:51, 06:52:48)과 같다. 기존 동작이고 이번 변경과 관계없다 |
| 되돌리기 | `r016/orig.sql` 복원 | ✅ 회원 3·위키 21 |

### B1 메모
첫 실행은 `mvn test`와 이어 붙인 명령이 10분 제한을 넘어 백그라운드로 끝났고 종료 코드 줄이 남지 않았다(WAR 목록과 크기는 그 실행 결과). 패키징만 다시 실행해 `mvn exit=0`을 확인했다.

### 시험 메모
- 이번 변경으로 옛 작성 화면(`wiki/form.jsp`의 새 문서 모드)에 들어갈 길이 없어졌다. 옛 편집기는 옛 형식 문서의 수정과 하위 글 작성에 남는다. 브라우저 도구도 그에 맞췄다.
- jsdom에서는 CodeMirror 입력을 흉내 내기 어려워 화면 테스트는 편집기를 글상자로 바꿔 시험했다. 실제 편집기 입력·툴바는 브라우저 도구 `markdown` 단계가 확인한다.

## 남은 위험
- 첨부·이미지 업로드가 마크다운 편집기에 없다(32). 그동안 마크다운 문서에는 이미지를 외부 주소로만 넣을 수 있다.
- 템플릿·HTML 저장·전체 화면·하위 글은 마크다운 문서에서 아직 안 된다(32). 리비전 기록은 옛 JSP 화면이라 마크다운 원문 비교가 옛 방식으로 보인다.
- mermaid 관련 묶음이 크다(가장 큰 것 1.4MB). 다이어그램이 있는 문서를 처음 열 때 받는다.
- 잠금 API는 잠그기만 한다(옛 화면과 같음).
- 배포하지 않음.
