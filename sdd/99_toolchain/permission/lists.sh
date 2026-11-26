# 목록 실측: 비공개 공간(2)의 이름·제목·태그가 권한 없는 회원(stranger)에게 보이는지. viewer는 비교용
# 2026-11-25(34): 옛 목록 화면(/search, /space/tag, /wiki/mywiki, /template/list)은 React로 옮겨 새 API로 본다.
# 2026-11-25(35): 옛 공간 목록(/space, /space/entryList, /space/openList)도 새 API(/api/spaces?scope=…)로 본다. /api/spaces/2·wiki-tree는 stranger에게 403 본문만
#   r043mdwiki·r043mdtag는 all.sh가 마크다운 API로 만든 비공개 공간 위키와 태그, 작성자를 stranger로 바꿔 둔다(권한을 잃은 내 글)
. "$(dirname "$0")/lib.sh"
PAT='r043비공개공간|r043secretpost|r043secret|r043editorwiki|r043viewerpost|r043private|r043mdwiki|r043mdtag'
# 2026-11-26(48): 옛 JSP 헤더 메뉴(/menu/headerMenu, 지움) 대신 React 헤더 메뉴 API(/api/menus)
# 2026-11-26(41): 옛 첫 화면(/index, 이제 이동) 대신 로그인 화면의 통계 API
# 2026-11-25(40): 옛 내 정보 화면(/user/action·connection·myspace, 이제 이동)과 옛 인맥 화면의 /api/users·/api/groups(지움) 대신 내 정보 API
# 2026-11-25(39): 대시보드는 React로 옮겨 옛 펼치기(/moreitem/…)를 새 API(/api/dashboard…)로 본다. 게시판 글 제목(r043secretpost)도 찾는다
# 2026-11-25(36): 공간 설정·가입 관리 API(stranger는 403 본문만)와 그룹·회원 고르기 API를 더함
for p in /dashboard /api/account/home "/api/spaces?scope=all" "/api/spaces?scope=joined" "/api/spaces?scope=owned" /api/spaces/2 /api/spaces/2/wiki-tree \
  /api/spaces/2/settings /api/spaces/2/joins /api/space-members/groups "/api/space-members/users?q=r043" \
  /api/me/wikis "/api/search/wikis?q=r043" "/api/search/wikis?q=secret" /api/tags "/api/tags/wikis?tag=r043mdtag" "/api/tags/wikis?tag=r043tag" \
  /api/me/profile /api/me/space-joins /api/me/friends /api/markdown/templates \
  /api/dashboard /api/dashboard/recent-wikis /api/dashboard/all-wikis /api/dashboard/spaces /api/dashboard/notices /api/dashboard/updates \
  /api/menus /api/me/favorites; do
  s=$(curl -s -b $J/stranger "$B$p" | grep -oE "$PAT" | sort | uniq -c | tr -s ' ' | tr '\n' ',')
  v=$(curl -s -b $J/viewer "$B$p" | grep -oE "$PAT" | sort -u | tr '\n' ',')
  printf "%-60s stranger[%s] viewer[%s]\n" "$p" "$s" "$v"
done
