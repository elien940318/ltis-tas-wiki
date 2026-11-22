-- 알림 기능 제거(2026-11-22)에 따른 기존 DB 정리
-- 새로 설치하는 DB에는 '알람관리' 메뉴가 들어가지 않는다(data_insert.sql에서 제거함).
-- 이미 설치된 DB에서는 이 SQL을 한 번 실행해 '내 정보 > 알람관리' 메뉴를 숨긴다.
-- 알림 테이블(WE_ALARM_INFO, WE_USER_ALARM, WE_META_INFO)과 WE_PROFILE.WE_NOTI_CHECKED는 유지한다(쓰지 않음).
-- 상세: sdd/02_plan/01_feature/03-remove-notification.md

UPDATE we_menu
   SET we_use_yn = 'N'
 WHERE we_menu_url = '/user/alarm';
