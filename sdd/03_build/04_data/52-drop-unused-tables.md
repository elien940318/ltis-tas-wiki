# 52. 쓰지 않는 테이블 삭제 (11단계 일부) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-029 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `01-remove-redis`, `11-remove-mail`, `13-remove-web-installer`, `47-legacy-wiki-removal` |
| 계획 | `02_plan/04_data/52-drop-unused-tables.md` |
| 검증 | `04_verify/04_data/52-drop-unused-tables.md` |
| 날짜 | 2026-11-26 |

## 결과 요약
사용자 결정대로 쓰지 않는 테이블 중 알림 관련 3개를 뺀 13개를 Flyway V12로 지웠다. 그 테이블만 가리키던 코드(엔티티 4개, 차트 정리 쿼리)도 지웠다. 테이블은 44개에서 31개가 됐다. MySQL 8 전환은 사용자가 나중에 정한다.

## 내용
| 대상 | 내용 |
|---|---|
| `db/migration/V12__drop_unused_tables.sql`(새) | `DROP TABLE IF EXISTS` 13개: `WE_SEND_MAIL`·`WE_LICENSE`·`WE_PATCH`·`WE_BANNER`·`WE_FUNCTION`·`WE_MARKUP_TAG`·`WE_LOG`·`WE_USER_JOB`·`WE_USER_POSITION`·`WE_INSTALL_USER`·`WE_BBS_ATTACHMENT`·`WE_WIKI_VIEWER`·`WE_WIKI_GRAPH`. 외래 키는 없다. 원본 이력은 백업하지 않는다(사용자 결정) |
| 남긴 것 | 알림 `WE_ALARM_INFO`·`WE_USER_ALARM`·`WE_META_INFO`(8행), `WE_PROFILE.WE_NOTI_CHECKED`(사용자 결정). 변환기의 `WE_GLIDER_BACKUP`(사내 구축 때 사용) |
| 지운 엔티티 | `web/domain/WeInstallUser`·`WeBbsAttachment`·`WeWikiViewer`·`WeWikiGraph`(쓰는 곳 없음, MyBatis 별칭 없음) |
| 차트 정리 쿼리 | `MarkdownWikiService.update`의 `wikiDao.delWeWikiGraph` 호출, `WikiDao(Impl).delWeWikiGraph`, `WikiManage.delWeWikiGraph`. 채우던 옛 태그 파서는 47에서 지웠다 |
| `CommonService(Impl).getWeWikiGraph` | 지웠다(쓰는 곳 없음) |

## 문서
- `schema-management.md` 마이그레이션 표: V11(50에서 빠뜨림)·V12.
- `runtime-architecture.md` 기술 부채(알림 테이블은 사용자 결정으로 남김).
- 대장 R-029(결정·진행), 로드맵 11단계, `sdd/README.md`, 회귀 F37.
- 앞 작업 `이후 변경`: 47.

## 메모
- R-029에 적혀 있던 `WE_USER_AUTH` 컬럼(인증 코드) 정리는 이번 범위(테이블)가 아니라 남겼다.
- 단위 테스트 수는 그대로다(153). 지운 코드를 시험하던 테스트는 없었다.
