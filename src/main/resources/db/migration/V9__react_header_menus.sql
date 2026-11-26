-- V9 React 헤더가 읽는 기본 메뉴 정리 (R-019 9-4, 2026-11-26, sdd 46-admin-system-screens)
-- React 헤더는 사용 중인 M(맨 위) 메뉴와 그 하위 C 메뉴를 /api/menus로 그린다(사용자 결정). 원본 기본 데이터의 주소는 옛 JSP 주소라
-- React 화면 주소로 바꾸고, 묶음 메뉴의 'javascript:void(null);'은 빈 값으로 둔다(React는 안전한 상대 주소만 링크로 그린다).
-- 번호가 아니라 종류·이름·주소로 찾아 원본 기본 데이터를 가진 다른 DB(사내 구축)에서도 같은 행만 바뀐다. 없으면 아무것도 바꾸지 않는다.
-- T(공간·위키 제목 메뉴)·S 메뉴는 JSP 전용이라 그대로 둔다(9-5에서 정리).

-- 맨 위 묶음 메뉴
UPDATE WE_MENU SET WE_MENU_NAME = '공간', WE_MENU_URL = '', WE_MENU_ORDER_IDX = 2
 WHERE WE_MENU_TYPE = 'M' AND WE_MENU_NAME = '공간정보';
UPDATE WE_MENU SET WE_MENU_NAME = '위키', WE_MENU_URL = '', WE_MENU_ORDER_IDX = 3
 WHERE WE_MENU_TYPE = 'M' AND WE_MENU_NAME = '위키관리';
UPDATE WE_MENU SET WE_MENU_URL = '', WE_MENU_ORDER_IDX = 4
 WHERE WE_MENU_TYPE = 'M' AND WE_MENU_NAME = '내 정보' AND WE_MENU_URL = 'javascript:void(null);';

-- 대시보드(맨 위 링크). 이미 있으면 넣지 않는다
INSERT INTO WE_MENU (WE_MENU_NAME, WE_MENU_ORDER_IDX, WE_MENU_PARENT_IDX, WE_MENU_DEPTH, WE_MENU_URL, WE_USE_YN, WE_MENU_TYPE, WE_ACCESS_LEVEL, WE_MENU_GROUP)
SELECT '대시보드', 1, 0, 1, '/app/dashboard', 'Y', 'M', 1, NULL FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM WE_MENU WHERE WE_MENU_TYPE = 'M' AND WE_MENU_URL = '/app/dashboard');

-- 옛 M "공간생성하기"는 공간 묶음의 하위 메뉴로 옮긴다
SET @space_menu = (SELECT MIN(WE_MENU_IDX) FROM WE_MENU WHERE WE_MENU_TYPE = 'M' AND WE_MENU_NAME = '공간');
UPDATE WE_MENU SET WE_MENU_TYPE = 'C', WE_MENU_PARENT_IDX = @space_menu, WE_MENU_DEPTH = 2, WE_MENU_NAME = '공간 만들기',
       WE_MENU_URL = '/app/spaces/new', WE_MENU_ORDER_IDX = 2
 WHERE WE_MENU_TYPE = 'M' AND WE_MENU_URL = '/space/form' AND @space_menu IS NOT NULL;

-- 하위 메뉴(C) 주소를 React 화면으로
UPDATE WE_MENU SET WE_MENU_NAME = '전체 공간', WE_MENU_URL = '/app/spaces', WE_MENU_ORDER_IDX = 1 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/space';
UPDATE WE_MENU SET WE_MENU_NAME = '내가 개설한 공간', WE_MENU_URL = '/app/spaces?scope=owned', WE_MENU_ORDER_IDX = 3 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/space/openList';
UPDATE WE_MENU SET WE_MENU_NAME = '키워드', WE_MENU_URL = '/app/tags', WE_MENU_ORDER_IDX = 4 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/space/tag';
UPDATE WE_MENU SET WE_MENU_NAME = '내 위키', WE_MENU_URL = '/app/my/wikis', WE_MENU_ORDER_IDX = 1 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/wiki/mywiki';
UPDATE WE_MENU SET WE_MENU_NAME = '템플릿', WE_MENU_URL = '/app/templates', WE_MENU_ORDER_IDX = 2 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/template/list';
UPDATE WE_MENU SET WE_MENU_NAME = '템플릿 만들기', WE_MENU_URL = '/app/templates/new', WE_MENU_ORDER_IDX = 3 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/template';
UPDATE WE_MENU SET WE_MENU_NAME = '프로필', WE_MENU_URL = '/app/my/profile', WE_MENU_ORDER_IDX = 1 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/user/profile';
UPDATE WE_MENU SET WE_MENU_NAME = '즐겨찾기', WE_MENU_URL = '/app/favorites', WE_MENU_ORDER_IDX = 2 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/user/favorite';
UPDATE WE_MENU SET WE_MENU_NAME = '공간 가입·초대', WE_MENU_URL = '/app/my/spaces', WE_MENU_ORDER_IDX = 3 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/user/myspace';
UPDATE WE_MENU SET WE_MENU_NAME = '내 인맥', WE_MENU_URL = '/app/my/friends', WE_MENU_ORDER_IDX = 4 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/user/connection';
-- 활동내역은 내 위키로 이동하던 주소라(40) 겹친다. 숨긴다
UPDATE WE_MENU SET WE_USE_YN = 'N' WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/user/action';
