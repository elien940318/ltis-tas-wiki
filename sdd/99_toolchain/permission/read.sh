# 조회 경로 권한 행렬. 기대: stranger 403, viewer 보기만, editor 보기+수정, owner·admin 모두
# 2026-11-25(35): 공간 메인·정보는 React로 옮겨 새 API로 본다. 옛 주소는 이동(302). 36: 공간 설정·가입 관리도 새 API로, 옛 권한 목록 API 2개는 지움. 38: 게시판도 새 API로, 옛 주소는 이동
# 시험 데이터 번호(W 위키, BBS 글, WC·BC 댓글, WF 첨부)는 all.sh가 넘긴다. 없으면 처음 만든 기준 DB의 번호를 쓴다
. "$(dirname "$0")/lib.sh"
W=${W:-3}; BBS=${BBS:-1}; WC=${WC:-1}; BC=${BC:-1}; WF=${WF:-1}
printf "%-48s %8s %8s %8s %8s %8s\n" "경로(기준)" stranger viewer editor owner admin
row(){ label=$1; shift; out=""; for r in stranger viewer editor owner admin; do c=$(curl -s -b $J/$r -o /dev/null -w '%{http_code}' "$@"); out="$out $(printf '%8s' $c)"; done; printf "%-48s%s\n" "$label" "$out"; }
rowp(){ label=$1; shift; out=""; for r in stranger viewer editor owner admin; do c=$(pc $J/$r -o $J/body -w '%{http_code}' "$@"); out="$out $(printf '%8s' "$c:$(head -c 7 $J/body)")"; done; printf "%-48s%s\n" "$label" "$out"; }
row "공간 정보 API /api/spaces/2 (조회)" $B/api/spaces/2
row "위키 트리 API /api/spaces/2/wiki-tree (조회)" $B/api/spaces/2/wiki-tree
row "옛 공간 메인 /space/main/2 (이동 302)" $B/space/main/2
# 47: 옛 위키 화면은 지웠다. 위키는 API로 보고, 옛 주소는 권한 검사 없이 React로 이동(302)한다
row "위키 보기 API /api/wikis/W (조회)" $B/api/wikis/$W
row "리비전 목록 API /api/wikis/W/revisions (조회)" $B/api/wikis/$W/revisions
row "리비전 보기 API /api/wikis/W/revisions/1 (조회)" $B/api/wikis/$W/revisions/1
row "댓글 목록 API /api/wikis/W/comments (조회)" $B/api/wikis/$W/comments
row "첨부 목록 API /api/wikis/W/files (조회)" $B/api/wikis/$W/files
row "옛 위키 보기 /wiki/W (이동 302)" $B/wiki/$W
row "옛 PDF 화면 /wiki/pdf/W (이동 302)" $B/wiki/pdf/$W
row "옛 전체 화면 /wiki/fullscreen/W (이동 302)" $B/wiki/fullscreen/$W
row "옛 리비전 목록 /wiki/engine/W (이동 302)" $B/wiki/engine/$W
row "옛 리비전 비교 /wiki/diff/W/2/1 (이동 302)" $B/wiki/diff/$W/2/1
row "옛 댓글 조회 /wiki/W/getComment (지움 404)" "$B/wiki/$W/getComment?weWikiCommentIdx=$WC&weUserIdx=2"
row "옛 첨부 내려받기 /wiki/download (지움 404)" "$B/wiki/download?we_file_idx=$WF"
row "옛 PDF 내보내기 /wiki/export/pdf/W (지움 404)" $B/wiki/export/pdf/$W
row "옛 PDF 내보내기 /exp/pdf/W (지움 404)" $B/exp/pdf/$W
row "대시보드 API /api/dashboard (로그인, 목록은 걸러짐)" $B/api/dashboard
row "대시보드 목록 API /api/dashboard/notices (로그인)" $B/api/dashboard/notices
row "대시보드 목록 API 모르는 구간 (400)" $B/api/dashboard/x
row "옛 대시보드 /dashboard (이동 302)" $B/dashboard
row "내 정보 API /api/me/profile (로그인, 자기 것)" $B/api/me/profile
row "옛 프로필 /user/profile (이동 302)" $B/user/profile
row "옛 활동 내역 /user/action (이동 302)" $B/user/action
row "게시판 API /api/spaces/2/posts (조회)" $B/api/spaces/2/posts
row "게시글 API /api/spaces/2/posts/BBS (조회)" $B/api/spaces/2/posts/$BBS
row "게시글 API 다른 공간 경로 /api/spaces/1/posts/BBS (404)" $B/api/spaces/1/posts/$BBS
row "게시판 댓글 API …/posts/BBS/comments (조회)" $B/api/spaces/2/posts/$BBS/comments
row "옛 게시판 /space/2/board (이동 302)" $B/space/2/board
row "옛 게시글 /space/2/board/BBS (이동 302)" $B/space/2/board/$BBS
row "옛 위키 작성 화면 /wiki/new/2 (이동 302)" $B/wiki/new/2
row "옛 에디터 /wiki/editor/2 (이동 302)" $B/wiki/editor/2
row "옛 하위 위키 화면 /wiki/new/2/W (이동 302)" $B/wiki/new/2/$W
row "옛 위키 수정 화면 /wiki/edit/W (이동 302)" $B/wiki/edit/$W
row "공간 설정 API /api/spaces/2/settings (관리)" $B/api/spaces/2/settings
row "가입 관리 API /api/spaces/2/joins (관리)" $B/api/spaces/2/joins
row "옛 공간 설정 /space/2/form (이동 302)" $B/space/2/form
row "옛 가입 관리 /space/joinManage/2 (이동 302)" $B/space/joinManage/2
# 48: 옛 JS가 부르던 확인 주소 2개는 지웠다(write.sh 48 절)
row "옛 메뉴 확인 /api/authority/wiki (지움 404)" -G "$B/api/authority/wiki" --data-urlencode spaceIdx=2
rowp "옛 조회 확인 /space/checkSearchSpaceInfo (지움 405)" -d "spaceIdx=2&authorityType=ALLGROUP" $B/space/checkSearchSpaceInfo
