-- V10 접근 제어 IP 칸 넓히기 (R-019 9-4, 2026-11-26, sdd 46-admin-system-screens)
-- 차단 IP는 표준 문자열로 저장한다. IPv6 전체 형식은 39자, IPv4가 섞인 형식은 45자까지라 30자 칸에 들어가지 않는다.
ALTER TABLE WE_ACCESS MODIFY WE_TARGET_IP VARCHAR(45) COMMENT '대상아이피';
