# 81. 템플릿 수정 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-082 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/81-template-edit.md` |
| 검증 기록 | `04_verify/02_screen/81-template-edit.md` |
| 작성일 | 2026-12-10 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `MarkdownTemplateService` | `update(user, templateIdx, name, markdown)`: 없거나 지운 것 404(`get`), `canEdit` 아니면 403, 이름 `cleanName`·원문 `checkMarkdown`(만들기와 같은 검사, 만들기에서 떼어 냄), 바뀐 행이 0이면 404. `canEdit`는 `canDelete`와 같은 기준(작성자·등급 9). 클래스 Javadoc에 81 한 줄 |
| `MarkdownWikiDao`·`MarkdownWiki.xml` | `updateTemplate`: 이름·원문·`WE_UPD_USER`·`WE_UPD_DATE`. 조건에 `WE_USE_YN='Y'`·`WE_TEMPLATE_FORMAT='MARKDOWN'`(지운 것·옛 형식은 안 바뀜) |
| `MarkdownTemplateApiController` | `PUT /api/markdown/templates/{templateIdx}` `{name, markdown}` → `{templateIdx}`. 목록 항목에 `canEdit`, 보기 응답에 `canEdit`·`canDelete` |
| `MarkdownTemplateServiceTest`(새) | 고치기 권한(작성자·관리자·남·작성자 없음·비로그인), 이름 검사(공백 지움·빈 이름·101자), 원문 검사(빈 본문·길이 한도 초과) 3건 |
| `frontend/src/api/wiki.ts` | `updateTemplate`, `TemplateSummary.canEdit`, `TemplateDetail.canEdit`·`canDelete` |
| `frontend/src/pages/TemplateNewPage.tsx` | 편집기·미리보기·저장을 공용 `TemplateForm`으로 묶고 `TemplateNewPage`(새 템플릿)와 `TemplateEditPage`(수정, 저장된 이름·원문으로 시작, `canEdit`가 아니면 안내만)가 같이 쓴다. 저장하면 템플릿 쿼리를 다시 읽고 보기로 간다. 바꾼 것이 있을 때만 창 닫기 경고 |
| `frontend/src/App.tsx` | `/templates/:templateIdx/edit`(지연 로딩) |
| `frontend/src/pages/TemplatesPage.tsx` | 목록의 "{이름} 수정" 단추(`canEdit`), 보기의 "수정" 단추. 보기의 삭제 단추는 목록 API 대신 보기 응답의 `canDelete`로 |
| `ListPages.test.tsx` | 목록 수정 단추(남의 것 없음), 보기 수정·삭제 단추, 남의 템플릿 보기엔 단추 없음, 수정 화면(채워진 값·PUT 본문·CSRF 헤더·보기로 이동), 권한 없는 수정 주소는 안내만. 화면 테스트 3건 추가 |
| `99_toolchain/markdown/template-edit.sh`(새) | 고치기 API 19줄 확인, 만든 템플릿을 끝에 DB에서 지움 |
| `99_toolchain/permission/write.sh` | 템플릿 고치기 API 2행(viewer 403·editor 200) |
| 기획 문서 | `api-conventions.md`(PUT 행, 응답 필드), `permission-matrix.md`, `runtime-architecture.md` 화면 표, `code-map.md` 템플릿 행, `code-index.md`(다시 만듦) |
| 앞 작업 기록 | 32·34의 02_plan·03_build 헤더 `이후 변경`에 81 |

- 위키 편집기의 템플릿 창(넣기·지우기·지금 본문을 템플릿으로 저장)은 바꾸지 않았다.
- 개발 DB의 "개선 보고서" 템플릿(3번)은 고치지 않았다. 화면에서 수정 단추로 고칠 수 있다.
