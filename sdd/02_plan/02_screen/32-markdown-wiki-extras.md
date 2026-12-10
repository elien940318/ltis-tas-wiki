# 32. 마크다운 위키 첨부·템플릿·내보내기·하위 글·리비전 (8단계 3/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016, R-019 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 8단계 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `31-markdown-wiki-screens`(React 위키 화면), `30-markdown-engine`(렌더링·문서 API) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/32-markdown-wiki-extras.md` |
| 검증 기록 | `04_verify/02_screen/32-markdown-wiki-extras.md` |
| 이후 변경 | `34-wiki-list-screens`(옛 템플릿 목록·보기·작성 화면을 React `/app/templates`로 바꾸고 JSP 삭제, 템플릿 목록 API에 `createdAt`, `markdown/api.sh`의 옛 템플릿 목록 확인을 이동 확인으로), `47-legacy-wiki-removal`(옛 리비전·내보내기·템플릿 경로 삭제, 옛 주소는 React로 이동), `58-editor-view-modes`(전체 화면 편집에도 보기 방식, 미리보기 높이를 편집기와 같게), `59-diagram-zoom`(HTML 저장에서 화면 전용 크게 보기 버튼·말풍선을 뺌), `81-template-edit`(템플릿 고치기 API `PUT`, 목록·보기 응답에 `canEdit`) |

## 사용자 결정 (2026-11-25)
- **내보내기의 Mermaid는 그림으로**: HTML 저장은 브라우저가 화면에 그린 본문(Mermaid SVG·이미지 포함)을 파일 하나로 만들어 내려받는다. PDF는 브라우저 인쇄의 "PDF로 저장". 서버에 새 도구(헤드리스 브라우저 등)를 넣지 않는다(옛 서버 PDF는 wkhtmltopdf·고정 경로라 Docker에서 동작하지 않음)
- **템플릿은 마크다운 템플릿을 새로**: 템플릿에 형식 값을 두고, 작성 화면에서 고르고, 쓰던 문서를 템플릿으로 저장한다. 옛 템플릿(옛 태그)은 8-1 변환기에서 함께 변환

## 범위
### A. 첨부·이미지 (서버 + 화면)
- `POST /api/uploads`(multipart `file`, XHR/fetch + CSRF 헤더): 옛 임시 첨부와 같은 검사(`FileUploader.uploadTempFile`, 허용 확장자·크기 `file.maxSize`)로 임시 폴더에 저장하고 `WE_FILE`(올린 사람)에 넣는다. 응답 `{name, saveName, size, image, url}`
- 본문에 넣는 주소는 **저장 이름 기반 `/api/files/{saveName}`** 하나다. 저장 전에는 올린 사람의 임시 파일, 저장 뒤에는 그 위키의 첨부를 가리킨다. 서버는 원문의 주소를 고치지 않는다(원문 보존)
- 작성·수정 API에 `uploads`(저장 이름 목록): 서버가 올린 사람의 임시 파일인지 확인하고, 실제 폴더로 옮겨 `WE_WIKI_FILE`(그 리비전)에 넣고 임시 행을 지운다
- `GET /api/files/{saveName}`: 위키 첨부면 그 위키 조회 권한(R-043), 임시 파일이면 올린 사람만. 이미지(png·jpg·jpeg·gif·bmp)만 그 형식으로 바로 보이고, 나머지(HTML·SWF 포함)는 `application/octet-stream` 내려받기. 모두 `X-Content-Type-Options: nosniff`, `Content-Security-Policy: sandbox`
- `GET /api/wikis/{idx}/files`(조회 권한): 지금 리비전 첨부 목록. `DELETE /api/wikis/{idx}/files/{fileIdx}`(수정 권한, 다른 위키의 첨부는 404): 사용 안 함
- 화면: 편집기 툴바 "첨부"(파일 고르기), 편집기에 끌어 놓기·붙여 넣기. 이미지는 `![이름](/api/files/…)`, 그 밖은 `[이름](/api/files/…)`를 커서 자리에 넣는다. 보기 화면 아래 첨부 목록(내려받기, 수정 권한이면 삭제)

