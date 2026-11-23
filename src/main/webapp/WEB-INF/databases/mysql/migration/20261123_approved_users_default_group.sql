-- R-038: R-033(2026-11-23)의 관리자 승인이 회원을 기본 그룹에 넣지 않던 문제의 기존 DB 정리
-- 승인된 회원 중 기본 그룹(1번)에 행이 하나도 없는 회원을 넣는다. 입력자는 1번(관리자).
-- 관리자가 그룹에서 뺀 회원(WE_USE_YN='N' 행이 있음)은 건드리지 않는다.
-- 두 번 실행해도 결과가 같다. 새 DB(data_insert.sql)에는 승인한 회원이 없어 실행해도 바뀌는 것이 없다.
-- 상세: sdd/02_plan/01_feature/14-approve-default-group.md

INSERT INTO we_group_user (we_group_idx, we_user_idx, we_use_yn, we_ins_date, we_ins_user)
SELECT 1, u.we_user_idx, 'Y', NOW(), 1
FROM   we_user u
WHERE  u.we_user_auth_yn = 'Y'
AND    NOT EXISTS (SELECT 1 FROM we_group_user g WHERE g.we_group_idx = 1 AND g.we_user_idx = u.we_user_idx);
