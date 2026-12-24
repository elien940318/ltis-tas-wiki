# 94. SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-094 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-24) |
| 상태 | 완료 (2026-12-24) |
| 선행 작업 | `52`(V12, 마지막 테이블 변경), `76`(V14, 마지막 마이그레이션) |
| 작성일 | 2026-12-24 |
| 구현 기록 | `03_build/04_data/94-semu-menu-shared-sheets.md` |
| 검증 기록 | `04_verify/04_data/94-semu-menu-shared-sheets.md` |

## 목표
사내 DB에서 쓰던 테이블 3개를 이 위키 DB에도 같은 구조로 만든다. 사용자가 DDL과 조회 SQL을 찍은 그림 2장을 줬다.
- `WE_SEMU_MENU`: 메뉴 트리(메뉴 번호·이름·상위 메뉴·단계 코드·표시 순서와 여부·사용 여부)
- `WE_SEMU_MENU_WIKI`: 메뉴와 위키 문서(`WE_WIKI_IDX`)의 연결
- `SHARED_SHEETS`: 엑셀 공유(시트별 셀 데이터 JSON, 최종 수정, 편집 잠금)

테이블만 만든다. 읽고 쓰는 앱 코드(매퍼·API·화면)는 범위 밖이다.

## 결정
- **Flyway 새 파일 `V15__semu_menu_shared_sheets.sql`.** 스키마는 Flyway만 바꾼다(`schema-management.md`). 이미 커밋한 V 파일은 고치지 않는다.
- **구조는 그림 그대로.** 컬럼 이름(SEMU 테이블 2개는 대문자, `SHARED_SHEETS`는 소문자: `SELECT *` 결과의 키가 이 표기를 따른다), 형, NULL 허용, 기본값, 주석, 문자셋(SEMU 2개 `utf8mb4`, `SHARED_SHEETS` `utf8`)을 그대로 둔다. 테이블 이름은 이 저장소 규칙대로 DDL에서 대문자로 쓴다(`lower_case_table_names=1`이라 소문자로 저장되고 소문자로도 찾는다).
- **`WE_SEMU_MENU`의 기본 키는 처음부터.** 그림에서는 만든 뒤 `ALTER TABLE … ADD PRIMARY KEY(menu_id)`로 더했다. `WE_SEMU_MENU_WIKI`는 그림대로 키가 없다.
- **넣지 않는 것.** 그림의 메뉴 데이터 값(`INSERT`)과 조회 SQL에 든 사내 서버 주소는 공개 저장소에 넣지 않는다. `ENGINE = InnoDB`는 다른 V 파일과 같게 적는다(서버 기본값과 같음).
- `SHARED_SHEETS`는 R-087(엑셀 정보 저장, 접수)과 관련이 있다. R-087의 방식은 아직 정하지 않았다. 이 작업은 그 결정을 대신하지 않는다.

## 회귀 범위 (`10_test/regression_verification.md`)
- D2: 기존 개발 DB 재기동에서 V15 적용, 빈 DB 기동에서 V1~V15 적용.
- 세 테이블의 `SHOW CREATE TABLE`이 그림과 같다.
- 앱 코드가 바뀌지 않아 B4·응답 비교는 하지 않는다. 기동(B2)과 헬스 확인만 한다.

## 완료 기준
두 DB에서 V15가 적용되고 앱이 뜬다. 세 테이블의 구조가 그림과 같다.
