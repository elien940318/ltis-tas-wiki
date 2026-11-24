# 30. 마크다운 엔진과 문서 API (8단계 1/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `29-react-foundation`, `23-space-permission`, `24-spring-boot` |
| 계획 | `02_plan/01_feature/30-markdown-engine.md` |
| 검증 | `04_verify/01_feature/30-markdown-engine.md` |
| 날짜 | 2026-11-25 |
| 이후 변경 | 31-markdown-wiki-screens(마크다운 문서의 옛 보기·편집 주소를 React 화면으로 보냄, 새 문서 주소도 React 작성 화면으로, 조회 API 응답에 조회수·잠금·관리 버튼 값 추가, 잠긴 문서 수정 403), 32-markdown-wiki-extras(작성이 하위 글도 만듦, 작성·수정이 첨부를 붙임) |

## 결과 요약
서버에 마크다운 렌더링 엔진(flexmark + GFM·알림 블록·각주 + OWASP 새니타이저)과 마크다운 문서의 미리보기·조회·작성·수정 API를 넣었다. 문서 형식 컬럼(V3)으로 옛 태그 문서(`GLIDER`)와 마크다운 문서(`MARKDOWN`)를 함께 둔다. 원문은 고치지 않고 저장하고, 수정은 리비전 충돌을 409로 막는다. 옛 JSP 편집기는 마크다운 문서를 열거나 저장하지 않는다. 화면(React)은 31.

## A. 렌더링 엔진 `web/wiki/markdown` (새)
| 파일 | 내용 |
|---|---|
| `MarkdownRenderer.java` | 빈 `markdownRenderer`. flexmark 파서·렌더러를 하나 만들어 같이 쓴다(스레드 안전). 확장: 표(GFM 규칙)·취소선·작업 목록·자동 링크·각주, 제목 id. 알림 블록: 첫 줄이 `[!NOTE\|TIP\|IMPORTANT\|WARNING\|CAUTION]`인 인용을 `AlertBlock` 노드로 바꾸고(표시 줄 지움) `div.markdown-alert markdown-alert-<종류>` + 제목 `참고·팁·중요·경고·주의`로 그린다. 결과 전체를 새니타이저로. 구문 트리에서 제목(수준·글자·id)·링크(`Link`·`AutoLink`, `#` 이동·위험 스킴 제외, 같은 주소 한 번)·각주(이름·글자)·Mermaid 블록 수를 뽑는다. 200,000자 넘으면 `MarkdownTooLongException` |
| `MarkdownHtmlPolicy.java` | OWASP 허용 목록. 문단·제목(`id`: 글자·숫자·`-`·`_`)·목록(`ol start`)·작업 목록 체크박스(`type=checkbox`·`checked`·`disabled`·`readonly`)·표(`align`, `style`은 `text-align`만)·인용·코드(`class`는 렌더러가 만드는 값과 `language-*`만)·강조·`del`·`s`·`sup`·`sub`·`u`·`br`·`hr`·`span`·`div`·`details`(`open`)·`summary`·링크(`href`·`title`, `http`·`https`·`mailto`·상대 주소, `rel="nofollow noopener"`)·이미지(`src`·`alt`·`title`) |
| `RenderedMarkdown.java` | 결과 값(새니타이즈된 html, 제목·링크·각주 목록, Mermaid 수) |
| `MarkdownTooLongException.java` | 원문 길이 초과 |
| `WikiDraft.java` | 저장 값 검사(400 `ApiException`): 제목 필수·200자, 원문 필수·200,000자, 태그 앞뒤 공백 제거·빈 값 제외·중복 제거·30자·20개, 수정 사유 100자. 원문은 그대로 |
| `MarkdownWikiDao.java` | 빈 `markdownWikiDao`(`MarkdownWiki.xml`). 형식 조회, 화면용 조회, 수정 전 잠금, 넣기(새 번호 받기 + 부모를 자기 자신으로), 고치기 |
| `MarkdownWikiService.java` | 빈 `markdownWikiService`, `@Transactional(rollbackFor = Throwable.class)`. `create`: 렌더링 → 위키 넣기(형식 `MARKDOWN`, 원문·새니타이즈 HTML) → 제목·링크·각주·태그 행(리비전 1) → 기록 `I` → 포인트 `REGIST_WIKI`. `update`: `FOR UPDATE` 잠금 → 없으면 404, `GLIDER`면 400, 리비전이 `baseRevision`과 다르면 409 → `insertSelectedWikiBak` → 고치기(리비전 +1, 사유 기본 "닉네임님이 수정") → 이전 리비전의 링크·제목·각주·태그·그래프 행 `N`, 첨부는 새 리비전으로 → 새 파생 행 → 기록 `U` → 포인트 `UPDATE_WIKI`. 링크 행의 `we_link_text`는 이스케이프해 만들고, 컬럼보다 긴 값은 자른다(링크 주소 500자 초과는 목록에서 뺌) |

