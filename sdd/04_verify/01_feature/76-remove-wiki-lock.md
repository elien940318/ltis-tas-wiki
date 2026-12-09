# 76. 위키 잠금 기능 삭제 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-077 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/76-remove-wiki-lock.md` |
| 구현 | `03_build/01_feature/76-remove-wiki-lock.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위
- B4, B2(V14 적용·화면 빌드), 마크다운 위키 수정과 잠금 API(curl, 권한 도구 `write.sh`의 바꾼 2행과 같은 요청), 관리자 상태 목록(단위 테스트).
- 제외: `permission/all.sh` 전체. 시드 상태(회원 1·2, 공간 1) 백업이 전제인데 개발 DB에 남기기로 한 시험 데이터가 있다.

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| 참조 | `src/main`·`src/test`·`frontend/src`에서 `isProtected`·`canEditProtected`·`updateWikiProdectStatus`·`lockWiki`(화면)·`locked`·`canManage`(위키) 검색 | 남은 참조 없음 |
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | `Tests run: 172, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  159 passed (159)`, `BUILD SUCCESS` (자바는 잠금 판정 1건을 지워 173 → 172) |
| B2 | `docker compose restart app` | `Migrating schema `glider` to version "14 - remove wiki lock"`, `Successfully applied 1 migration … now at version v14`, `Started TasWikiApplication`, healthy |
| V14 | 적용 전 `select … where we_wiki_protect='2'` / 적용 뒤 count | 전 3건(23·775·778) / 뒤 `0` |
| 보기 응답 | 등급 1 `user`로 `GET /api/wikis/{23,775,778}` | `canEdit True`, `locked`·`canManage` 키 없음 |
| 수정 | 등급 1 `user`, 775에 옛 리비전으로 `PUT /api/wikis/775` | `409` `CONFLICT`(잠금 403이 아니라 리비전 검사까지 감) |
| 잠금 API | `PUT /api/wikis/775/protect` | `404` |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.
- DB 백업: 세션 임시 폴더 `before-r077.sql`(V14 적용 전).

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-077-AC1 | 통과 | 화면 코드 삭제, `WikiPages.test.tsx`(잠금 버튼 없음), B4 |
| R-077-AC2 | 통과 | 잠금 API 404, 등급 1 `canEdit True`·수정 409 |
| R-077-AC3 | 통과 | V14 뒤 0건, `AdminContentServiceTest`(코드 2 → 400)·`AdminPages.test.tsx`(보호 선택지 없음) |
| R-077-AC4 | 통과 | B4, `--check` |

## 남은 위험
- `permission/all.sh` 전체는 돌리지 않았다. 다음에 시드 상태 DB에서 돌리면 바꾼 2행의 기대값(404·409)을 확인한다.
- 개발 DB의 시험 안내 문서(74 "00 시험 계정과 권한 안내")에는 "잠긴 문서 수정" 문구가 남아 있다(시험 데이터, 도구는 고침).

## 배포
- 배포 환경이 없어 배포하지 않음.
