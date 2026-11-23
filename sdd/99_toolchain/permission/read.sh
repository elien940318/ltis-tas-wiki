# 조회 경로 권한 행렬. 기대: stranger 403, viewer 보기만, editor 보기+수정, owner·admin 모두
. "$(dirname "$0")/lib.sh"
printf "%-48s %8s %8s %8s %8s %8s\n" "경로(기준)" stranger viewer editor owner admin
row(){ label=$1; shift; out=""; for r in stranger viewer editor owner admin; do c=$(curl -s -b $J/$r -o /dev/null -w '%{http_code}' "$@"); out="$out $(printf '%8s' $c)"; done; printf "%-48s%s\n" "$label" "$out"; }
rowp(){ label=$1; shift; out=""; for r in stranger viewer editor owner admin; do c=$(pc $J/$r -o $J/body -w '%{http_code}' "$@"); out="$out $(printf '%8s' "$c:$(head -c 7 $J/body)")"; done; printf "%-48s%s\n" "$label" "$out"; }
row "공간 메인 /space/main/2 (조회)" $B/space/main/2
row "공간 정보 /space/2 (조회)" $B/space/2
row "위키 목록 /wiki/list/2 (조회)" $B/wiki/list/2
row "위키 보기 /wiki/3 (조회)" $B/wiki/3
row "위키 PDF 화면 /wiki/pdf/3 (조회)" $B/wiki/pdf/3
row "전체 화면 /wiki/fullscreen/3 (조회)" $B/wiki/fullscreen/3
row "리비전 목록 /wiki/engine/3 (조회)" $B/wiki/engine/3
row "리비전 비교 /wiki/diff/3/2/1 (조회)" $B/wiki/diff/3/2/1
row "댓글 조회 /wiki/3/getComment (조회)" "$B/wiki/3/getComment?weWikiCommentIdx=1&weUserIdx=2"
row "첨부 내려받기 /wiki/download (조회)" "$B/wiki/download?we_file_idx=1"
row "PDF 내보내기 /wiki/export/pdf/3 (조회)" $B/wiki/export/pdf/3
row "PDF 내보내기 /exp/pdf/3 (조회)" $B/exp/pdf/3
row "게시판 /space/2/board (조회)" $B/space/2/board
row "게시글 /space/2/board/1 (조회)" $B/space/2/board/1
row "게시글 다른 공간 경로 /space/1/board/1 (404)" $B/space/1/board/1
row "글쓰기 화면 /space/2/board/form (조회)" $B/space/2/board/form
row "게시판 댓글 조회 (조회)" "$B/space/2/board/getComment?weBbsCommentIdx=1&weUserIdx=2&weBbsIdx=1"
row "글 수정 화면 /space/2/board/1/form (작성자)" $B/space/2/board/1/form
row "위키 작성 화면 /wiki/new/2 (수정)" $B/wiki/new/2
row "에디터 /wiki/editor/2 (수정)" $B/wiki/editor/2
row "하위 위키 화면 /wiki/new/2/3 (수정)" $B/wiki/new/2/3
row "위키 수정 화면 /wiki/edit/3 (수정)" $B/wiki/edit/3
row "공간 설정 /space/2/form (관리)" $B/space/2/form
row "가입 관리 /space/joinManage/2 (관리)" $B/space/joinManage/2
row "권한 회원 API (관리)" $B/api/spaces/2/authority/users
row "권한 그룹 API (관리)" $B/api/spaces/2/authority/groups
rowp "메뉴 확인 /api/authority/wiki (수정→SUCCESS)" -G "$B/api/authority/wiki" --data-urlencode spaceIdx=2
rowp "조회 확인 /space/checkSearchSpaceInfo" -d "spaceIdx=2&authorityType=ALLGROUP" $B/space/checkSearchSpaceInfo
