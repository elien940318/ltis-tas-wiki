-- V12 쓰지 않는 테이블 삭제 (R-029 11단계 일부, 2026-11-26, sdd 52-drop-unused-tables)
-- 사용자 결정: 사용자 알림 관련(WE_ALARM_INFO·WE_USER_ALARM·WE_META_INFO, WE_PROFILE.WE_NOTI_CHECKED)은 남기고 나머지는 지운다.
-- 원본 이력(WE_LOG·WE_SEND_MAIL 등)은 따로 백업하지 않는다. 옛 위키 변환기의 WE_GLIDER_BACKUP은 사내 구축 때 쓰므로 남긴다.
-- 외래 키는 없다(V1). 없는 DB에서도 실패하지 않게 IF EXISTS로 지운다.

DROP TABLE IF EXISTS WE_SEND_MAIL;      -- 메일 전송 내역 (메일 기능 삭제, R-033)
DROP TABLE IF EXISTS WE_LICENSE;        -- 원본 라이선스 정보 (R-042)
DROP TABLE IF EXISTS WE_PATCH;          -- 원격 패치 대상 파일 (R-042)
DROP TABLE IF EXISTS WE_BANNER;         -- 위키 배너 (원본에도 쓰는 코드 없음)
DROP TABLE IF EXISTS WE_FUNCTION;       -- 위키 기능 목록 (원본에도 쓰는 코드 없음)
DROP TABLE IF EXISTS WE_MARKUP_TAG;     -- 위키 마크업 태그 정보 (원본에도 쓰는 코드 없음)
DROP TABLE IF EXISTS WE_LOG;            -- 사이트 로그 (원본에도 쓰는 코드 없음)
DROP TABLE IF EXISTS WE_USER_JOB;       -- 직위 코드 (원본에도 쓰는 코드 없음)
DROP TABLE IF EXISTS WE_USER_POSITION;  -- 직급 코드 (원본에도 쓰는 코드 없음)
DROP TABLE IF EXISTS WE_INSTALL_USER;   -- 설치 사용자 정보 (웹 인스톨러 삭제, R-023)
DROP TABLE IF EXISTS WE_BBS_ATTACHMENT; -- 게시판 첨부 매핑 (게시판에 첨부 기능 없음)
DROP TABLE IF EXISTS WE_WIKI_VIEWER;    -- 위키 조회 사용자 (쓰는 코드 없음)
DROP TABLE IF EXISTS WE_WIKI_GRAPH;     -- 옛 GRAPH 태그 차트 데이터 (옛 태그 파서 삭제, 47)
