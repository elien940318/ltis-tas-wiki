-- V17 헤더 메뉴에서 공간생성하기·내가개설한공간 숨김 (R-100, 2026-12-24, sdd 100-hide-space-menus)
-- 사용자 요구: 공간을 만들 일이 적어 맨 위 메뉴에서 뺀다(등급 3 이상은 공간 목록 오른쪽 위 "공간 만들기" 단추로 만든다).
-- "내가개설한공간"은 공간 목록의 "개설한 공간" 탭과 겹쳐 뺀다(주소 /app/spaces?scope=owned는 그대로 열린다).
-- V9·V11처럼 번호가 아니라 종류·주소로 찾는다. 원본 기본 데이터를 가진 다른 DB(사내 구축)에서도 같은 행만 바뀌고, 없으면 아무것도 바꾸지 않는다.
-- 지우지 않고 숨긴다. 관리자가 헤더 메뉴 화면에서 "헤더에 보이기"로 다시 켤 수 있다.

UPDATE WE_MENU SET WE_USE_YN = 'N' WHERE WE_MENU_TYPE = 'M' AND WE_MENU_URL = '/app/spaces/new';
UPDATE WE_MENU SET WE_USE_YN = 'N' WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/spaces?scope=owned';
