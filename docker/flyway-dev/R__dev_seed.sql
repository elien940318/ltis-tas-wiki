-- 로컬 개발 전용 계정 (Flyway 반복 마이그레이션, R-039). 운영 DB에서 쓰지 말 것.
-- docker-compose.yml의 앱 서비스만 SPRING_FLYWAY_LOCATIONS로 이 폴더를 더한다. WAR에는 들어가지 않는다.
-- 이 파일을 고치면 Flyway가 다시 실행하므로 두 번 실행해도 결과가 같게 쓴다(이미 있으면 넣지 않음).
--
-- 비밀번호는 모두 taswiki1234
-- WE_USER_PWD = PasswordEncoder(DelegatingPasswordEncoder, BCrypt) 저장 값 (R-018, 2026-11-24. 전에는 회원별 키 WE_USER_KEY로 암호화한 값)
-- 이미 있는 행은 건드리지 않는다. Flyway 이전부터 있던 개발 DB의 계정은 V2__bcrypt_passwords가 변환한다
-- 관리자는 1번 사용자여야 한다(기본 데이터 V1이 1번 사용자를 참조). 운영 DB에서는 InitialAdminCreator가 같은 모양으로 만든다(R-023).
-- 이전 위치: docker/mysql/initdb/02-dev-users.sql, 04-dev-extras.sql (MySQL initdb, 2026-11-24까지)

INSERT INTO we_user (WE_USER_IDX, WE_USER_ID, WE_USER_NAME, WE_USER_NICK, WE_USER_PWD, WE_USER_AUTH_YN, WE_USER_JOIN_DATE, WE_USER_AUTH_DATE)
SELECT 1, 'admin@taswiki.local', '어드민', 'ADMIN', '{bcrypt}$2a$10$gQt5jS1QJRfQ7QsZ3.nIAuTqN7ZmnRE6vWYkGv1N.j5AB.O0tIv4m', 'Y', NOW(), NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM we_user WHERE WE_USER_IDX = 1);

INSERT INTO we_user (WE_USER_IDX, WE_USER_ID, WE_USER_NAME, WE_USER_NICK, WE_USER_PWD, WE_USER_AUTH_YN, WE_USER_JOIN_DATE, WE_USER_AUTH_DATE)
SELECT 2, 'user@taswiki.local', '테스트사용자', 'tester', '{bcrypt}$2a$10$gQt5jS1QJRfQ7QsZ3.nIAuTqN7ZmnRE6vWYkGv1N.j5AB.O0tIv4m', 'Y', NOW(), NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM we_user WHERE WE_USER_IDX = 2);

INSERT INTO we_profile (WE_USER_IDX, WE_USER_EMAIL, WE_USER_SITE, WE_AWAY_YN, WE_GRADE, WE_TECH_YN, WE_POINT, WE_VISIT_DATE, WE_INS_DATE, WE_NOTI_CHECKED)
SELECT 1, 'admin@taswiki.local', 'http://localhost', 'N', 9, 'Y', 1, NOW(), NOW(), 'Y'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM we_profile WHERE WE_USER_IDX = 1);

INSERT INTO we_profile (WE_USER_IDX, WE_USER_EMAIL, WE_USER_SITE, WE_AWAY_YN, WE_GRADE, WE_TECH_YN, WE_POINT, WE_VISIT_DATE, WE_INS_DATE, WE_NOTI_CHECKED)
SELECT 2, 'user@taswiki.local', NULL, 'N', 1, 'N', 1, NOW(), NOW(), 'Y'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM we_profile WHERE WE_USER_IDX = 2);

-- 테스트 사용자를 기본 그룹(1번)에 넣는다. 관리자 승인(AdminUserServiceImpl.approveUser) 때 하는 일과 같다.
-- 관리자(1번)는 기본 데이터에 이미 들어 있다. 관리자가 그룹에서 뺀 경우(WE_USE_YN='N' 행)도 건드리지 않는다.
INSERT INTO we_group_user (WE_GROUP_IDX, WE_USER_IDX, WE_USE_YN, WE_INS_DATE, WE_INS_USER)
SELECT 1, 2, 'Y', NOW(), 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM we_group_user WHERE WE_GROUP_IDX = 1 AND WE_USER_IDX = 2);
