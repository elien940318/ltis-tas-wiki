# 30. 마크다운 엔진과 문서 API (8단계 1/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/30-markdown-engine.md` |
| 구현 | `03_build/01_feature/30-markdown-engine.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, D1·D2, F2, F11·F12, F15, F16, 새 F19) 그대로. 브라우저 도구로 기존 JSP 화면(S1·S3·S4·F1·F5·F18 포함)도 함께 돌렸다. 시험 전 개발 DB 백업: scratchpad `r016/orig.sql`(V3 적용 뒤, 회원 3·위키 21). 권한 행렬·F19·브라우저는 새 시드 DB(`r016/seed.sql`)에서 돌리고 끝난 뒤 `orig.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 (렌더러만) | 컨테이너 `mvn test -Dtest=MarkdownRendererTest`(첫 실행) | ✅ `Tests run: 9, Failures: 0`(첫 작성 그대로 통과) |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ 자바 `Tests run: 69, Failures: 0, Errors: 0, Skipped: 0`(56 + `MarkdownRendererTest` 10 + `WikiDraftTest` 3), 화면 `Test Files  2 passed (2)`·`Tests  12 passed (12)`, `BUILD SUCCESS` |
| B1 | 컨테이너 `mvn -DskipTests package` | ✅ `mvn exit=0`. WAR에 `flexmark-0.64.8.jar`·확장 5개·`owasp-java-html-sanitizer-20261107.1.jar`·`MarkdownWiki.xml`·`V3__wiki_format.sql`·`app/index.html` |
| B2·D2 | 기존 개발 DB에서 `docker compose restart app` | ✅ `Migrating schema \`glider\` to version "3 - wiki format"`, `Successfully applied 1 migration … now at version v3`, `Started TasWikiApplication in 20.089 seconds`, health UP. 기존 위키 21개 모두 `GLIDER` |
| D2 빈 DB | 빈 DB `fresh_seed`에 compose 기본 설정으로 기동 | ✅ V1 → V2 → V3 → `dev seed`, `Successfully applied 4 migrations … now at version v3`, `Started TasWikiApplication`. 이 DB를 덤프해 시드로 씀(회원 2·공간 1) |
| B3 | 새 코드의 `getRealPath`, `frontend/src`의 `dangerouslySetInnerHTML`, 엔티티 `WeWiki`·`WeWikiBak`의 `we_wiki_format` | ✅ 0. 바꾼 파일 줄바꿈 섞임 0(`git ls-files --eol`, CR 수 = 줄 수) |
| D1 | 새 매퍼 6개·바꾼 `insertSelectedWikiBak` | ✅ 아래 F19·F16·F2에서 모두 실행(작성·조회·잠금·수정·백업) |
| F19 | `bash sdd/99_toolchain/markdown/api.sh`(시드 DB) | ❌ → ✅ 1차 `!!` 3: 원문 md5 불일치(스크립트가 파일 끝 줄바꿈을 JSON에 옮기지 않음 → 비교 값 수정), **링크 목록에 `javascript:alert(1)`**(아래 메모, 코드 수정), 조회 응답의 `<script`(원문 필드의 글자 → `html` 필드만 검사). 수정·재기동 뒤 2차 `OK` 53, `!!` 0 |
| F16 | `bash sdd/99_toolchain/permission/all.sh r016/seed.sql` | ✅ `OK` 49(38 + 마크다운 API 11), `!!` 0. 마크다운 API: stranger·viewer 작성 403, editor 작성 `{"data":{"wikiIdx":3,"revision":1}}`, stranger 조회 403, viewer 조회 200, viewer·stranger 수정 403, editor 수정 `revision":2`, 옛 리비전 409 `CONFLICT`, 옛 편집기 열기 302, 옛 편집기 저장 `FAIL`. DB `마크다운 위키3 형식=MARKDOWN 공간=2 제목=r016md2 리비전=2 본문=edited`. 목록 실측 stranger 비공개 이름 없음(`/user/myspace`는 본인 가입 신청 공간, 이전과 같음). `DB를 백업으로 되돌림: 회원 2명, 공간 1개` |
| F2 | F19 "옛 형식" 줄, 브라우저 main·rest | ✅ 옛 편집기로 만든 문서 `GLIDER`, 옛 수정 `SUCCESS` 뒤 `2 GLIDER`, 백업 형식 `GLIDER`. 브라우저 위키 작성·수정·리비전 되돌리기 통과 |
| F11·F12·F15 | F19 | ✅ 비로그인 조회 401, CSRF 없는 수정 403 `CSRF_INVALID`, 빈 제목·`baseRevision` 없음·200,000자 초과 400, 없는 위키 404 |
| 브라우저 | 시드 DB에서 `run.sh join` → `main` → `rest WIKI=1 NEWUSER=3` → `account NEWUSER=3` → `react` | ✅ join 3·rest 11·account 6·react 5건 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. main 1차는 "인맥 추가" `page.goto: net::ERR_ABORTED at …/user/connection`(13건, 도구 README의 알려진 겹침) → 다시 실행 `OK 인맥 추가`, 14건 "403 또는 토큰 없음 0", 콘솔 오류 0 |
| F13·로그 | 시험 뒤 | ✅ 앱 로그 `ERROR`·`트랜잭션 누수` 0, `information_schema.innodb_trx` 0 |
| 되돌리기 | `r016/orig.sql`로 복원 | ✅ 회원 3·위키 21·Flyway v3·`MARKDOWN` 문서 0 |

