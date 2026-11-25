-- V6 원본 홍보 메뉴 삭제 (R-049, 2026-11-25, sdd 34-wiki-list-screens)
-- 원본(GLiDER Wiki) 기본 데이터의 시스템 메뉴(종류 S) 중 홍보·소개 메뉴 7개. 화면에는 나오지 않았고(SystemHeader의 목록을 넘기는 코드가 주석),
-- 관리자 메뉴 관리에만 보였다. '둘러보기'(/dashboard)는 남긴다.
-- 번호가 아니라 종류와 이름으로 지워 원본 기본 데이터를 가진 다른 DB(사내 구축)에서도 같은 행만 지운다. 없으면 아무것도 지우지 않는다.

DELETE FROM WE_MENU
 WHERE WE_MENU_TYPE = 'S'
   AND WE_MENU_NAME IN ('Wiki란', 'GLiDER소개', '라이센스정책', '다운로드', 'Wiki 100% 활용하기', 'Wiki 버전정보', '후원하기');
