-- R-068 이전: 그룹·그룹 회원의 사용 여부를 보지 않는다. 공간 목록(SpaceView.spaces, scope=all)과 viewableSpace. 보는 사람: t06.both(개발팀·운영팀)
SET @viewer := (SELECT WE_USER_IDX FROM WE_USER WHERE WE_USER_ID = 't06.both@taswiki.local');
SELECT s.WE_SPACE_IDX AS spaceIdx, s.WE_SPACE_NAME AS name, u.WE_USER_NICK AS adminNick,
       (SELECT COUNT(*) FROM WE_WIKI w WHERE w.WE_SPACE_IDX = s.WE_SPACE_IDX AND w.WE_USE_YN = 'Y') AS wikiCount
  FROM WE_SPACE s
  LEFT JOIN WE_USER u ON u.WE_USER_IDX = s.WE_ADMIN_IDX
 WHERE s.WE_USE_YN = 'Y'
   AND EXISTS (SELECT 1 FROM we_space vs WHERE vs.we_space_idx = s.WE_SPACE_IDX
     AND ( vs.we_view_privacy = 'ALLGROUP' OR vs.we_edit_privacy = 'ALLGROUP' OR vs.we_admin_idx = @viewer
       OR EXISTS (SELECT 1 FROM we_profile vp WHERE vp.we_user_idx = @viewer AND vp.we_grade = 9)
       OR (vs.we_view_privacy IN ('USER','GROUP') AND EXISTS (SELECT 1 FROM we_space_user vu WHERE vu.we_space_idx = vs.we_space_idx AND vu.we_user_idx = @viewer AND vu.we_view_permit = '1'))
       OR (vs.we_edit_privacy IN ('USER','GROUP') AND EXISTS (SELECT 1 FROM we_space_user vu WHERE vu.we_space_idx = vs.we_space_idx AND vu.we_user_idx = @viewer AND vu.we_edit_permit = '1'))
       OR (vs.we_view_privacy = 'GROUP' AND EXISTS (SELECT 1 FROM we_space_group vg JOIN we_group_user vgu ON vg.we_group_idx = vgu.we_group_idx WHERE vg.we_space_idx = vs.we_space_idx AND vgu.we_user_idx = @viewer AND vg.we_view_permit = 1))
       OR (vs.we_edit_privacy = 'GROUP' AND EXISTS (SELECT 1 FROM we_space_group vg JOIN we_group_user vgu ON vg.we_group_idx = vgu.we_group_idx WHERE vg.we_space_idx = vs.we_space_idx AND vgu.we_user_idx = @viewer AND vg.we_edit_permit = 1)) ))
 ORDER BY s.WE_INS_DATE DESC, s.WE_SPACE_IDX DESC
