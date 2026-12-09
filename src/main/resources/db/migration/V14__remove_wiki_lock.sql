-- V14 위키 잠금 기능 삭제 (R-077, 2026-12-09, sdd 76-remove-wiki-lock)
-- 잠금(보호 코드 2)은 등급 3 미만 회원의 수정을 막던 기능이다. 앱에서 버튼·검사·관리자 상태를 지웠으므로
-- 잠겨 있던 위키를 기본(0)으로 되돌린다(남겨 두면 관리자 목록에 효과 없는 상태가 보인다).
-- 사용 중인 위키만 바꾼다. 지운 위키(WE_USE_YN='N', 보호 코드 9)와 리비전 백업(WE_WIKI_BAK)의 옛 값은 그대로 둔다.
UPDATE WE_WIKI SET WE_WIKI_PROTECT = '0'
 WHERE WE_WIKI_PROTECT = '2' AND WE_USE_YN = 'Y';
