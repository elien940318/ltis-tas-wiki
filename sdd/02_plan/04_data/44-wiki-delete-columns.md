# 44. 위키 삭제 표시를 기존 사용 여부로 되돌리고 지운 회원·시각만 남김 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-051 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `43-author-wiki-delete`(V7 삭제 플래그) |
| 작성일 | 2026-11-26 |
| 구현 기록 | `03_build/04_data/44-wiki-delete-columns.md` |
| 검증 기록 | `04_verify/04_data/44-wiki-delete-columns.md` |

## 사용자 결정 (2026-11-26)
- 43에서 만든 삭제 플래그 `WE_DEL_YN`은 **없앤다.** 삭제는 원래 있던 `WE_USE_YN`(사용 여부, 지우면 `N`)과 보호 코드 `9`(관리자 삭제)로 나타낸다. **지운 회원(`WE_DEL_USER`)·시각(`WE_DEL_DATE`)만 추가**로 남긴다
- 배경: 원래도 삭제는 행을 지우지 않고 `WE_USE_YN='N'`으로 바꿨다(43 직후 확인). 없던 것은 지운 사람·시각(수정자·수정일에 덮어씀)이다

## 범위
- Flyway `V8__drop_wiki_del_yn.sql`: `WE_WIKI.WE_DEL_YN` 삭제(V7은 고치지 않는다). 지운 회원·시각은 V7이 채운 값 그대로
- 삭제 UPDATE(`AdminManage.updateWeWikiByAdmin`): `WE_USE_YN='N'`, 보호 코드 9, 지운 회원·시각. 이미 사용 안 함인 문서는 처음 기록을 그대로(`AND WE_USE_YN='Y'`)
- 관리자 삭제 이력(`deleted=true`): `WE_USE_YN='N' AND WE_WIKI_PROTECT='9'`(공간 삭제로 숨은 위키는 보호 코드가 그대로라 빠진다). 보통 목록은 `WE_USE_YN='Y'`
- 권한 시험 43 절 DB 확인을 바꾼 칸으로, 문서(`schema-management.md` V8, `runtime-architecture.md`, 회귀 F29, CLAUDE.md, 대장), 43 기록 헤더에 `이후 변경`, 시드 DB를 V8 뒤로(`seed44.sql`)

## 완료 기준
- `WE_WIKI`에 `WE_DEL_YN`이 없고 `WE_DEL_USER`·`WE_DEL_DATE`는 있다. 지우면 사용 안 함·보호 코드 9·지운 회원·시각이 적히고 조회에서 빠진다
- 관리자 삭제 이력에 지운 사람·시각이 나온다. 43의 권한(작성자·수정 권한·하위 글)은 그대로
- B4 실패 0, 권한 행렬 `!!` 0, 브라우저 `wikidelete`·`admin` FAIL 0

## 회귀 범위
B1·B2·B4, S1·S3(스키마·기동), F16(권한 행렬 전체), F29·F28(삭제·관리자 화면, 브라우저 `wikidelete`·`admin`), F21(위키 보기, `markdown`). B3: `WE_DEL_YN` 참조 0. 배포하지 않음

## 실행 체크리스트
- [x] V8·서버
- [x] 도구·문서
- [x] 검증
- [x] 기록·커밋·푸시