### B. 템플릿
- Flyway `V4__template_format.sql`: `WE_TEMPLATE.WE_TEMPLATE_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER'`. 엔티티(`WeTemplate`)에 넣지 않는다(`WE_WIKI_FORMAT`과 같은 이유). 옛 템플릿 목록 쿼리(`WikiManage.getWeTemplateIdx`·`getWeTemplateList`)와 옛 템플릿 불러오기는 `GLIDER`만
- `GET /api/markdown/templates`(목록: 번호·이름·작성자·지울 수 있는지), `GET /api/markdown/templates/{idx}`(원문), `POST /api/markdown/templates`({name, markdown}), `DELETE /api/markdown/templates/{idx}`(작성자·관리자, 옛 삭제와 같은 기준)
- 화면: 작성·수정 화면 "템플릿" 메뉴(고르면 본문에 넣음, 쓴 내용이 있으면 확인), "템플릿으로 저장"(이름 입력), 자기 템플릿 지우기

### C. 내보내기·전체 화면
- 보기 화면 "HTML 저장": 화면에 그린 본문(Mermaid SVG 포함)을 복제하고, 같은 출처 이미지(`/api/files/…`)는 data URI로 바꿔 넣고, 본문 CSS와 제목을 넣은 HTML 파일 하나를 내려받는다(파일 이름은 제목). 스크립트는 넣지 않는다
- "인쇄·PDF": 브라우저 인쇄(인쇄용 CSS, 동작·목차·댓글 숨김)
- "전체 화면": 보기는 본문을 브라우저 전체 화면(Fullscreen API), 작성·수정은 편집기·미리보기를 화면 전체로(Esc 또는 버튼으로 돌아옴)

### D. 하위 글
- 작성 API에 `parentIdx`: 부모가 같은 공간의 사용 중인 위키인지 서버가 확인(R-043). 위치 계산은 옛 하위 글 저장과 같다(글타래 = 부모의 `WE_WIKI_PARENT_IDX`, 다음 형제 자리 `getMinDepthIdx`가 있으면 그 뒤를 한 칸씩 밀고, 없으면 끝 `getMaxDepthIdx`, 깊이 = 부모 + 1). 글타래 맨 위 글을 `FOR UPDATE`로 잠가 동시에 만들 때 순서가 꼬이지 않게 한다
- 옛 주소 `GET /wiki/new/{spaceIdx}/{parentIdx}` → `/app/spaces/{spaceIdx}/wikis/new?parent={parentIdx}`(옛 하위 글 편집기 화면 본문은 지운다. `POST /wiki/sub/{parentIdx}`는 남김, 8-1 뒤 정리)
- 보기 화면 "하위 글 쓰기"(수정 권한). 작성 화면은 부모 제목을 보여 준다

### E. 리비전 목록·비교·되돌리기 (마크다운 문서)
- `GET /api/wikis/{idx}/revisions`(조회 권한): 지금 본 + 백업(`WE_WIKI_BAK`, 리비전마다 마지막 백업) — 리비전·제목·수정한 사람·날짜·사유·형식
- `GET /api/wikis/{idx}/revisions/{rev}`(조회 권한): 그 리비전의 제목·형식·원문(마크다운이면)·html(서버 렌더링)
- `POST /api/wikis/{idx}/revisions/{rev}/restore`({baseRevision}, 수정 권한·잠금 검사): 그 리비전의 제목·원문으로 새 리비전을 만든다(마크다운 리비전만, 태그는 지금 것 유지). 리비전 충돌은 409
- 화면 `/app/wikis/:wikiIdx/revisions`: 목록, 두 리비전 고르기 → 원문 줄 단위 비교(추가·삭제 표시, 비교 함수는 직접 만든 LCS, 새 패키지 없음), 리비전 보기, 되돌리기(확인)
- 옛 주소: 마크다운 문서의 `GET /wiki/engine/{idx}`·`/wiki/diff/…` → React 리비전 화면. 옛 되돌리기 `POST /wiki/replace/…`는 마크다운 문서면 거절(옛 엔진이 마크다운 원문을 옛 방식으로 다루지 않게)

### F. 도구·문서
- `99_toolchain/browser` 단계 `markdown`에 첨부(이미지 올려 본문에 넣고 보기에서 보임), 템플릿, 하위 글, 리비전 비교·되돌리기, HTML 저장(내려받은 파일에 SVG·data URI)
- `99_toolchain/permission/write.sh`: 업로드·파일·첨부·템플릿·리비전 API 행(남의 임시 파일 404, 볼 수 없는 위키 첨부 403, HTML 첨부는 내려받기)
- `99_toolchain/markdown/api.sh`: 옛 주소 이동(하위 글·리비전), 첨부 흐름, 템플릿 형식 분리
- `runtime-architecture.md`(마크다운 위키: 첨부·템플릿·하위 글·리비전), `api-conventions.md`, `schema-management.md`(V4), `regression_verification.md`(F19), CLAUDE.md(필요하면), 대장·로드맵

