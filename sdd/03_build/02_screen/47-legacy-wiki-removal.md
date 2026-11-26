# 47. 옛 위키 화면·옛 태그 파서 제거와 옛 형식 문서의 React 처리 (9단계 9-5, 1/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-016, R-017 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `31-markdown-wiki-screens`, `32-markdown-wiki-extras`, `33-glider-converter`, `34-wiki-list-screens` |
| 계획 | `02_plan/02_screen/47-legacy-wiki-removal.md` |
| 검증 | `04_verify/02_screen/47-legacy-wiki-removal.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `52-drop-unused-tables`(남아 있던 차트 정리 쿼리와 `WE_WIKI_GRAPH` 삭제) |

## 결과 요약
옛 JSP 위키 화면, 리비전 비교 화면, 옛 저장 경로, 옛 태그 파서(GLIDER)를 지웠다. 옛 주소는 모두 React 화면으로 이동한다.

옛 형식 문서는 사용자 결정대로 처리한다.
- 보기: React가 "변환이 필요한 문서" 안내와 원문을 글자로 보여 준다.
- 수정: 원문을 마크다운 편집기에 넣는다. 저장하면 마크다운 문서가 되고, 옛 본은 리비전 백업에 형식과 함께 남는다.

마크다운 문서의 기능은 그대로다. 변환기(`converter/`)는 옛 파서를 주석에서만 언급하므로 그대로 빌드된다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `web/wiki/parser/controller/WikiController` | 이동만 남겼다.<br>• `/wiki/{번호}`·`/pdf/{번호}`·`/fullscreen/{번호}` → `/app/wikis/{번호}`.<br>• `/edit/{번호}` → `…/edit`.<br>• `/new/{공간}`·`/editor/{공간}` → `/app/spaces/{공간}/wikis/new`.<br>• `/new/{공간}/{부모}` → `…?parent=`.<br>• `/engine/{번호}`·`/diff/{번호}/**` → `…/revisions`.<br>• `/mywiki`.<br>번호 자리는 숫자 패턴만 받는다(그 밖의 옛 경로는 404). 옛 1,428줄의 저장·첨부·댓글·내보내기 처리는 지웠다 |
| `web/wiki/parser/controller/TemplateController` | 이동 3개만 남겼다. 옛 템플릿 저장·삭제·불러오기는 지웠다 |
| 지운 클래스 | 컨트롤러: `WikiTagController`, `FileExportController`(`/exp/pdf`), `web/wiki/engine` 패키지(`EngineController`·서비스·DAO).<br>옛 파서: `util/GliderTagParser`·`GliderTagPaserUtil`·`util/parser/*`·`DiffEngine`·`DiffMatchPatch`.<br>서비스·DAO: `WikiTemplateService(Impl)`, `WikiRegistDao(Impl)`, `WikiAddFavoriteImpl`(빈 클래스).<br>쓰는 곳이 없어진 것: `web/space/service/SpaceService`, `framework/util/GliderFileUtils`, `util/CommonUtil`·`WikiProdectStatus`, `web/domain/WeBbsComment` |
| `web/wiki/parser/service/WikiService(Impl)` | 위키 즐겨찾기(`addFavorite`, `WikiPageApiController`가 씀)만 남겼다 |
| `WikiDao(Impl)`, `sql/WikiManage.xml` | 마크다운 저장이 쓰는 것만 남겼다(리비전 백업, 파생 데이터 정리, 첨부 리비전, 로그, 공감). 쿼리 12개를 지웠다 |
| `web/wiki/markdown/MarkdownWikiService`, `sql/MarkdownWiki.xml` | 수정이 옛 형식 문서도 받는다. 전에는 "기존 편집기로 수정하세요" 400이었다. `updateWiki`가 `WE_WIKI_FORMAT='MARKDOWN'`으로 바꾼다. `getFormat`(옛 화면 분기)은 지웠다 |
| `api/MarkdownWikiApiController` | 옛 형식 문서의 조회 응답에 원문 `source`를 넣는다. HTML은 계속 만들지 않는다 |
| JSP 삭제 | `wiki/show.jsp`·`form.jsp`·`editor.jsp`·`fullscreen.jsp`·`pdf/show.jsp`, `revision/diffList.jsp`·`diffContent.jsp` |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/pages/WikiViewPage.tsx`, `src/api/wiki.ts` | 옛 형식 문서도 이 화면에서 연다(조회수 포함). 본문 자리에 `GliderSource`가 들어간다: 노란 안내(수정 권한이 있으면 수정 안내도) + 원문 `Code block`(글자). HTML 저장·전체 화면 버튼은 숨긴다. `Wiki.source` 칸을 더했다 |
| `src/pages/WikiEditPage.tsx` | 옛 형식 문서는 원문을 편집기 초기값으로 넣고 "옛 형식 문서를 마크다운으로 바꿉니다" 안내를 보여 준다 |
| `src/pages/WikiRevisionsPage.tsx` | 옛 형식 문서도 React 리비전 기록이다(JSP로 보내던 처리 삭제) |
| `src/pages/FavoritesPage.tsx` | 위키 링크를 `/app/wikis/{번호}`로 바꿨다 |
| 화면 테스트 | `WikiPages.test.tsx`: 옛 형식 보기(안내·원문 글자·script 요소 없음·HTML 저장 없음·조회수)와 수정(원문이 편집기에, 안내)으로 바꾸고 더했다. `FavoritesPage.test.tsx`의 링크 기대값을 고쳤다 |

## C. 테스트·도구·문서
- 단위 테스트
  - `web/wiki/parser/controller/LegacyWikiRedirectTest`(새, 2): 옛 위키·템플릿 주소 이동.
  - 옛 저장 경로를 시험하던 `WikiControllerTest`(3)·`WikiServiceTest`(1)는 지웠다.
- 권한 행렬
  - `all.sh`: 시험 위키(리비전 2)·댓글·템플릿·즐겨찾기를 API로 만든다.
  - `read.sh`: 위키 조회 API 5줄을 넣었다. 옛 화면 줄은 이동(302)이나 지움(404)으로 바꿨다.
  - `write.sh`
    - 옛 저장 경로 18줄은 "지운 경로 404" 15개 확인으로 바꿨다.
    - 템플릿 삭제는 API로 시험한다.
    - 새 47 절: SQL로 옛 형식 문서를 만들어 `source`, HTML 없음, 403·409, 마크다운 저장, DB 형식·백업, 옛 형식 리비전 되돌리기 400, 옛 주소 6개 이동을 본다.
- 브라우저 도구
  - main: 옛 위키 만들기·첨부·저장 3단계를 "API로 만들고 옛 수정 주소 → React 수정 화면"으로 바꿨다.
  - rest: 옛 첨부 삭제·수정·댓글·되돌리기 4단계를 "옛 리비전 비교 주소 → React 리비전"으로 바꿨다.
  - 새 단계 `legacy GWIKI=…`. README도 고쳤다.
- `01_planning` 갱신
  - `runtime-architecture.md`(React 화면 표, 옛 위키 화면 제거·옛 형식 문서 절, 문서 형식).
  - `api-conventions.md`(보기 `source`, 수정이 옛 형식을 받음), 회귀 F32.
  - 대장·로드맵(9-5 진행), 기준선, `sdd/README.md`.
- 앞 작업 `이후 변경`: 22, 23, 31, 32, 33, 34.

## 메모
- 옛 JS가 부르던 JSON 주소(`/common/userinfo`, `/user/viewProfile`, `/user/addfriend`, `/space/checkSearchSpaceInfo`, `/api/authority/wiki`, `/menu/**`, `/tempupload`·`/registUpload`), 오류 화면, SiteMesh 레이아웃은 48에서 지운다.
- `resource/glider`의 옛 위키 JS(편집기·파서 미리보기)는 부를 화면이 없어졌다. 파일은 48에서 jQuery와 함께 지운다.
