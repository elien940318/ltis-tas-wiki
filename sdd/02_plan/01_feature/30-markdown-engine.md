# 30. 마크다운 엔진과 문서 API (8단계 1/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 8단계 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `29-react-foundation`(React 화면·`/api` camelCase), `23-space-permission`(R-043), `24-spring-boot`(Flyway, 실행형 WAR) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/01_feature/30-markdown-engine.md` |
| 검증 기록 | `04_verify/01_feature/30-markdown-engine.md` |
| 이후 변경 | 31-markdown-wiki-screens(마크다운 문서의 옛 보기·편집 주소를 React 화면으로 보냄, 새 문서 주소도 React 작성 화면으로, 조회 API 응답에 조회수·잠금·관리 버튼 값 추가, 잠긴 문서 수정 403), 32-markdown-wiki-extras(작성이 하위 글도 만듦, 작성·수정이 첨부를 붙임) |

## 8단계 나누기
| 번호 | 작업 | 내용 |
|---|---|---|
| **30 (이 문서)** | 마크다운 엔진과 문서 API | 서버 렌더링(flexmark + GFM + 새니타이저), 파생 데이터 추출, 문서 형식 컬럼, 미리보기·조회·작성·수정 API |
| 31 | React 위키 화면 | 보기·작성·수정 화면(CodeMirror 6, Mantine 툴바, 미리보기, Mermaid), 옛 주소 이동 |
| 32 | 리비전·템플릿·내보내기 | 마크다운 문서의 리비전 비교, 템플릿, HTML 내보내기·인쇄(PDF) |
| 8-1 | 기존 문서 변환(R-017) | 별도 실행 도구 |

## 사용자 결정 (모두 2026-11-24~25)
- 원문 보존 우선: 원문(마크다운)을 고치지 않고 저장한다. 편집기는 CodeMirror 6(31에서)
- GFM(표·취소선·작업 목록·자동 링크·알림 블록)과 Mermaid 다이어그램
- 대응 문법이 없는 옛 태그는 무시(8-1 변환기 몫)

