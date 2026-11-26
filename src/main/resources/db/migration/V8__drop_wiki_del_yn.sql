-- V8 위키 삭제 플래그 칸 삭제 (R-051, 2026-11-26, sdd 44-wiki-delete-columns)
-- 사용자 결정: 삭제는 원래 있던 WE_USE_YN(사용 여부, 지우면 'N')과 보호 코드 9(관리자 삭제)로 나타내고,
-- 지운 회원(WE_DEL_USER)·시각(WE_DEL_DATE, V7)만 추가로 남긴다. V7의 WE_DEL_YN은 WE_USE_YN과 겹쳐 지운다.
-- 지운 회원·시각은 V7이 채운 값 그대로 둔다.

ALTER TABLE WE_WIKI DROP COLUMN WE_DEL_YN;
