# 81. 템플릿 수정 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-082 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-10) |
| 상태 | 완료 (2026-12-10) |
| 선행 작업 | `32-markdown-wiki-extras`(마크다운 템플릿 API), `34-wiki-list-screens`(템플릿 목록·보기·새 템플릿 화면) |
| 작성일 | 2026-12-10 |
| 구현 기록 | `03_build/02_screen/81-template-edit.md` |
| 검증 기록 | `04_verify/02_screen/81-template-edit.md` |

## 사용자 요구·결정 (2026-12-10)
- "개선보고서 탬플릿은 어떻게 수정할 수 있어 ?" → 지금은 수정 기능이 없음(목록·보기·만들기·지우기만). 새로 저장하고 옛 것을 지우는 방법과 수정 기능 추가 안을 설명.
- "수정 기능 넣는 걸로 진행해줘".

## 범위
- 서버
  - `PUT /api/markdown/templates/{templateIdx}` `{name, markdown}` → `{templateIdx}`. 만들기와 같은 검사(이름 1~100자, 본문 비지 않음·길이 한도). 없거나 지운 것이면 404, 작성자·등급 9가 아니면 403.
  - `MarkdownTemplateService.update`, `canEdit`(지우기와 같은 기준), `MarkdownWikiDao.updateTemplate`, `MarkdownWiki.updateTemplate`(이름·원문·`WE_UPD_USER`·`WE_UPD_DATE`, 형식 `MARKDOWN`·사용 `Y`만).
  - 목록 항목과 보기 응답에 `canEdit`(보기 응답에는 `canDelete`도) 추가. 화면이 목록을 다시 읽지 않고 보기 응답으로 단추를 정한다.
- 화면
  - 새 경로 `/app/templates/:templateIdx/edit`(지연 로딩). `TemplateNewPage`의 편집기·미리보기를 공용 부품으로 묶어 새 템플릿과 수정이 같이 쓴다. 수정은 저장된 이름·원문을 채워 시작하고, 저장하면 보기로 간다. 권한이 없으면 안내만.
  - 템플릿 보기의 "수정" 단추, 목록의 "수정" 단추(`canEdit`일 때).
  - 위키 편집기의 템플릿 창은 그대로(넣기·지우기·지금 본문을 템플릿으로 저장).
- 시험·도구: 화면 테스트(`ListPages.test.tsx`), 자바 단위 테스트(`MarkdownTemplateService` 검사·권한), 권한 도구 `permission/write.sh`에 수정 API 2행(남의 것 403·자기 것 200).
- 기획 문서: `api-conventions.md` 템플릿 표, `permission-matrix.md`, `runtime-architecture.md` 화면 표, `code-map.md` 템플릿 행. 새 화면 파일이 생기면 코드 목록 다시 만들기.

## 전제
- 템플릿은 쓸 때 본문에 복사되므로 이미 쓴 위키는 바뀌지 않는다.
- 동시에 두 사람이 고치면 나중 저장이 이긴다(템플릿은 리비전이 없고 고치는 사람이 작성자·관리자로 좁다). 리비전 검사는 넣지 않는다(관례 기본값, 남은 위험에 적음).
- 이름 중복은 지금처럼 허용한다.
- 옛 형식(`GLIDER`) 템플릿은 API에 보이지 않아 고칠 수 없다(지금과 같음).

## 회귀 범위 (`10_test/regression_verification.md`)
- B4(자바·화면 전체), B2(다시 빌드·기동), B3는 해당 없음(지우는 코드 없음).
- 권한 도구 `bash sdd/99_toolchain/permission/write.sh`(템플릿 절 포함 전체), 마크다운 API `bash sdd/99_toolchain/markdown/api.sh`(템플릿 저장·목록·원문).
- 눈으로: 개선 보고서 템플릿 수정 화면(Playwright MCP, 진단용).

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-082-AC1 | 작성자·관리자는 템플릿 보기·목록의 "수정"으로 이름·원문을 고쳐 저장하고, 보기에 고친 내용이 보인다 | 화면 테스트, 브라우저 |
| R-082-AC2 | 남의 템플릿 수정 API는 403, 없는 템플릿은 404, 빈 이름·빈 본문은 400 | 자바 단위 테스트, `write.sh` |
| R-082-AC3 | 권한이 없으면 화면에 "수정" 단추가 없고, 수정 주소로 들어와도 안내만 보인다 | 화면 테스트 |
| R-082-AC4 | 기존 템플릿 기능(목록·보기·만들기·지우기·편집기 넣기) 그대로 | 화면 테스트, `markdown/api.sh`, `write.sh` |
| R-082-AC5 | B4 실패 0, 기획 문서·코드 목록 갱신, `--check` 2개 | B4, `--check` |

## 실행 체크리스트
- [x] 대장 등록
- [x] 서버(서비스·DAO·매퍼·컨트롤러)와 자바 테스트
- [x] 화면(공용 편집 부품·수정 화면·단추)과 화면 테스트
- [x] 권한 도구·기획 문서·코드 목록
- [x] B4·기동·도구·브라우저 확인
- [x] 기록·커밋·푸시

## 현재 메모
- 구현·검증 끝. B4 자바 175·화면 162 실패 0, `template-edit.sh` OK 19·!! 0.
- 권한 도구 `all.sh` 전체는 시드 DB가 전제라 돌리지 않고, 더한 2행과 같은 요청을 새 도구 `markdown/template-edit.sh`(스스로 정리)로 확인했다.
- 32·34의 02_plan·03_build 헤더에 `이후 변경`(81: 수정 API·화면)을 단다.
