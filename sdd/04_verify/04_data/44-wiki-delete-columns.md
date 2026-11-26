# 44. 위키 삭제 표시를 기존 사용 여부로 되돌리고 지운 회원·시각만 남김 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-051 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/04_data/44-wiki-delete-columns.md` |
| 구현 | `03_build/04_data/44-wiki-delete-columns.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B4, S1·S3, F16, F29·F28·F21, B3). 사용자 DB를 V8 전(`backup44pre.sql`)·뒤(`backup44.sql`)로 백업했고, 시험은 V8 뒤 시드(`seed44.sql`, `seed43.sql`을 되돌린 뒤 기동해 V8 적용)에서, 끝나고 `backup44.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| S1·S3·B2 | `docker compose restart app`(사용자 DB, 시드 DB) | ✅ `Successfully applied 1 migration to schema \`glider\`, now at version v8`, `Started TasWikiApplication in 27.895 seconds`. `WE_WIKI`의 `WE_DEL%` 칸: `WE_DEL_USER,WE_DEL_DATE` |
| B4 | 컨테이너 `mvn test` | ✅ `Tests run: 139, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  15 passed (15)`·`Tests  86 passed (86)`, `BUILD SUCCESS`(43과 같은 기준선) |
| B3 | `src/main/java`·`src/main/resources/com`·`src/test`·`frontend/src`·`99_toolchain`에서 `del_yn` | ✅ 0건(마이그레이션 V7·V8만) |
| F16·F29 | `bash sdd/99_toolchain/permission/all.sh seed44.sql` | ✅ `OK` 180, `!!` 0. `43 지운 글 27 지운 회원=4 사용=N 보호=9 지운 시각 있음=1 / 하위 글 사용=Y 지운 회원=NULL / 편집자 번호=4`, `43 태그 사용=N`, `내 위키 목록에 지운 글: 0, 공간 트리에 지운 글: 0, 트리에 하위 글: 1, 검색: 0`, 삭제 이력 `"deletedByNick":"r043u4" "deletedAt":"2026-11-26 09:20:12"` |
| F29·F28·F21 화면 | 시드 DB에서 `wikidelete`, `admin`, `markdown`(각각 시드) | ✅ OK 5·8·15, 모두 FAIL 0, "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. wikidelete `DELETE 200`, `트리에 지운 글 0, 보기 API 404`, 관리자 삭제 이력 `"23 r051 내 글 기본공간 사용자 사용자 2026-11-26 09:21:00"`(404 응답 `GET /api/wikis/23`은 지운 뒤 일부러 확인) |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup44.sql` 복원 | ✅ `공간 3, 회원 3, V8` |

## 남은 위험
- 관리자가 상태를 "관리자삭제"(보호 코드 9)로만 바꾼 사용 중인 문서는 삭제 이력에 나오지 않는다(사용 여부가 Y). 삭제는 선택 삭제·삭제 버튼으로 한다
- 배포하지 않음
