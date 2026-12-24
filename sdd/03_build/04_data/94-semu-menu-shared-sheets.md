# 94. SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-094 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `76`(V14) |
| 계획 | `02_plan/04_data/94-semu-menu-shared-sheets.md` |
| 검증 | `04_verify/04_data/94-semu-menu-shared-sheets.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- Flyway `V15__semu_menu_shared_sheets.sql`로 테이블 3개를 만든다. 구조는 사용자가 준 사내 DB DDL 그대로다.
- 데이터는 넣지 않는다. 이 테이블을 쓰는 앱 코드도 없다.

## 바꾼 것
| 대상 | 내용 |
|---|---|
| `WE_SEMU_MENU` | `MENU_ID VARCHAR(20)`(기본 키), `MENU_NM VARCHAR(100)`, `MENU_NO VARCHAR(4)`, `UP_MENU_ID VARCHAR(20)`, `MENU_LV_CD VARCHAR(1)`, `MENU_INDCT_SEQ BIGINT`, `MENU_INDCT_YN VARCHAR(1)`, `USE_YN VARCHAR(1)`. utf8mb4. 원래 DDL에서 나중에 `ALTER`로 더한 기본 키를 처음부터 넣었다 |
| `WE_SEMU_MENU_WIKI` | `MENU_ID VARCHAR(20)`, `WE_WIKI_IDX INT(7)`. 키 없음, utf8mb4 |
| `SHARED_SHEETS` | `sheet_id VARCHAR(50)`(기본 키), `sheet_data LONGTEXT NOT NULL`, `updated_at TIMESTAMP`(넣을 때·고칠 때 현재 시각), `updated_by VARCHAR(50)`, `is_locked TINYINT(1)`(기본 0), `locked_by VARCHAR(50)`, `locked_at TIMESTAMP NULL`. 컬럼 주석·테이블 주석 '엑셀공유'·utf8은 원래 DDL 그대로. 컬럼 이름은 원래대로 소문자 |
| 문서 | `schema-management.md`의 스크립트 표에 V15, `data-dictionary.md` "기타"에 세 테이블 |

## 원래 DDL과 다른 점
- 테이블 이름을 대문자로 썼다(이 저장소의 DDL 규칙). `lower_case_table_names=1`이라 소문자로 저장되고 어느 쪽으로도 찾는다.
- `ENGINE = InnoDB`를 적었다(서버 기본값과 같음).
- 그림의 메뉴 데이터(`INSERT`)와 조회 SQL에 든 사내 서버 주소는 공개 저장소에 넣지 않았다.