## 제외
- 옛 템플릿·옛 문서 변환(8-1, R-017), 공간 메인·목록 화면(9단계), 옛 서버 PDF 내보내기 수리, 리비전 되돌리기의 태그 복원
- 화면 편집 보조 모드(필요할 때)

## 완료 기준
- `mvn test` 실패 0(자바: 업로드 이름·종류 판정, 하위 글 위치, 리비전 비교 입력 검사 등 / 화면: 첨부 넣기 명령, 줄 비교, 템플릿·리비전 화면)
- 권한 행렬·F19·브라우저 6단계 통과, 콘솔 오류 0
- 첨부 주소가 저장 전(올린 사람만)·저장 뒤(조회 권한) 모두 열리고, HTML 첨부는 화면에서 실행되지 않는다
- 옛 편집기의 템플릿 목록에 마크다운 템플릿이 섞이지 않는다
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: V4, 업로드·파일·첨부, 템플릿, 하위 글, 리비전, 옛 주소, 단위 테스트
- [x] 2. 화면: 첨부·끌어 놓기, 템플릿, HTML 저장·전체 화면, 하위 글, 리비전 화면, 화면 테스트
- [x] 3. 도구(브라우저·권한 행렬·api.sh)
- [x] 4. 검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·마이그레이션·화면 |
| B3 | 바꾼 컨트롤러 경로, `getRealPath` 금지 |
| S1·S4 | 옛 화면에서 React로 가는 링크(하위 글·리비전) |
| F2 | 옛 형식 문서 작성·수정·첨부(옛 경로 그대로) |
| F3 | 리비전 기록·되돌리기(옛 형식 문서는 옛 화면) |
| F11·F12·F15 | 새 API 401·JSON·CSRF(업로드 multipart 포함) |
| F16 | 파일·첨부·템플릿·리비전 권한 |
| F18 | React 라우트 |
| F19 | 마크다운 화면 |

## 위험
- 업로드 주소가 저장 이름(시각 기반 숫자)이라 추측할 수 있다 → 열 때마다 권한을 검사한다(이름만으로 열리지 않음)
- 이미지가 아닌 첨부(HTML·SWF 허용 확장자)를 바로 보여 주면 같은 출처 XSS → 항상 내려받기 + `sandbox`
- 저장하지 않고 떠나면 임시 파일이 남는다(옛 편집기와 같음)
- HTML 저장 파일은 이미지를 data URI로 넣어 커질 수 있다

## 진행 메모 (구현 중 정한 것)
- 첨부 주소를 저장 이름 하나로 정했다. 임시 첨부 번호(`WE_FILE_IDX`)로 하면 저장 때 원문의 주소를 바꿔야 하고(원문 보존 위반), MySQL 5.7은 다시 띄우면 지운 최대 번호를 다시 쓸 수 있어 번호가 겹친다. 저장 이름은 `WE_WIKI_FILE`에도 복사되어 마이그레이션이 필요 없다.
- 저장할 때 임시 파일은 옮기지 않고 복사한다(저장이 롤백되면 임시 행이 되살아나므로 파일도 남아야 함). 옛 저장과 같다.
- 화면은 이번에 올린 저장 이름 중 저장 시점의 본문에 남은 것만 `uploads`로 보낸다(올렸다가 지운 것은 붙이지 않음).
- 하위 글의 자리 계산은 옛 쿼리를 그대로 쓰지 않고 `MarkdownWiki.xml`에 같은 계산으로 다시 썼다(옛 DAO는 `WeWiki`를 고쳐 가며 계산). 동시에 만들 때 순서가 겹치지 않게 글타래 맨 위 글을 잠근다.
- 리비전 비교는 화면에서 한다(원문 두 개를 받아 줄 LCS). 서버의 옛 `DiffEngine`은 옛 태그 HTML용이라 쓰지 않았다.
- 검증에서 읽을 수 없는 이미지 업로드가 500인 것을 찾아 400으로 고쳤다(옛 업로더의 썸네일 만들기, 검증 기록 "고친 것").
- 브라우저 도구 밖 curl은 Windows 프로그램이라 `-F file=@경로`에 `cygpath -m`을 쓴다.
