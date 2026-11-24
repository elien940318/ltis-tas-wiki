# 32. 마크다운 위키 첨부·템플릿·내보내기·하위 글·리비전 (8단계 3/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016, R-019 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/32-markdown-wiki-extras.md` |
| 구현 | `03_build/02_screen/32-markdown-wiki-extras.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7. PC Node 26.13.1). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S4, F2, F3, F11·F12·F15, F16, F18, F19) 그대로. 시험 전에 개발 DB를 scratchpad `r032/orig.sql`(V3, 회원 3·위키 21)로 백업했다. 30의 시드 DB(`r016/seed.sql`, V3)를 넣고 앱을 다시 띄워 Flyway가 V4를 적용한 상태를 `r032/seed.sql`로 떠서 권한 행렬·F19·브라우저에 썼다. 끝난 뒤 `r032/orig.sql`을 되돌리고 앱을 다시 띄워 개발 DB에도 V4를 적용했다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 화면(PC) | `C:\` 경로에서 `npx vitest run`, `tsc --noEmit` | ❌ → ✅ 1차 `PARSE_ERROR Unterminated string`(시험 파일을 perl로 고치다 `\n`이 실제 줄바꿈이 됨 → Edit으로 고침). 2차 `Test Files  7 passed (7)`·`Tests  39 passed (39)`, tsc exit 0(1차 `TS6133 'c' is declared but its value is never read` — heredoc이 `\${c}`로 바꿈, 고침) |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 79, Failures: 0, Errors: 0, Skipped: 0`(72 + `MarkdownFileServiceTest` 7), 화면 `Test Files  7 passed (7)`·`Tests  39 passed (39)`, `BUILD SUCCESS`, `mvn exit=0` |
| B1·B2 | `docker compose restart app`(`mvn clean package` + 기동) | ✅ `Migrating schema \`glider\` to version "4 - template format"`, `Successfully applied 1 migration … now at version v4`, `Started TasWikiApplication in 24.057 seconds`, health `{"status":"UP"}`. 아래 수정 뒤 두 번 더 다시 띄움(22.8초) |
| 묶음 크기 | PC `vite build` | ✅ `index-*.js` 532.03kB(31: 524KB), `WikiEditPage-*.js` 222.60kB, `WikiRevisionsPage-*.js` 18.81kB |
| B3 | `dangerouslySetInnerHTML`, `fetch(`, `getRealPath`, 지운 옛 하위 글 화면 참조 | ✅ `dangerouslySetInnerHTML`은 `markdown/MarkdownView.tsx` 1곳. `fetch(`는 `client.ts`와 테스트뿐(HTML 저장의 이미지 받기는 `exportHtml.ts`의 `fetcher` 인자, 아래 메모). 새·바꾼 자바 파일에 `getRealPath` 0. `src/test`에 `replyForm` 참조 0 |
| F16 | `all.sh r032/seed.sql` | ❌ → ✅ 1차 `OK` 77, `!!` 7: "첨부 올리기 API" 실제 `000`(Git Bash의 curl은 Windows 프로그램이라 `-F file=@/tmp/…` 경로를 못 읽음, curl exit 26) → `cygpath -m`. 나머지 6건은 그 여파(저장 이름이 빔). 2차 `!!` 같은 7: "첨부 올리기 API" 실제 500 — 도구가 printf로 만든 PNG가 깨져 있었고, **읽을 수 없는 이미지면 옛 업로더의 썸네일 만들기가 `IIOException`·NPE로 500**(아래 "고친 것"). 시험 PNG를 정상 파일(base64)로 바꿈. 3차 `OK` 84(62 + 22), `!!` 0. `editor 200 첨부 올리기 API`, `viewer 404 남의 임시 첨부 열기`, `owner 400 남의 임시 첨부를 붙여 수정`, `viewer 200 첨부 열기(조회 권한)`, `stranger 403 첨부 열기(볼 수 없는 공간)`, `editor 404 첨부 지우기 API(다른 위키 경로)`, `editor 400 하위 글 API(다른 공간 경로로 위장)`, `viewer 403 리비전 되돌리기 API`, `viewer 403 남의 템플릿 지우기 API`. DB `32 첨부 … 위키=3 리비전=4 사용=Y`, `32 하위 글 4 공간=2 글타래=3 깊이=1 형식=MARKDOWN`, `32 템플릿 2 형식=MARKDOWN 사용=N` |
| F19 | `bash sdd/99_toolchain/markdown/api.sh`(V4 시드 DB) | ❌ → ✅ 1차 `OK` 113, `!!` 3: ① "읽을 수 없는 이미지는 400" 실제 500(첫 수정은 `IOException`만 잡았는데 NPE였음 → 업로더 전에 이미지인지 직접 확인) ② "틀린 이름" 기대 404 실제 400(인코딩한 `/`를 앞단이 400으로 거름 — 올바른 동작, 기대값을 400으로 하고 형식이 틀린 이름 404 줄을 따로 둠) ③ 리비전 목록 기대값이 JSON 키 순서에 기댐 → 리비전 번호만 비교. 2차 `OK` 118, `!!` 0. `읽을 수 없는 이미지는 400(500 아님) (400)`, `남이 올린 임시 첨부는 붙일 수 없음 (400)`, `HTML 첨부는 octet-stream`·`내려받기`, `하위 글 1의 하위 글: 하위 글 1 바로 뒤 (1 2 2)`, `리비전 4 = 리비전 1 원문 (4 cb9544356f18221808e366c3586189c5)` |
| F2·F3·S1·S4·F18 | V4 시드 DB에서 브라우저 `join` → `main` → `rest WIKI=1 NEWUSER=3` → `account NEWUSER=3` → `react` → `markdown` | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. 요청 수 join 3·main 15·rest 10·account 6·react 5·markdown 33 |
| F19 화면 | 위 `markdown` 단계 | ✅ 15단계 `OK`. 31의 10단계 그대로 + `이미지 보임, 첨부 목록 있음`, `{"name":"r016 브라우저 문서.html","svg":true,"dataImage":true,"script":false}`, 템플릿 저장·넣기·지우기, `하위 글 3, 요청 parentIdx 2`, `/wiki/engine/2` → `리비전 3 → 4: 추가 8줄, 삭제 1줄 / 되돌리기 200 → 리비전 5`. 업로드(multipart fetch) 포함 GET 외 요청 33건 모두 CSRF 헤더 |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0, `innodb_trx` 0. `ERROR` 2건: 08:28:55 `GliderwikiException: null`(권한 행렬의 `/common/download` 경로 조작 시험, 기존 동작), 08:30:02 `NullPointerException at FileUploader.createThumbFile`(고치기 전 F19 1차). 마지막 재기동 뒤 0 |
| 되돌리기 | `r032/orig.sql` 복원 → `docker compose restart app` | ✅ `Successfully applied 1 migration to schema \`glider\`, now at version v4`, `Started TasWikiApplication in 23.592 seconds`, health UP. 회원 3·위키 21, Flyway 버전 4, 기존 템플릿 1개는 `GLIDER` |

