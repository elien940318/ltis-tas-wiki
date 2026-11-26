-- V11 헤더 메뉴를 옛 JSP 화면의 이름·순서로 되돌림 (R-052, 2026-11-26, sdd 50-legacy-look-header)
-- 사용자 결정: 사용자가 익숙한 옛 메뉴 이름·순서로. 주소는 React 화면 주소(V9) 그대로 둔다. 대시보드는 로고로 간다.
-- V9처럼 번호가 아니라 종류·주소로 찾는다. 원본 기본 데이터를 가진 다른 DB(사내 구축)에서도 같은 행만 바뀌고, 없으면 아무것도 바꾸지 않는다.
-- 관리자는 메뉴 관리 화면에서 계속 고칠 수 있다.

-- 맨 위 "대시보드" 링크(V9가 넣음)는 숨긴다(옛 화면에는 없었다. 지우지 않아 관리자가 다시 켤 수 있다)
UPDATE WE_MENU SET WE_USE_YN = 'N' WHERE WE_MENU_TYPE = 'M' AND WE_MENU_URL = '/app/dashboard';

-- "공간 만들기"(V9가 공간 아래로 옮김)를 맨 위 "공간생성하기"로 되돌린다. 등급(3)은 그대로
UPDATE WE_MENU SET WE_MENU_TYPE = 'M', WE_MENU_PARENT_IDX = 0, WE_MENU_DEPTH = 1, WE_MENU_NAME = '공간생성하기', WE_MENU_ORDER_IDX = 1
 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/spaces/new';

-- 맨 위 묶음 메뉴(V9가 이름을 바꿈). 하위 메뉴가 있는 묶음을 찾는다
UPDATE WE_MENU m SET m.WE_MENU_NAME = '공간정보', m.WE_MENU_ORDER_IDX = 2
 WHERE m.WE_MENU_TYPE = 'M' AND m.WE_MENU_NAME = '공간' AND m.WE_MENU_GROUP = 'SPACE';
UPDATE WE_MENU m SET m.WE_MENU_NAME = '위키관리', m.WE_MENU_ORDER_IDX = 3
 WHERE m.WE_MENU_TYPE = 'M' AND m.WE_MENU_NAME = '위키' AND m.WE_MENU_GROUP = 'WIKI';
UPDATE WE_MENU SET WE_MENU_ORDER_IDX = 4 WHERE WE_MENU_TYPE = 'M' AND WE_MENU_NAME = '내 정보' AND WE_MENU_GROUP = 'USER';

-- 하위 메뉴(C): 옛 이름·순서
UPDATE WE_MENU SET WE_MENU_NAME = '전체공간보기', WE_MENU_ORDER_IDX = 1 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/spaces';
UPDATE WE_MENU SET WE_MENU_NAME = '내가개설한공간', WE_MENU_ORDER_IDX = 2 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/spaces?scope=owned';
UPDATE WE_MENU SET WE_MENU_NAME = '키워드 목록조회', WE_MENU_ORDER_IDX = 3 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/tags';
UPDATE WE_MENU SET WE_MENU_NAME = '내 위키목록', WE_MENU_ORDER_IDX = 1 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/my/wikis';
UPDATE WE_MENU SET WE_MENU_NAME = '템플릿 생성하기', WE_MENU_ORDER_IDX = 3 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/templates/new';
UPDATE WE_MENU SET WE_MENU_NAME = '템플릿 목록조회', WE_MENU_ORDER_IDX = 4 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/templates';
UPDATE WE_MENU SET WE_MENU_NAME = '프로필 수정', WE_MENU_ORDER_IDX = 1 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/my/profile';
-- 활동내역은 40에서 내 위키로 합쳤다(V9가 숨김). 옛 메뉴처럼 다시 보이고 내 위키 화면으로 간다
UPDATE WE_MENU SET WE_USE_YN = 'Y', WE_MENU_URL = '/app/my/wikis', WE_MENU_ORDER_IDX = 2 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/user/action';
UPDATE WE_MENU SET WE_MENU_NAME = '즐겨찾기목록조회', WE_MENU_ORDER_IDX = 4 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/favorites';
UPDATE WE_MENU SET WE_MENU_NAME = '공간가입/초대목록', WE_MENU_ORDER_IDX = 5 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/my/spaces';
UPDATE WE_MENU SET WE_MENU_NAME = '내 인맥', WE_MENU_ORDER_IDX = 6 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/my/friends';
