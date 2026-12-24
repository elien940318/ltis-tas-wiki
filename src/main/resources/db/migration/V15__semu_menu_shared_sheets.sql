-- V15 SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블 (R-094, 2026-12-24, sdd 94-semu-menu-shared-sheets)
-- 사내 DB에서 쓰던 테이블 3개를 같은 구조로 만든다(사용자가 준 DDL). 컬럼·형·문자셋은 원래 DDL 그대로다.
-- 원래 DDL에서 나중에 ALTER로 더한 WE_SEMU_MENU의 기본 키(MENU_ID)는 처음부터 넣는다.
-- 테이블만 만든다. 이 테이블을 읽고 쓰는 앱 코드는 아직 없다. 데이터도 넣지 않는다.

-- 메뉴 트리: 메뉴 번호, 상위 메뉴, 단계 코드, 표시 순서·여부
CREATE TABLE WE_SEMU_MENU (
	MENU_ID VARCHAR(20) NOT NULL,
	MENU_NM VARCHAR(100),
	MENU_NO VARCHAR(4),
	UP_MENU_ID VARCHAR(20),
	MENU_LV_CD VARCHAR(1),
	MENU_INDCT_SEQ BIGINT,
	MENU_INDCT_YN VARCHAR(1),
	USE_YN VARCHAR(1),
	PRIMARY KEY (MENU_ID)
) ENGINE = InnoDB DEFAULT CHARACTER SET utf8mb4;

-- 메뉴와 위키 문서(WE_WIKI.WE_WIKI_IDX)의 연결
CREATE TABLE WE_SEMU_MENU_WIKI (
	MENU_ID VARCHAR(20),
	WE_WIKI_IDX INT(7)
) ENGINE = InnoDB DEFAULT CHARACTER SET utf8mb4;

-- 엑셀 공유: 시트마다 셀 데이터(JSON)와 편집 잠금
CREATE TABLE SHARED_SHEETS (
	sheet_id VARCHAR(50) NOT NULL COMMENT '시트 고유 식별자',
	sheet_data LONGTEXT NOT NULL COMMENT '셀 데이터 JSON',
	updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	updated_by VARCHAR(50) COMMENT '최종 수정자',
	is_locked TINYINT(1) DEFAULT 0 COMMENT '0:편집가능, 1:편집중',
	locked_by VARCHAR(50) DEFAULT NULL COMMENT '편집중인 사람',
	locked_at TIMESTAMP NULL DEFAULT NULL COMMENT '편집 시작 시간',
	PRIMARY KEY (sheet_id)
) ENGINE = InnoDB COMMENT = '엑셀공유' DEFAULT CHARACTER SET utf8;
