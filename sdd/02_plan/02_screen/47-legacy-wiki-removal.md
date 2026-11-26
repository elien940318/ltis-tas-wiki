# 47. 옛 위키 화면·옛 태그 파서 제거와 옛 형식 문서의 React 처리 (9단계 9-5, 1/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-016, R-017 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-5 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `31-markdown-wiki-screens`, `32-markdown-wiki-extras`, `33-glider-converter`(변환기), `34-wiki-list-screens` |
| 작성일 | 2026-11-26 |
| 이후 변경 | `52-drop-unused-tables`(남아 있던 차트 정리 쿼리와 `WE_WIKI_GRAPH` 삭제) |
| 구현 기록 | `03_build/02_screen/47-legacy-wiki-removal.md` |
| 검증 기록 | `04_verify/02_screen/47-legacy-wiki-removal.md` |

## 사용자 결정 (2026-11-26, 9-5 시작 때)
- 9-5는 셋으로 나눈다.
  - 47: 옛 위키 화면과 옛 태그 파서를 지운다.
  - 48: JSP·SiteMesh·jQuery·태그 라이브러리를 지우고 오류 화면을 바꾼다.
  - 49: 실행형 JAR로 바꾼다.
- 파서를 지운 뒤 옛 형식(GLIDER) 문서는 React에서 다음과 같이 다룬다.
  - **"변환이 필요한 문서" 안내와 원문(글자)**을 보여 준다.
  - **수정하면 원문을 마크다운 편집기에 넣고, 저장하면 마크다운 문서가 된다**(옛 서식은 깨질 수 있다).
- 앞선 결정(2026-11-25): 사내 구축 때는 변환기(`converter/`) 실행이 필수다.

## 조사 결과 (지금 동작)
- React 위키 화면은 마크다운 문서의 모든 기능을 갖췄다: 보기·편집·하위 글·리비전·되돌리기·댓글·첨부·인쇄/PDF·HTML 저장·전체 화면.
- 옛 형식 문서만 JSP로 보낸다.
  - 보기: `WikiViewPage` → `/wiki/{번호}`.
  - 편집: `WikiEditPage` → `/wiki/edit/{번호}`.
  - 리비전: `WikiRevisionsPage` → `/wiki/engine/{번호}`.
  - 즐겨찾기 목록의 링크도 `/wiki/{번호}`다.
- 옛 위키 서버 코드
  - `WikiController`(23개 주소)
    - 화면: 보기·PDF·전체 화면·편집기·작성·수정·하위 글.
    - 저장: `POST /wiki/new`·`/wiki/edit`·`/wiki/sub/{부모}`.
    - 첨부: `fileUpload`·`imageUpload`·`removeFile`·`download`.
    - 댓글: insert·update·delete·get.
    - 그 밖: `addFavorite`, 내보내기(`export/pdf`, `htmlDownload`, `getHtmlFile`).
  - `EngineController`: 리비전 목록·비교·되돌리기(`/wiki/engine`·`diff`·`replace`).
  - `WikiTagController`: `/wikiPreviewTag`.
  - `FileExportController`: `/exp/pdf`.
  - `TemplateController`의 POST: 옛 템플릿 저장·삭제·불러오기.
  - 이들이 쓰는 `WikiService(Impl)`·`WikiTemplateService`·`WikiEngineService`와 DAO.
  - 옛 태그 파서: `util/GliderTagParser`·`GliderTagPaserUtil`·`util/parser/*`.
  - JSP: `wiki/show`·`form`·`editor`·`fullscreen`·`pdf/show`, `revision/diffList`·`diffContent`.
- 계속 쓰는 것
  - `WikiPageApiController`가 `WikiService.addFavorite`를 쓴다.
  - `MarkdownWikiService`가 `WikiDao`(리비전 백업·파생 데이터 정리·첨부·로그)를 쓴다.
  - 변환기는 옛 파서를 주석에서만 언급한다(코드 의존 없음).
- 마크다운 저장(`MarkdownWikiService.update`, `MarkdownWiki.updateWiki`)은 옛 형식 문서를 400으로 막는다("기존 편집기로 수정하세요"). 보기 API는 옛 형식 문서의 원문을 내지 않는다.
- 도구가 옛 저장 주소에 기대고 있다.
  - 권한 행렬(`all.sh`)의 시험 위키·댓글·템플릿·즐겨찾기를 옛 저장 주소로 만든다.
  - `read.sh`·`write.sh`에 옛 화면·저장 주소를 시험하는 줄이 있다.
  - 브라우저 main·rest 단계가 옛 위키 만들기·수정·첨부·댓글·되돌리기를 쓴다.
- 개발·시드 DB에는 옛 형식 문서가 없다(시험 데이터라 지움, 2026-11-25).