### F19 주요 줄 (2차)
| 확인 | 결과 |
|---|---|
| 미리보기 | 표·알림 블록(`markdown-alert-note`)·`language-mermaid`·`"mermaidCount":1`·제목 목록, `<script`·`onerror`·`javascript:` 없음 |
| 작성 | `형식·리비전·부모 (MARKDOWN 1 1)`, `원문 그대로 저장(md5) (cb9544356f18221808e366c3586189c5)`, 저장 HTML에 script 0, `h1:개요,h2:다음 단계`, 링크 `https://example.com/r016`(javascript: 제외), 각주 `1=각주 설명`, 태그 `r016,마크다운`, 기록 `I` |
| 조회 | 형식·`canEdit`·원문·태그, `html` 필드에 알림 블록 있고 script·onerror·javascript: 없음. JSP 보기 200에 렌더링 결과, `onerror=alert` 없음 |
| 수정 | `revision":2`, `2 r016 수정 r016 수정`, 백업 `1 MARKDOWN 1 cb954435…`(이전 원문 그대로), 제목 행 리비전 1 `N` 2건·리비전 2 새로 1건, 태그 이전 `N`·새 `Y` |
| 충돌 | 같은 `baseRevision` 1로 다시 저장 409 `CONFLICT`, 리비전 2 그대로 |

### 시험 메모
- **발견한 결함**: 렌더링 HTML은 새니타이저가 `javascript:` 링크를 지웠지만, 링크 목록(`WE_WIKI_LINK`)은 구문 트리에서 따로 뽑아 새니타이저를 거치지 않아 `javascript:alert(1)`이 저장됐다. 옛 보기 화면이 이 테이블로 링크 목록을 만들 수 있어 위험하다. `MarkdownRenderer.isSafeUrl`(http·https·mailto·상대 주소만)과 단위 테스트(`링크_목록에는_안전한_주소만`: `javascript:`·대문자·`data:`·`vbscript:`·문자 참조 `&#106;avascript:` 제외)를 넣고 2차에서 확인했다.
- 권한 행렬은 이 결함을 고치기 전 코드로 돌렸다. 고친 곳은 링크 추출뿐이고 권한 판정·API 경로는 바뀌지 않았다.
- 개발 DB(백업 상태)는 시드 상태가 아니라서(회원 3명, 예전 시험 데이터) 권한 행렬의 `setup.sql`이 회원 3~5번을 넣지 못한다. 그래서 V3까지 적용한 새 시드 DB를 만들어 썼다(`24-spring-boot` 검증 메모와 같은 방법).

## 남은 위험
- 옛 형식(`GLIDER`) 문서의 HTML은 여전히 새니타이즈되지 않은 채 JSP 보기에 출력된다. 변환(8-1) 때 해결된다.
- 응답 `markdown` 필드는 원문이라 사용자가 쓴 HTML이 글자로 들어 있다. 화면(31)이 이것을 HTML로 넣으면 안 된다(`html` 필드만).
- 제목 id에 한글 등 글자를 그대로 쓴다. 본문의 id가 화면의 다른 요소 id와 겹칠 수 있다(31에서 화면이 본문 영역 안에서만 찾게 한다).
- flexmark 0.64.8은 2023년 5월 이후 새 버전이 없다.
- 하위 글(답글 구조)은 마크다운 API로 아직 만들 수 없다(31 뒤).
- 배포하지 않음.
