-- 로컬 개발 전용 계정. 운영 환경에서 쓰지 말 것.
-- 비밀번호는 모두 taswiki1234
-- WE_USER_PWD = SecretKeyPBECipher.setUserPassword('taswiki1234', WE_USER_KEY)
-- 관리자는 1번 사용자여야 한다(기본 데이터가 1번 사용자를 참조). 운영 DB에서는 InitialAdminCreator가 같은 모양으로 만든다(R-023).
-- 03-base-data.sql(data_insert.sql)이 1번 사용자를 참조하므로 그보다 먼저 실행해야 한다.
SET NAMES utf8;

INSERT INTO we_user (WE_USER_IDX, WE_USER_ID, WE_USER_NAME, WE_USER_NICK, WE_USER_KEY, WE_USER_PWD, WE_USER_AUTH_YN, WE_USER_JOIN_DATE, WE_USER_AUTH_DATE) VALUES
  (1, 'admin@taswiki.local', '어드민',     'ADMIN',  'taswiki-local-dev-key', 'gHvnq6nKvvqDuATPEASpdQ==', 'Y', NOW(), NOW()),
  (2, 'user@taswiki.local',  '테스트사용자', 'tester', 'taswiki-local-dev-key', 'gHvnq6nKvvqDuATPEASpdQ==', 'Y', NOW(), NOW());

INSERT INTO we_profile (WE_USER_IDX, WE_USER_EMAIL, WE_USER_SITE, WE_AWAY_YN, WE_GRADE, WE_TECH_YN, WE_POINT, WE_VISIT_DATE, WE_INS_DATE, WE_NOTI_CHECKED) VALUES
  (1, 'admin@taswiki.local', 'http://localhost', 'N', 9, 'Y', 1, NOW(), NOW(), 'Y'),
  (2, 'user@taswiki.local',  NULL,               'N', 1, 'N', 1, NOW(), NOW(), 'Y');