## 범위
### A. 서버
- 옛 주소는 이동만 남긴다.
  - `/wiki/{번호}`·`/wiki/pdf/{번호}`·`/wiki/fullscreen/{번호}` → `/app/wikis/{번호}`.
  - `/wiki/edit/{번호}` → `/app/wikis/{번호}/edit`.
  - `/wiki/new/{공간}`·`/wiki/editor/{공간}` → `/app/spaces/{공간}/wikis/new`.
  - `/wiki/new/{공간}/{부모}` → `…?parent={부모}`.
  - `/wiki/engine/{번호}`·`/wiki/diff/{번호}/…` → `/app/wikis/{번호}/revisions`.
  - 이동은 권한 검사 없이 한다. 대상 화면의 API가 검사한다.
- 지우는 것
  - `WikiController`·`EngineController`의 나머지 주소, `WikiTagController`, `FileExportController`, `TemplateController`의 POST·불러오기.
  - 옛 파서(`GliderTagParser`·`GliderTagPaserUtil`·`util/parser`).
  - `WikiEngineService`·DAO, `WikiTemplateService`.
  - `WikiServiceImpl`에서 지운 경로만 쓰던 메서드.
  - 쓰는 곳이 없어지는 매퍼 쿼리.
  - JSP 7개(`wiki/*`, `revision/*`).
- 옛 형식 문서
  - 보기 API: `source`(원문 그대로)를 낸다. HTML은 계속 내지 않는다.
  - 수정 API(`PUT /api/wikis/{번호}`)는 옛 형식 문서도 받는다. 저장하면 형식이 `MARKDOWN`이 되고, 지금 본(옛 형식)은 리비전 백업에 남는다. 원문은 고치지 않고 받은 마크다운을 그대로 저장한다.
  - 옛 형식 리비전을 되돌리는 것은 지금처럼 400이다.

### B. 화면
- 보기(`WikiViewPage`): 옛 형식 문서에 "변환이 필요한 문서" 안내와 원문(글자, `pre`)을 보여 준다. 수정·리비전·댓글·첨부·삭제는 마크다운 문서와 같다. 서버가 그린 본문이 없으므로 HTML 저장·전체 화면 버튼은 숨긴다.
- 편집(`WikiEditPage`): 옛 형식 문서는 원문을 편집기에 넣고, "저장하면 마크다운 문서가 됩니다(옛 서식은 깨질 수 있음)"를 안내한다.
- 리비전(`WikiRevisionsPage`): 옛 형식 문서도 React 목록을 보여 준다(옛 형식 리비전은 보기·되돌리기 버튼 없음, 지금과 같음).
- 즐겨찾기 목록의 위키 링크를 `/app/wikis/{번호}`(화면 안 이동)로 바꾼다.

### C. 도구·문서
- 권한 행렬
  - `all.sh`: 시험 위키·리비전·댓글·템플릿·즐겨찾기를 API로 만든다. 옛 형식 문서 하나는 SQL로 넣는다.
  - `read.sh`·`write.sh`: 옛 화면·저장 줄을 API 줄로 바꾸거나, 옛 주소 이동·지운 경로 404 확인으로 바꾼다.
  - 새 47 절: 옛 형식 문서의 `source`·HTML 없음, 볼 권한만으로는 수정 403, 수정 권한으로 저장하면 형식이 MARKDOWN이고 백업이 GLIDER.
- 브라우저 도구
  - main·rest의 옛 위키 단계를 지우거나 React·API로 바꾼다.
  - 새 단계 `legacy`: 옛 형식 문서 보기 안내·원문 → 수정 → 마크다운 문서.
- 단위 테스트: `WikiControllerTest`·`WikiServiceTest`를 정리하고, 옛 주소 이동과 옛 형식 문서 저장 시험을 더한다.
- 문서
  - `runtime-architecture.md`(마크다운 위키·옛 형식 문서), `api-conventions.md`, 회귀(F19·F20 갱신, 새 F32).
  - 변환기 문서에 "앱은 옛 형식을 그리지 않는다"를 적는다.
  - 대장·로드맵, 기준선.
- 앞 작업의 `이후 변경`: 31·32·34 등 옛 화면으로 보내던 작업, 그리고 옛 저장 경로를 고친 작업(15·17·22·23 등)을 찾아 적는다.

## 완료 기준
- 옛 위키 화면·저장 경로·옛 파서가 없다. 옛 주소는 React로 이동한다.
- 옛 형식 문서는 React에서 안내·원문으로 보인다. 수정 권한이 있으면 수정해서 마크다운 문서로 바꿀 수 있다.
- 마크다운 문서의 기능은 그대로다.
- 검증 결과:
  - B4 실패 0.
  - 권한 행렬 `!!` 0.
  - 브라우저 전 단계 FAIL 0.
  - 변환기 빌드·단위 테스트(F20 일부)는 앱 소스를 함께 컴파일하므로 확인한다.

## 회귀 범위
- B1·B2·B3·B4, S4.
- F11·F12·F15·F16(권한·CSRF), F18·F19(마크다운 위키), F20(변환기 빌드), F21~F25·F29(위키를 쓰는 화면), F13.
- 배포하지 않는다.

## 실행 체크리스트
- [x] A 서버
- [x] B 화면
- [x] C 도구·문서
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- 옛 JS가 부르던 JSON 주소(`/common/userinfo`, `/user/addfriend`, `/menu/**` 등)와 오류 화면·레이아웃은 48에서 지운다.
