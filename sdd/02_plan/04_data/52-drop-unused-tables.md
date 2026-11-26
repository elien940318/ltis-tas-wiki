# 52. 쓰지 않는 테이블 삭제 (11단계 일부) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-029 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 11단계 DB 정리 중 "쓰지 않는 테이블 제거"(MySQL 8 전환은 나중) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `01-remove-redis`(알림), `11-remove-mail`(R-033), `13-remove-web-installer`(R-023), `47-legacy-wiki-removal`(옛 태그 파서) |
| 작성일 | 2026-11-26 |
| 구현 기록 | `03_build/04_data/52-drop-unused-tables.md` |
| 검증 기록 | `04_verify/04_data/52-drop-unused-tables.md` |

## 사용자 결정 (2026-11-26)
- 쓰지 않는 테이블 17개를 조사해 보고했다. 그중 **사용자 알림 관련은 남기고 나머지는 지운다.**
  - 남김(알림): `we_alarm_info`, `we_user_alarm`, `we_meta_info`(알림 종류 목록, 8행). `we_profile.WE_NOTI_CHECKED` 컬럼도 남긴다.
  - 원본 이력(`we_log`·`we_send_mail` 등)을 따로 백업하지 않고 지운다.
- **MySQL 8 전환은 그 뒤에 생각한다**(11단계의 나머지).
- `we_glider_backup`은 쓰지 않는 테이블이 아니라 사내 구축 때 변환기가 쓰는 테이블이라 남긴다(앞선 보고에서 "남겨야 함"으로 분류).

## 조사 결과
- 지울 13개. 외래 키는 없다(V1은 외래 키 없이 만듦).

| 테이블 | 원본 설명 | 코드 참조 |
|---|---|---|
| `we_send_mail` | 메일 전송 내역 | 없음(메일 기능 삭제 R-033) |
| `we_license` | 원본 라이선스 정보 | 없음(R-042) |
| `we_patch` | 패치 대상 파일 | 없음(R-042) |
| `we_banner` | 위키 배너 | 없음 |
| `we_function` | 위키 기능 목록 | 없음 |
| `we_markup_tag` | 위키 마크업 태그 정보 | 없음 |
| `we_log` | 사이트 로그 | 없음 |
| `we_user_job`·`we_user_position` | 직위·직급 코드 | 없음 |
| `we_install_user` | 설치 사용자 정보 | 쓰지 않는 엔티티 `WeInstallUser`만(R-023) |
| `we_bbs_attachment` | 게시판 첨부 매핑 | 쓰지 않는 엔티티 `WeBbsAttachment`만 |
| `we_wiki_viewer` | 위키 조회 사용자 | 쓰지 않는 엔티티 `WeWikiViewer`만 |
| `we_wiki_graph` | 위키 차트(옛 GRAPH 태그) | 채우던 옛 태그 파서는 47에서 지웠다. 남은 것은 마크다운 저장의 정리 쿼리(`WikiManage.delWeWikiGraph`)와 쓰지 않는 `CommonService.getWeWikiGraph`·엔티티 `WeWikiGraph`뿐이다 |

- 변환기(`converter/`)는 이 테이블들을 쓰지 않는다(`we_glider_backup`만).
- 개발 DB에서는 13개 모두 0행이다.

## 범위
- `V12__drop_unused_tables.sql`: 13개를 `DROP TABLE IF EXISTS`로 지운다. 사내 DB에 행이 있어도 지운다(사용자 결정).
- 코드
  - 엔티티 `WeInstallUser`·`WeBbsAttachment`·`WeWikiViewer`·`WeWikiGraph`를 지운다(쓰는 곳 없음, 별칭 확인).
  - `MarkdownWikiService.update`의 `delWeWikiGraph` 호출, `WikiDao(Impl).delWeWikiGraph`, 매퍼 쿼리를 지운다.
  - `CommonService(Impl).getWeWikiGraph`를 지운다.
- 문서
  - `schema-management.md` 마이그레이션 표에 V11(50에서 빠뜨림)·V12를 넣는다.
  - `runtime-architecture.md` 기술 부채(알림 테이블은 사용자 결정으로 남김), 대장 R-029(테이블 정리 완료, MySQL 8은 나중), 로드맵 11단계, 회귀 F37.
  - 앞 작업 `이후 변경`: 47(옛 파생 데이터 정리 쿼리).

## 완료 기준
- V12가 개발 DB와 빈 DB(운영 이미지 확인 도구)에서 적용되고 13개 테이블이 없다. 알림 3개와 `we_glider_backup`은 남는다.
- 마크다운 위키 저장(수정·되돌리기)이 그대로 동작한다.
- 검증 결과: B4 실패 0, 권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0, 운영 확인 `!!` 0, 변환기 빌드 통과.

## 회귀 범위
- B1·B2·B3·B4, S4, F18·F19(마크다운 저장·리비전), F20(변환기 빌드), F11·F12, F13, F36(빈 DB 마이그레이션), 새 F37.
- 배포하지 않는다.

## 실행 체크리스트
- [x] V12와 코드 정리
- [x] 문서
- [x] 검증
- [x] 기록·커밋·푸시
