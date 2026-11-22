-- 로컬 개발 전용 추가 데이터. 기본 데이터(03-base-data.sql) 다음에 실행된다.
SET NAMES utf8;

-- 테스트 사용자를 기본 그룹에 넣는다. 회원 인증(LoginServiceImpl.updateUserAuth) 때 하는 일과 같다.
-- 관리자(1번)는 기본 데이터에 이미 들어 있다.
INSERT INTO we_group_user (WE_GROUP_IDX, WE_USER_IDX, WE_USE_YN, WE_INS_DATE, WE_INS_USER) VALUES (1, 2, 'Y', NOW(), 1);

-- 두 계정 모두 알림 종류 8가지(we_meta_info 1~8)를 받도록 설정한다.
-- 이 설정이 없으면 CommonServiceImpl.requestAlarmInfo()가 알림을 저장하지 않는다.
INSERT INTO we_user_alarm (WE_USER_IDX, WE_META_IDX, WE_USE_YN, WE_INS_DATE, WE_INS_USER) VALUES
  (1, 1, 'Y', NOW(), 1), (1, 2, 'Y', NOW(), 1), (1, 3, 'Y', NOW(), 1), (1, 4, 'Y', NOW(), 1),
  (1, 5, 'Y', NOW(), 1), (1, 6, 'Y', NOW(), 1), (1, 7, 'Y', NOW(), 1), (1, 8, 'Y', NOW(), 1),
  (2, 1, 'Y', NOW(), 2), (2, 2, 'Y', NOW(), 2), (2, 3, 'Y', NOW(), 2), (2, 4, 'Y', NOW(), 2),
  (2, 5, 'Y', NOW(), 2), (2, 6, 'Y', NOW(), 2), (2, 7, 'Y', NOW(), 2), (2, 8, 'Y', NOW(), 2);