## B. 데이터
| 파일 | 내용 |
|---|---|
| `db/migration/V3__wiki_format.sql`(새) | `WE_WIKI`·`WE_WIKI_BAK`에 `WE_WIKI_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER'`(`WE_WIKI_MARKUP` 뒤) |
| `sql/MarkdownWiki.xml`(새), `spring/mybatis/mybatis-config.xml` | 쿼리 `getFormat`·`getWiki`(공간 이름·작성자 닉네임·수정일 문자열, 사용 중인 위키)·`lockWiki`(`FOR UPDATE`)·`insertWiki`(`useGeneratedKeys`)·`setSelfParent`·`updateWiki`(형식이 `MARKDOWN`인 행만). 매퍼 등록 |
| `sql/WikiManage.xml` | `insertSelectedWikiBak`이 `WE_WIKI_FORMAT`도 복사(옛 수정 저장과 같이 씀) |

## C. API·기존 화면
| 파일 | 내용 |
|---|---|
| `api/MarkdownWikiApiController.java`(새) | `POST /api/markdown/render`(로그인), `GET /api/wikis/{wikiIdx}`(`requireView`, `canEdit`, 태그, `MARKDOWN`이면 원문·html·제목·Mermaid 수. 조회수 그대로), `POST /api/spaces/{spaceIdx}/wikis`(`requireEdit`), `PUT /api/wikis/{wikiIdx}`(`requireEditWiki`, `baseRevision` 필수). 회원은 `@LoginUser`, 요청 본문은 전용 클래스 `RenderRequest`·`WikiRequest` |
| `api/ApiException.java` | `conflict(message)` → 409 `CONFLICT` |
| `web/wiki/parser/controller/WikiController.java` | `markdownWikiService` 주입, `isMarkdown(wikiIdx)`. `GET /wiki/edit/{idx}`: 마크다운 문서는 `redirect:/wiki/{idx}`. `POST /wiki/edit`: 마크다운 문서는 `FAIL` "마크다운 문서는 이 편집기로 수정할 수 없습니다."(권한 검사 뒤) |
| `pom.xml` | 속성 `flexmark.version` 0.64.8, `flexmark`·`flexmark-ext-tables`·`-gfm-strikethrough`·`-gfm-tasklist`·`-autolink`·`-footnotes`, `owasp-java-html-sanitizer` 20261107.1(실행 의존성 없음, Java 8 바이트코드) |

## D. 도구
| 파일 | 내용 |
|---|---|
| `99_toolchain/markdown/api.sh`, `README.md`(새) | F19: 미리보기·작성·DB·조회·수정·충돌·오류·옛 형식 문서, 53줄 |
| `99_toolchain/permission/write.sh`, `README.md` | "마크다운 위키 API" 11줄(작성·조회·수정의 역할별 403·200, 옛 리비전 409, 옛 편집기 열기·저장 거부)과 DB 확인 1줄. 변경 행렬 38 → 49 |

## 단위 테스트
| 대상 | 건수 | 내용 |
|---|---|---|
| `web/wiki/markdown/MarkdownRendererTest`(새) | 10 | GFM(표 정렬·취소선·작업 목록·자동 링크 `rel`), 제목 id·글자, 알림 블록과 보통 인용, 각주·링크 추출, 링크 목록의 안전한 주소만(`javascript:`·`data:`·`vbscript:`·문자 참조 우회 제외), Mermaid·코드 블록 클래스와 이스케이프, 허용한 원문 HTML만, XSS 입력 14가지, 빈 문서, 길이 초과 |
| `web/wiki/markdown/WikiDraftTest`(새) | 3 | 원문 그대로·제목·태그 정리, 선택 값, 틀린 값 400 8가지 |

자바 56 → 69, 화면 12 그대로.

## 문서 (현재 기준)
`runtime-architecture.md`("마크다운 위키" 절, 스택 표, 출력 이스케이프 예외), `api-conventions.md`(새 API 4개, 409 `CONFLICT`), `schema-management.md`(V3), CLAUDE.md(스택, 기준선, "꼭 지킬 것" 마크다운 위키 규칙), `regression_verification.md`(F19), `04_verify/10_test/README.md`(B4 기준선, "마크다운 위키 확인" F19), 대장 R-016, 로드맵 진행 현황 8단계.
