-- R-051 이후: 관리자 삭제 이력(AdminContent.wikis, deleted=true). 사용 안 함 + 보호 코드 9, 지운 회원·시각
SELECT w.WE_WIKI_IDX AS wikiIdx, w.WE_WIKI_TITLE AS title, s.WE_SPACE_NAME AS space, u.WE_USER_NICK AS author,
       d.WE_USER_NICK AS deletedByNick, DATE_FORMAT(w.WE_DEL_DATE, '%Y-%m-%d %H:%i:%s') AS deletedAt
  FROM WE_WIKI w
  LEFT JOIN WE_SPACE s ON s.WE_SPACE_IDX = w.WE_SPACE_IDX
  LEFT JOIN WE_USER u ON u.WE_USER_IDX = w.WE_INS_USER
  LEFT JOIN WE_USER d ON d.WE_USER_IDX = w.WE_DEL_USER
 WHERE w.WE_USE_YN = 'N' AND w.WE_WIKI_PROTECT = '9'
 ORDER BY w.WE_DEL_DATE DESC, w.WE_WIKI_IDX DESC
 LIMIT 200
