# 목록 실측: 비공개 공간(2)의 이름·제목이 권한 없는 회원(stranger)에게 보이는지. viewer는 비교용
. "$(dirname "$0")/lib.sh"
PAT='r043비공개공간|r043secret|r043editorwiki|r043viewerpost|r043private'
for p in /dashboard /index /space /space/entryList /space/openList "/search?qry=r043" "/search?qry=secret" /space/tag "/space/tag/r043tag" /wiki/mywiki /user/action /user/favorite /user/connection /user/myspace /template/list \
  "/moreitem/recent?userIdx=2&startRow=0&endRow=50" "/moreitem/all?userIdx=2&startRow=0&endRow=50" "/moreitem/space?userIdx=2&startRow=0&endRow=50" "/moreitem/update?userIdx=2&startRow=0&endRow=50" "/moreitem/notice?userIdx=2&startRow=0&endRow=50" \
  "/menu/headerMenu?weMenuIdx=12&menuId=head_12&weUserIdx=5" /api/users /api/groups /api/me/favorites; do
  s=$(curl -s -b $J/stranger "$B$p" | grep -oE "$PAT" | sort | uniq -c | tr -s ' ' | tr '\n' ',')
  v=$(curl -s -b $J/viewer "$B$p" | grep -oE "$PAT" | sort -u | tr '\n' ',')
  printf "%-60s stranger[%s] viewer[%s]\n" "$p" "$s" "$v"
done
