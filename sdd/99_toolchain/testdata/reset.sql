-- 시험 데이터 정리 (R-079, 2026-12-10 sdd 78-organized-test-data). 개발 DB 전용. reset.sh가 부른다.
-- 기본공간(1번) 행과 회원·그룹·메뉴·설정은 남기고, 공간·위키·게시판과 거기에 딸린 행을 실제로 지운다.
-- 화면의 삭제(사용 안 함 표시)와 달리 행이 남지 않는다. 먼저 백업한다(README).
SET NAMES utf8;
SET FOREIGN_KEY_CHECKS = 0;

-- 위키와 딸린 행(모든 공간의 위키를 지운다. 기본공간 문서도 새로 만든다)
DELETE FROM we_wiki_tag;
DELETE FROM we_wiki_summary;
DELETE FROM we_wiki_link;
DELETE FROM we_wiki_log;
DELETE FROM we_wiki_note;
DELETE FROM we_wiki_agree;
DELETE FROM we_wiki_comment;
DELETE FROM we_wiki_file;
DELETE FROM we_wiki_bak;
DELETE FROM we_glider_backup;
DELETE FROM we_wiki;

-- 게시판, 즐겨찾기, 알림(알림 기능은 없고 테이블만 남아 있다), 저장 전 임시 첨부
DELETE FROM we_bbs_comment;
DELETE FROM we_bbs;
DELETE FROM we_favorite;
DELETE FROM we_alarm_info;
DELETE FROM we_user_alarm;
DELETE FROM we_file;

-- 기본공간을 뺀 공간과 공간 권한·가입·로고 행
DELETE FROM we_space_group WHERE WE_SPACE_IDX <> 1;
DELETE FROM we_space_user  WHERE WE_SPACE_IDX <> 1;
DELETE FROM we_space_join  WHERE WE_SPACE_IDX <> 1;
DELETE FROM we_space_image WHERE WE_SPACE_IDX <> 1;
DELETE FROM we_space       WHERE WE_SPACE_IDX <> 1;

-- 템플릿(새로 만드는 "개선 보고서"와 겹치지 않게)
DELETE FROM we_template;

SET FOREIGN_KEY_CHECKS = 1;

SELECT (SELECT COUNT(*) FROM we_space) AS spaces, (SELECT COUNT(*) FROM we_wiki) AS wikis,
       (SELECT COUNT(*) FROM we_bbs) AS posts, (SELECT COUNT(*) FROM we_user) AS users,
       (SELECT COUNT(*) FROM we_group_info WHERE WE_USE_YN = 'Y') AS `groups`;
