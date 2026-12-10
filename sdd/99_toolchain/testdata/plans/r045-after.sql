-- R-045 이후: WikiList.tags. 지금 리비전·사용 중 문서·볼 수 있는 공간(SpaceManage.viewableSpace)만 센다. 보는 사람: user
SET @viewer := (SELECT WE_USER_IDX FROM WE_USER WHERE WE_USER_ID = 'user@taswiki.local');
SELECT t.WE_TAG AS tag, COUNT(DISTINCT w.WE_WIKI_IDX) AS wikiCount
  FROM WE_WIKI_TAG t
  JOIN WE_WIKI w ON w.WE_WIKI_IDX = t.WE_WIKI_IDX AND w.WE_WIKI_REVISION = t.WE_WIKI_REVISION
  JOIN WE_SPACE s ON s.WE_SPACE_IDX = w.WE_SPACE_IDX
 WHERE t.WE_USE_YN = 'Y' AND w.WE_USE_YN = 'Y' AND s.WE_USE_YN = 'Y'
   AND EXISTS (SELECT 1 FROM we_space vs WHERE vs.we_space_idx = w.WE_SPACE_IDX
     AND ( vs.we_view_privacy = 'ALLGROUP' OR vs.we_edit_privacy = 'ALLGROUP' OR vs.we_admin_idx = @viewer
       OR EXISTS (SELECT 1 FROM we_profile vp WHERE vp.we_user_idx = @viewer AND vp.we_grade = 9)
       OR (vs.we_view_privacy IN ('USER','GROUP') AND EXISTS (SELECT 1 FROM we_space_user vu WHERE vu.we_space_idx = vs.we_space_idx AND vu.we_user_idx = @viewer AND vu.we_view_permit = '1'))
       OR (vs.we_edit_privacy IN ('USER','GROUP') AND EXISTS (SELECT 1 FROM we_space_user vu WHERE vu.we_space_idx = vs.we_space_idx AND vu.we_user_idx = @viewer AND vu.we_edit_permit = '1'))
       OR (vs.we_view_privacy = 'GROUP' AND EXISTS (SELECT 1 FROM we_space_group vg JOIN we_group_user vgu ON vg.we_group_idx = vgu.we_group_idx JOIN we_group_info vgi ON vgi.we_group_idx = vg.we_group_idx WHERE vg.we_space_idx = vs.we_space_idx AND vgu.we_user_idx = @viewer AND vgu.we_use_yn = 'Y' AND vgi.we_use_yn = 'Y' AND vg.we_view_permit = 1))
       OR (vs.we_edit_privacy = 'GROUP' AND EXISTS (SELECT 1 FROM we_space_group vg JOIN we_group_user vgu ON vg.we_group_idx = vgu.we_group_idx JOIN we_group_info vgi ON vgi.we_group_idx = vg.we_group_idx WHERE vg.we_space_idx = vs.we_space_idx AND vgu.we_user_idx = @viewer AND vgu.we_use_yn = 'Y' AND vgi.we_use_yn = 'Y' AND vg.we_edit_permit = 1)) ))
 GROUP BY t.WE_TAG
 ORDER BY wikiCount DESC, t.WE_TAG
 LIMIT 50