### 고친 것 (검증에서 찾음)
- **읽을 수 없는 이미지 업로드가 500**: 옛 `FileUploader.uploadTempFile`은 Content-Type이 `image/*`면 썸네일을 만들고, 읽을 수 없으면 `ImageIO.read`가 예외를 던지거나 null을 돌려줘 500이 났다(옛 첨부 업로드도 같음, 옛 경로는 그대로 둠). `MarkdownFileService.upload`가 업로더를 부르기 전에 이미지를 읽어 보고, 못 읽으면 400 "이미지 파일을 읽지 못했습니다"(`IOException`도 400).

### 시험 메모
- HTML 저장은 본문의 같은 출처 이미지를 바이트로 받아야 해서 `exportHtml.ts`가 `fetch`(인자로 바꿀 수 있음)를 쓴다. JSON API가 아니라 `<img>`가 받는 것과 같은 파일 GET이라 `client.ts`(JSON·CSRF·오류 이동)를 거치지 않는다.
- 브라우저 도구의 첨부는 숨긴 파일 입력에 `setInputFiles`로 넣는다. 끌어 놓기·붙여 넣기는 같은 `onFiles`를 부르므로 화면 테스트(편집기 흉내)와 이 단계로 본다. 실제 끌어 놓기는 자동 확인하지 않았다.
- 전체 화면(Fullscreen API)은 headless에서 확인하지 않았다(버튼만 있음).

## 남은 위험
- 저장하지 않고 떠나면 임시 첨부(파일·`WE_FILE` 행)가 남는다(옛 편집기와 같음). 정리 작업은 없다.
- 업로드 주소의 저장 이름은 시각 기반 숫자라 추측할 수 있다. 열 때마다 권한을 검사한다.
- HTML 저장 파일은 이미지를 data URI로 넣어 커질 수 있다. 다른 출처 이미지는 주소 그대로다.
- 리비전 되돌리기는 태그를 되돌리지 않는다. 옛 형식 리비전(변환 전)은 비교·되돌리기 대상이 아니다.
- 옛 저장 경로(`POST /wiki/new`·`/wiki/sub/{부모}`)와 옛 서버 PDF(동작 안 함)는 남아 있다(8-1 뒤 정리).
- 배포하지 않음.