## 범위
### A. 렌더링 엔진 `com.ltis.taswiki.web.wiki.markdown`
- 의존성: `flexmark` 0.64.8(Java 11 바이트코드, 2023-05 공개) 코어 + 확장 `tables`·`gfm-strikethrough`·`gfm-tasklist`·`autolink`·`footnotes`, `owasp-java-html-sanitizer` 20261107.1(2026-11-08 공개, 실행 의존성 없음)
- `MarkdownRenderer.render(markdown)` → `RenderedMarkdown{html, headings[{level, text, id}], links[{url, text}], footnotes[{label, text}], mermaidCount}`
  - 제목에 id(목차 이동용), 코드 블록은 `language-*` 클래스(```` ```mermaid ````도 코드 블록 그대로 → 화면이 그림)
  - GitHub 알림 블록 `> [!NOTE|TIP|IMPORTANT|WARNING|CAUTION]` → `<div class="markdown-alert markdown-alert-note">` (flexmark에 없어 직접 확장)
  - 원문 HTML은 flexmark가 통과시키고 새니타이저가 거른다
- 새니타이저 정책 `MarkdownHtmlPolicy`(허용 목록): 문단·제목(id)·목록·작업 목록 체크박스(disabled)·표(정렬)·인용·코드(`language-*` 클래스만)·강조·취소선·`sup`·`sub`·`u`·`br`·`hr`·링크(`http`·`https`·`mailto`·상대 주소, 외부 링크는 `rel="nofollow noopener"`)·이미지(같은 스킴)·각주 마크업·알림 블록 `div`. 그 밖의 태그·속성·`javascript:`·이벤트 속성은 지운다
- 입력 한도: 200,000자(넘으면 400)

### B. 데이터 (Flyway `V3__wiki_format.sql`)
- `WE_WIKI.WE_WIKI_FORMAT`, `WE_WIKI_BAK.WE_WIKI_FORMAT` `VARCHAR(10) NOT NULL DEFAULT 'GLIDER'` (옛 문서 GLIDER, 새 문서 MARKDOWN). 리비전 백업 쿼리(`insertSelectedWikiBak`)가 형식도 복사
- 마크다운 문서 저장 값: `WE_WIKI_TEXT` = 원문 그대로, `WE_WIKI_MARKUP` = 새니타이즈된 HTML(목록 요약·검색·내보내기용). 화면 응답은 읽을 때 원문을 다시 렌더링한다(정책이 바뀌어도 바로 반영)
- 파생 테이블: 링크 → `WE_WIKI_LINK`, 제목 → `WE_WIKI_SUMMARY`(`h1`~`h6`), 각주 → `WE_WIKI_NOTE`. 컬럼 길이에 맞춰 자른다. 그래프 테이블은 쓰지 않는다

### C. API (camelCase 전용 VO, `@LoginUser`, R-043 권한)
| 방식 | 경로 | 권한 | 내용 |
|---|---|---|---|
| POST | `/api/markdown/render` `{markdown}` | 로그인 | 미리보기 `{html, headings}` |
| GET | `/api/wikis/{wikiIdx}` | 위키 공간 조회(`requireViewWiki`) | `{wikiIdx, spaceIdx, spaceName, title, format, markdown, html, headings, tags, revision, authorNick, updatedAt, canEdit}`. GLIDER 문서는 `markdown`·`html` 없이 형식만(화면이 JSP로 보냄. 옛 HTML은 새니타이즈되지 않아 내보내지 않는다) |
| POST | `/api/spaces/{spaceIdx}/wikis` `{title, markdown, tags[]}` | 공간 수정(`requireEdit`) | 새 마크다운 문서 `{wikiIdx, revision:1}`(공간의 맨 위 글. 하위 글은 진행 메모) |
| PUT | `/api/wikis/{wikiIdx}` `{title, markdown, tags[], editReason?, baseRevision}` | 위키 공간 수정(`requireEditWiki`) | 리비전 +1, 이전 본은 `WE_WIKI_BAK`. `baseRevision`이 현재와 다르면 **409 `CONFLICT`**(다른 사람이 먼저 저장). GLIDER 문서는 400(변환 전에는 JSP 편집기) |
- 조회 API는 조회수를 올리지 않는다(JSP 보기와 같게 할지는 31에서 화면을 옮길 때)
- 저장 서비스 `MarkdownWikiService`는 `@Transactional`(R-040). 기존 DAO·쿼리(`insertSelectedWikiBak`, `delWeWiki*`, `insertWikiLog`, 엔티티 저장)를 쓰고, 포인트 적립도 기존과 같게
- 제목 필수·200자, 태그 30자·최대 20개, 수정 사유 100자
- 첨부·이미지 업로드는 31(편집기)에서

### D. 기존 화면과의 공존
- JSP 보기·편집(`/wiki/{idx}`, `/wiki/edit/{idx}`)은 GLIDER 문서용으로 그대로. MARKDOWN 문서를 JSP 편집기로 열면 옛 파서로 저장해 원문을 망가뜨리므로 **JSP 편집·저장은 MARKDOWN 문서를 거부**한다(31에서 React 화면으로 보냄). JSP 보기는 31 전까지 저장된 새니타이즈 HTML을 보여 준다(`WE_WIKI_MARKUP`)
- 옛 파서·태그 화면은 지우지 않는다(8-1 변환 뒤 정리)

### E. 문서
`runtime-architecture.md`(마크다운 렌더링 절), `api-conventions.md`(새 API, `CONFLICT`), `schema-management.md`/데이터 문서(V3), CLAUDE.md "꼭 지킬 것"(마크다운 HTML은 새니타이저만), `regression_verification.md`(F19), `04_verify/10_test/README.md`(B4 기준선, F19 명령), 대장·로드맵

## 제외
- React 화면(31), 리비전 비교·템플릿·내보내기(32), 기존 문서 변환(8-1)
- Mermaid 렌더링 자체(화면 몫, 31). 서버는 코드 블록을 그대로 둔다
- 태그 사용 여부 문제(R-045)는 새 API가 태그를 `Y`로 저장하는 것까지만. 옛 경로는 그대로

## 완료 기준
- 단위 테스트: GFM 각 문법, 알림 블록, 각주, 제목 id, Mermaid 코드 블록, XSS 입력(`<script>`, `javascript:` 링크, `onerror`, `<iframe>`, 스타일 속성)이 모두 제거, 파생 데이터 추출
- `mvn test` 자바·화면 모두 실패 0, Flyway V3 적용(기존 문서 GLIDER)
- API: 작성 → 조회(원문·HTML·제목 목록) → 수정(리비전 2, BAK 1행, 파생 테이블 새 리비전) → 옛 리비전으로 수정 409, 권한 없는 회원 403(조회·작성·수정), 비로그인 401, CSRF 없으면 403
- JSP 편집기에서 MARKDOWN 문서 열기·저장 거부, GLIDER 문서 기존 흐름 그대로
- 권한 행렬 OK 그대로(+ 새 API), 기존 회귀 그대로, `build_index.py --check` 통과

## 체크리스트
- [x] 1. 의존성·렌더러·새니타이저·단위 테스트
- [x] 2. V3, 형식 전용 쿼리(엔티티에 넣지 않음), BAK 쿼리
- [x] 3. 저장 서비스·API·JSP 편집 거부
- [x] 4. 도구(권한 행렬·F19 스크립트)
- [x] 5. 검증
- [x] 6. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 의존성·마이그레이션·새 빈 |
| B3 | 바꾼 쿼리·도메인 필드 참조 |
| D1·D2 | `insertSelectedWikiBak`·새 쿼리, V3 마이그레이션 |
| F2 (위키 작성·수정·조회, JSP) | GLIDER 문서 흐름 그대로인지, BAK 쿼리 변경 |
| F11·F12 | 새 API 401·JSON |
| F15 | 새 API CSRF |
| F16 | 새 API 공간 권한, 권한 행렬 |
| (새) F19 | 마크다운 렌더링·문서 API |

## 위험
- 새니타이저가 렌더링 결과의 필요한 속성(제목 id, 표 정렬, 각주 링크)을 지울 수 있다 → 단위 테스트로 결과 HTML을 고정
- flexmark 0.64.8은 2023년 이후 새 버전이 없다(유지 보수 둔화). 대안(commonmark-java)은 확장 구성이 다르다. 이번에는 로드맵 결정대로 flexmark
- 문서 형식이 두 가지인 기간이 생긴다(8-1 변환 전까지)

## 진행 메모 (구현 중 정한 것)
- 문서 형식 컬럼은 엔티티(`WeWiki`)에 넣지 않았다. 자체 ORM은 INSERT·UPDATE에 모든 컬럼을 넣어서(`InsertSqlSource`·`UpdateSqlSource`), 엔티티에 있으면 형식을 읽지 않은 옛 경로(조회수 증가 `updateEntity` 등)가 `NULL`이나 다른 값으로 덮어쓴다. 새 매퍼 `MarkdownWiki.xml`·`MarkdownWikiDao`에서만 다루고, 옛 INSERT는 기본값 `GLIDER`.
- 작성은 공간의 맨 위 글만 한다. 하위 글은 옛 저장의 글타래 순서(`getMinDepthIdx`·`updateParentDepthIdx`)를 따라야 해서 화면(31)과 함께 정한다. 계획의 `parentIdx`는 뺐다.
- 새 위키 번호는 `useGeneratedKeys`로 받는다(옛 저장은 `MAX+1`을 미리 계산).
- 모든 링크에 `rel="nofollow noopener"`(새니타이저 `requireRelsOnLinks`는 링크마다 붙인다. 내부 링크에도 해가 없다).
- 검증 중 발견: 링크 목록(`WE_WIKI_LINK`)은 구문 트리에서 뽑아서 새니타이저를 거치지 않으므로 `javascript:` 주소가 들어갔다 → 새니타이저와 같은 스킴만 남기는 `isSafeUrl`과 단위 테스트를 넣었다. `we_link_text`(옛 화면이 HTML로 출력)는 이스케이프해 만든다.
- 응답 `markdown` 필드(원문)에는 사용자가 쓴 `<script>`가 글자로 들어 있을 수 있다. JSON이라 화면이 글자로 다루면 문제없고, 화면에 HTML로 넣는 것은 `html` 필드뿐이다(31에서 지킬 규칙).
- 개발 DB가 시드 상태가 아니어서 권한 행렬은 V3까지 적용한 새 시드 DB(`fresh_seed`를 compose 기본 설정으로 기동해 덤프)로 돌리고 원래 DB로 되돌렸다.
