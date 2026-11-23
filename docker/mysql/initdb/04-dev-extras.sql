-- 로컬 개발 전용 추가 데이터. 기본 데이터(03-base-data.sql) 다음에 실행된다.
SET NAMES utf8;

-- 테스트 사용자를 기본 그룹에 넣는다. 관리자 승인(AdminUserServiceImpl.approveUser) 때 하는 일과 같다.
-- 관리자(1번)는 기본 데이터에 이미 들어 있다.
INSERT INTO we_group_user (WE_GROUP_IDX, WE_USER_IDX, WE_USE_YN, WE_INS_DATE, WE_INS_USER) VALUES (1, 2, 'Y', NOW(), 1);
