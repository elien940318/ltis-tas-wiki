-- V7 위키 삭제 플래그 (R-051, 2026-11-26, sdd 43-author-wiki-delete)
-- 사용자 결정: 관리자 삭제와 글쓴이 삭제를 구분하지 않고, 행을 지우지 않고 삭제 플래그를 바꿔 삭제 이력을 남긴다. 조회할 때 플래그가 Y면 뺀다.
-- 지울 때는 WE_USE_YN도 'N'으로 바꿔 지금의 모든 조회(WE_USE_YN = 'Y')에서 빠지게 한다(AdminManage.updateWeWikiByAdmin).
-- 자체 ORM 엔티티(WeWiki)에는 넣지 않는다(ORM이 모든 칸을 INSERT·UPDATE한다, WE_WIKI_FORMAT과 같은 이유).

ALTER TABLE WE_WIKI
  ADD COLUMN WE_DEL_YN CHAR(1) NOT NULL DEFAULT 'N' COMMENT '삭제 플래그(Y: 지움, 조회에서 뺀다)',
  ADD COLUMN WE_DEL_USER INT(13) NULL COMMENT '지운 회원',
  ADD COLUMN WE_DEL_DATE DATETIME NULL COMMENT '지운 시각';

-- 이미 지운 문서(사용 안 함 + 보호 코드 9 관리자 삭제): 그때의 수정자·수정일을 지운 회원·시각으로.
-- 공간 삭제로 숨은 위키(보호 코드는 그대로)는 위키를 지운 것이 아니라서 그대로 둔다.
UPDATE WE_WIKI
   SET WE_DEL_YN = 'Y', WE_DEL_USER = WE_UPD_USER, WE_DEL_DATE = WE_UPD_DATE
 WHERE WE_USE_YN = 'N' AND WE_WIKI_PROTECT = '9';
