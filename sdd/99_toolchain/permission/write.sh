# 변경 요청 권한 행렬. 각 줄: 역할 기대 실제 경로. 끝에 DB 상태를 확인한다
# 시험 데이터 번호(W 위키, BBS 글, WC·BC 댓글, WF 첨부, SJ 가입 신청, TPL 템플릿)는 all.sh가 넘긴다. 없으면 처음 만든 기준 DB의 번호를 쓴다
. "$(dirname "$0")/lib.sh"
W=${W:-3}; BBS=${BBS:-1}; WC=${WC:-1}; BC=${BC:-1}; WF=${WF:-1}; SJ=${SJ:-3}; TPL=${TPL:-1}
t(){ role=$1; expect=$2; label=$3; shift 3; c=$(pc $J/$role -o $J/body -w '%{http_code}' "$@"); mark=$([ "$c" = "$expect" ] && echo OK || echo "!!"); printf "%s %-9s 기대 %s 실제 %s  %s %s\n" "$mark" "$role" "$expect" "$c" "$label" "$(head -c 60 $J/body | tr -d '\n')"; }
echo "== 조회 권한 (공감·즐겨찾기·댓글·게시글)"
t stranger 403 "공감 API" -X POST $B/api/wikis/$W/agree
t viewer   200 "공감 API" -X POST $B/api/wikis/$W/agree
# 47: 옛 위키 저장 경로(댓글·즐겨찾기·작성·수정·하위 글·첨부 삭제·되돌리기·템플릿)는 지웠다. 권한은 아래 마크다운 위키 API 절에서 본다
for p in "/wiki/addFavorite" "/wiki/$W/insertComment" "/wiki/$W/updateComment" "/wiki/$W/deleteComment" "/wiki/new" "/wiki/edit" "/wiki/sub/$W" "/wiki/removeFile" "/wiki/replace/$W/2/1" "/wiki/fileUpload" "/wiki/imageUpload" "/wiki/htmlDownload" "/wikiPreviewTag" "/template/new/save" "/template/delete/$TPL"; do t editor 404 "옛 저장 경로(지움) $p" -X POST $B$p; done
# 38: 게시판은 새 API(/api/spaces/{공간}/posts…). 글쓰기도 조회 권한(사용자 결정), 작성자 번호·이름은 세션
JH='Content-Type: application/json'
t stranger 403 "게시글 쓰기 API" -H "$JH" -d '{"title":"x","text":"x"}' $B/api/spaces/2/posts
t viewer   200 "게시글 쓰기 API" -H "$JH" -d '{"title":"r043viewerpost","text":"x"}' $B/api/spaces/2/posts
VP=$(q "select max(we_bbs_idx) from we_bbs where we_bbs_title='r043viewerpost'")
t viewer   400 "게시글 쓰기 API(제목 공백)" -H "$JH" -d '{"title":"  ","text":"x"}' $B/api/spaces/2/posts
t stranger 403 "게시판 댓글 API" -H "$JH" -d '{"text":"x"}' $B/api/spaces/2/posts/$BBS/comments
t stranger 404 "게시판 댓글 API(다른 공간 경로)" -H "$JH" -d '{"text":"x"}' $B/api/spaces/1/posts/$BBS/comments
t viewer   200 "게시판 댓글 API(이름 위장 값은 무시)" -H "$JH" -d '{"text":"r043viewerbcomment","authorNick":"owner","we_ins_name":"owner"}' $B/api/spaces/2/posts/$BBS/comments
t stranger 403 "조회수 API" -X POST $B/api/spaces/2/posts/$BBS/views
t viewer   200 "조회수 API" -X POST $B/api/spaces/2/posts/$BBS/views
echo "== 작성자 (글·댓글 수정·삭제)"
t viewer   403 "남의 글 수정 API" -X PUT -H "$JH" -d '{"title":"hacked","text":"hacked"}' $B/api/spaces/2/posts/$BBS
t viewer   403 "남의 글 삭제 API" -X DELETE $B/api/spaces/2/posts/$BBS
t viewer   403 "남의 게시판 댓글 수정 API" -X PUT -H "$JH" -d '{"text":"hacked"}' $B/api/spaces/2/posts/$BBS/comments/$BC
t viewer   403 "남의 게시판 댓글 삭제 API" -X DELETE $B/api/spaces/2/posts/$BBS/comments/$BC
t owner    404 "게시판 댓글 수정 API(다른 글 경로)" -X PUT -H "$JH" -d '{"text":"x"}' $B/api/spaces/2/posts/$VP/comments/$BC
t owner    404 "게시글 API(다른 공간 경로)" -X PUT -H "$JH" -d '{"title":"x","text":"x"}' $B/api/spaces/1/posts/$BBS
t owner    200 "남의 글 수정 API(공간 개설자)" -X PUT -H "$JH" -d '{"title":"r043viewerpost","text":"byowner"}' $B/api/spaces/2/posts/$VP
t viewer   200 "자기 글 삭제 API" -X DELETE $B/api/spaces/2/posts/$VP
t viewer   404 "지운 글 보기 API" $B/api/spaces/2/posts/$VP
q "select concat('38 댓글 작성자=', we_ins_user, ' 이름=', we_ins_name) from we_bbs_comment where we_bbs_text='r043viewerbcomment'"
q "select concat('38 글 ', we_bbs_idx, ' 조회수=', we_hit_count, ' / 지운 글 ', (select concat(we_use_yn, ' 본문=', we_bbs_text, ' 수정자=', we_upd_user) from we_bbs where we_bbs_idx=$VP)) from we_bbs where we_bbs_idx=$BBS"
echo "== 수정 권한 (위키)"
echo "== 마크다운 위키 API (2026-11-25 R-016)"
JH='Content-Type: application/json'
t stranger 403 "마크다운 작성 API" -H "$JH" -d '{"title":"x","markdown":"x"}' $B/api/spaces/2/wikis
t viewer   403 "마크다운 작성 API" -H "$JH" -d '{"title":"x","markdown":"x"}' $B/api/spaces/2/wikis
t editor   200 "마크다운 작성 API" -H "$JH" -d '{"title":"r016md","markdown":"# r016secret\n\nbody","tags":["r016"]}' $B/api/spaces/2/wikis
MW=$(sed -n 's/.*"wikiIdx":\([0-9]*\).*/\1/p' $J/body)
t stranger 403 "마크다운 조회 API" $B/api/wikis/$MW
t viewer   200 "마크다운 조회 API" $B/api/wikis/$MW
t viewer   403 "마크다운 수정 API" -X PUT -H "$JH" -d '{"title":"hacked","markdown":"hacked","baseRevision":1}' $B/api/wikis/$MW
t stranger 403 "마크다운 수정 API" -X PUT -H "$JH" -d '{"title":"hacked","markdown":"hacked","baseRevision":1}' $B/api/wikis/$MW
t editor   200 "마크다운 수정 API" -X PUT -H "$JH" -d '{"title":"r016md2","markdown":"edited","baseRevision":1}' $B/api/wikis/$MW
t editor   409 "마크다운 수정 API(옛 리비전)" -X PUT -H "$JH" -d '{"title":"r016md3","markdown":"late","baseRevision":1}' $B/api/wikis/$MW
echo "== 위키 보기 화면 API (2026-11-25 31: 댓글·즐겨찾기·조회수. 잠금은 R-077에서 지움)"
t editor   200 "댓글 쓰기 API" -H "$JH" -d '{"text":"r016editorcomment"}' $B/api/wikis/$MW/comments
MC=$(q "select max(we_wiki_comment_idx) from we_wiki_comment where we_wiki_idx=${MW:-0}")
t stranger 403 "댓글 목록 API" $B/api/wikis/$MW/comments
t stranger 403 "댓글 쓰기 API" -H "$JH" -d '{"text":"x"}' $B/api/wikis/$MW/comments
t viewer   200 "댓글 목록 API" $B/api/wikis/$MW/comments
t viewer   403 "남의 댓글 수정 API" -X PUT -H "$JH" -d '{"text":"hacked"}' $B/api/wikis/$MW/comments/$MC
t viewer   403 "남의 댓글 삭제 API" -X DELETE $B/api/wikis/$MW/comments/$MC
t viewer   404 "댓글 수정 API(다른 위키 경로, 볼 수 있는 위키)" -X PUT -H "$JH" -d '{"text":"hacked"}' $B/api/wikis/$W/comments/$MC
t owner    200 "남의 댓글 수정 API(공간 개설자)" -X PUT -H "$JH" -d '{"text":"r016byowner"}' $B/api/wikis/$MW/comments/$MC
t stranger 403 "즐겨찾기 API" -X POST $B/api/wikis/$MW/favorite
t viewer   200 "즐겨찾기 API" -X POST $B/api/wikis/$MW/favorite
t stranger 403 "조회수 API" -X POST $B/api/wikis/$MW/views
echo "== 첨부·하위 글·리비전·템플릿 API (2026-11-25 32)"
echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==' | base64 -d > $J/r032.png
t editor   200 "첨부 올리기 API" -F "file=@$(cygpath -m $J/r032.png);type=image/png" $B/api/uploads
UP=$(sed -n 's/.*"saveName":"\([^"]*\)".*/\1/p' $J/body)
t viewer   404 "남의 임시 첨부 열기" $B/api/files/$UP
t owner    400 "남의 임시 첨부를 붙여 수정" -X PUT -H "$JH" -d "{\"title\":\"r032\",\"markdown\":\"![x](/api/files/$UP)\",\"baseRevision\":2,\"uploads\":[\"$UP\"]}" $B/api/wikis/$MW
t editor   200 "첨부를 붙여 수정" -X PUT -H "$JH" -d "{\"title\":\"r016md2\",\"markdown\":\"![x](/api/files/$UP)\",\"baseRevision\":2,\"uploads\":[\"$UP\"]}" $B/api/wikis/$MW
t viewer   200 "첨부 열기(조회 권한)" $B/api/files/$UP
t stranger 403 "첨부 열기(볼 수 없는 공간)" $B/api/files/$UP
t stranger 403 "첨부 목록 API" $B/api/wikis/$MW/files
t viewer   200 "첨부 목록 API" $B/api/wikis/$MW/files
MF=$(q "select we_file_idx from we_wiki_file where we_file_save_name='$UP'")
t viewer   403 "첨부 지우기 API" -X DELETE $B/api/wikis/$MW/files/$MF
t editor   404 "첨부 지우기 API(다른 위키 경로)" -X DELETE $B/api/wikis/$W/files/$MF
t stranger 403 "하위 글 API(볼 수 없는 공간)" -H "$JH" -d "{\"title\":\"x\",\"markdown\":\"x\",\"parentIdx\":$MW}" $B/api/spaces/2/wikis
t editor   400 "하위 글 API(다른 공간 경로로 위장)" -H "$JH" -d "{\"title\":\"x\",\"markdown\":\"x\",\"parentIdx\":$MW}" $B/api/spaces/1/wikis
t editor   200 "하위 글 API" -H "$JH" -d "{\"title\":\"r032child\",\"markdown\":\"x\",\"parentIdx\":$MW}" $B/api/spaces/2/wikis
t stranger 403 "리비전 목록 API" $B/api/wikis/$MW/revisions
t viewer   200 "리비전 목록 API" $B/api/wikis/$MW/revisions
t viewer   200 "리비전 보기 API" $B/api/wikis/$MW/revisions/1
t viewer   403 "리비전 되돌리기 API" -H "$JH" -d '{"baseRevision":3}' $B/api/wikis/$MW/revisions/1/restore
t editor   200 "리비전 되돌리기 API" -H "$JH" -d '{"baseRevision":3}' $B/api/wikis/$MW/revisions/1/restore
t stranger 200 "마크다운 템플릿 목록 API(공간에 딸리지 않음)" $B/api/markdown/templates
t editor   200 "템플릿 저장 API" -H "$JH" -d '{"name":"r032tpl","markdown":"## x"}' $B/api/markdown/templates
MT=$(sed -n 's/.*"templateIdx":\([0-9]*\).*/\1/p' $J/body)
t viewer   403 "남의 템플릿 고치기 API(81 R-082)" -X PUT -H "$JH" -d '{"name":"r082tpl","markdown":"## y"}' $B/api/markdown/templates/$MT
t editor   200 "자기 템플릿 고치기 API(81 R-082)" -X PUT -H "$JH" -d '{"name":"r082tpl","markdown":"## y"}' $B/api/markdown/templates/$MT
t viewer   403 "남의 템플릿 지우기 API" -X DELETE $B/api/markdown/templates/$MT
t editor   200 "자기 템플릿 지우기 API" -X DELETE $B/api/markdown/templates/$MT
t admin    404 "잠금 API 없음(R-077)" -X PUT $B/api/wikis/$MW/protect
t editor   409 "등급 1 수정 API는 잠금 검사 없이 리비전 검사로(R-077, 옛 리비전)" -X PUT -H "$JH" -d '{"title":"locked","markdown":"locked","baseRevision":2}' $B/api/wikis/$MW
echo "== 35 공간 보기 API (즐겨찾기·가입 신청)"
t stranger 403 "공간 즐겨찾기 API" -X POST $B/api/spaces/2/favorite
t viewer   200 "공간 즐겨찾기 API" -X POST $B/api/spaces/2/favorite
t stranger 409 "가입 신청 API(이미 신청함)" -X POST $B/api/spaces/2/join-requests
t viewer   409 "가입 신청 API(이미 구성원)" -X POST $B/api/spaces/2/join-requests
t stranger 409 "가입 신청 API(전체 공개 공간)" -X POST $B/api/spaces/1/join-requests
t stranger 404 "가입 신청 API(없는 공간)" -X POST $B/api/spaces/999/join-requests
# 신청 기록이 없는 상태를 만들려고 setup.sql의 신청 행을 잠시 다른 회원(0)으로 돌려놓는다. 볼 권한 없이 신청이 되고, 두 번째는 409
q "update we_space_join set we_user_idx=0 where we_space_join_idx=$SJ"
t stranger 200 "가입 신청 API(볼 권한 없이)" -X POST $B/api/spaces/2/join-requests
t stranger 409 "가입 신청 API(두 번째)" -X POST $B/api/spaces/2/join-requests
q "select concat('35 새 가입 신청 수=', count(*), ' 종류=', min(we_join_type), ' 상태=', min(we_join_status), ' 신청자=', min(we_ins_user)) from we_space_join where we_space_idx=2 and we_user_idx=5"
q "delete from we_space_join where we_space_idx=2 and we_user_idx=5; update we_space_join set we_user_idx=5 where we_space_join_idx=$SJ"
echo "== 관리 권한 (공간, 36 새 API)"
S2='{"name":"r043비공개공간","description":"r043 private","exposed":true,"viewPrivacy":"USER","editPrivacy":"USER","viewGroups":[],"viewUsers":[3],"editGroups":[],"editUsers":[4]}'
G2='{"name":"r043비공개공간","description":"r043 private","exposed":true,"viewPrivacy":"GROUP","editPrivacy":"USER","viewGroups":[],"viewUsers":[3],"editGroups":[],"editUsers":[4]}'
printf '%s' "$S2" > $J/s2.json; printf '%s' "$G2" > $J/g2.json   # 한글은 파일로 보낸다(명령줄 인자는 CP949)
t editor   403 "공간 설정 변경 API" -X PUT -H "$JH" --data-binary @$(cygpath -m $J/g2.json) $B/api/spaces/2
t editor   403 "공간 설정 읽기 API" $B/api/spaces/2/settings
t viewer   403 "공간 만들기 API(등급 1)" -H "$JH" -d '{"name":"r036x","viewPrivacy":"ALLGROUP","editPrivacy":"ALLGROUP"}' $B/api/spaces
t admin    409 "공간 만들기 API(같은 이름)" -H "$JH" --data-binary @$(cygpath -m $J/s2.json) $B/api/spaces
t admin    400 "공간 만들기 API(없는 회원)" -H "$JH" -d '{"name":"r036bad","viewPrivacy":"USER","editPrivacy":"ALLGROUP","viewUsers":[99999]}' $B/api/spaces
t stranger 403 "초대 API" -H "$JH" -d '{"userIdxs":[5]}' $B/api/spaces/2/invites
t stranger 403 "가입 승인 API" -X PUT -H "$JH" -d '{"action":"approve"}' $B/api/spaces/2/joins/$SJ
t admin    404 "가입 승인 API(다른 공간 경로)" -X PUT -H "$JH" -d '{"action":"approve"}' $B/api/spaces/1/joins/$SJ
t editor   403 "로고 API" -F "file=@$(cygpath -m $J/r032.png);type=image/png" $B/api/spaces/2/logo
printf '<html><script>alert(1)</script></html>' > $J/fake.png
t owner    400 "로고 API(그림이 아님)" -F "file=@$(cygpath -m $J/fake.png);type=image/png" $B/api/spaces/2/logo
t owner    200 "로고 API" -F "file=@$(cygpath -m $J/r032.png);type=image/png" $B/api/spaces/2/logo
# 37: 메모리 한도(10KB)를 넘는 그림은 디스크에 쓰인 뒤 읽힌다(옛 commons-io 1.4에서는 500). PNG 끝(IEND) 뒤의 바이트는 그림 판독에 쓰이지 않는다
{ cat $J/r032.png; head -c 20480 /dev/zero; } > $J/big.png
t owner    200 "로고 API(10KB 넘는 그림)" -F "file=@$(cygpath -m $J/big.png);type=image/png" $B/api/spaces/2/logo
echo "== 36 그룹 공개 공간의 가입 승인 (사용자 결정: 회원 행도 인정)"
t owner    200 "공간 설정 API(그룹 공개, 그룹 없음, 회원 3)" -X PUT -H "$JH" --data-binary @$(cygpath -m $J/g2.json) $B/api/spaces/2
t viewer   200 "그룹 공개 공간 보기(회원 행)" $B/api/spaces/2
t stranger 403 "그룹 공개 공간 보기(승인 전)" $B/api/spaces/2
t owner    200 "가입 승인 API" -X PUT -H "$JH" -d '{"action":"approve"}' $B/api/spaces/2/joins/$SJ
t stranger 200 "그룹 공개 공간 보기(승인 뒤)" $B/api/spaces/2
t owner    409 "가입 승인 API(이미 처리)" -X PUT -H "$JH" -d '{"action":"approve"}' $B/api/spaces/2/joins/$SJ
echo "== 36 초대 수락 (권한 행, 요청의 공간 번호는 믿지 않음)"
q "delete from we_space_user where we_space_idx=2 and we_user_idx=5; update we_space_join set we_user_idx=0 where we_space_join_idx=$SJ"
t stranger 403 "초대 전 보기" $B/api/spaces/2
t owner    200 "초대 API" -H "$JH" -d '{"userIdxs":[5,2]}' $B/api/spaces/2/invites
IJ=$(q "select max(we_space_join_idx) from we_space_join where we_space_idx=2 and we_user_idx=5 and we_join_type='INVITE'")
t stranger 200 "초대 수락 API(공간 번호를 1로 위조)" -X PUT -H "$JH" -d '{"spaceIdx":1,"status":"APPROVE"}' $B/api/space-joins/$IJ
t stranger 200 "초대 수락 뒤 보기" $B/api/spaces/2
q "select concat('36 초대 ', we_space_join_idx, ' 공간=', we_space_idx, ' 상태=', we_join_status, ' 초대한 사람=', IFNULL(we_ins_user, 'NULL')) from we_space_join where we_space_join_idx=$IJ"
q "delete from we_space_join where we_space_join_idx=$IJ; update we_space_join set we_user_idx=5 where we_space_join_idx=$SJ"
t owner    200 "공간 설정 API(원래대로 구성원 공개)" -X PUT -H "$JH" --data-binary @$(cygpath -m $J/s2.json) $B/api/spaces/2
echo "== 템플릿"
t stranger 403 "남의 템플릿 삭제 API" -X DELETE $B/api/markdown/templates/$TPL
t owner    200 "자기 템플릿 삭제 API" -X DELETE $B/api/markdown/templates/$TPL
# 45: /common/download(엑셀 양식 내려받기)는 엑셀 일괄 등록과 함께 지웠다. 45 절에서 404를 확인한다
echo "== 40 내 정보 API (회원 번호는 세션, 옛 /user/updateUserProfile은 폼의 회원 번호로 남의 프로필을 고칠 수 있었다)"
OWNERNICK=$(q "select we_user_nick from we_user where we_user_idx=2")
printf '{"userIdx":2,"weUserIdx":2,"name":"r040viewer","nick":"r040viewernick","site":"https://r040.test"}' > $J/p40.json
t viewer   200 "프로필 저장 API(본문에 남의 회원 번호)" -X PUT -H "$JH" --data-binary @$(cygpath -m $J/p40.json) $B/api/me/profile
printf '{"name":"r040viewer","nick":"%s","site":""}' "$OWNERNICK" > $J/p40dup.json
t viewer   409 "프로필 저장 API(남의 닉네임)" -X PUT -H "$JH" --data-binary @$(cygpath -m $J/p40dup.json) $B/api/me/profile
t viewer   400 "프로필 저장 API(닉네임 공백)" -X PUT -H "$JH" -d '{"name":"x","nick":" ","site":""}' $B/api/me/profile
t viewer   400 "사진 API(그림이 아님)" -F "file=@$(cygpath -m $J/fake.png);type=image/png" $B/api/me/photo
t viewer   200 "사진 API" -F "file=@$(cygpath -m $J/big.png);type=image/png" $B/api/me/photo
t viewer   400 "비밀번호 API(현재 비밀번호 틀림)" -H "$JH" -d '{"currentPassword":"WRONG","newPassword":"newpass99"}' $B/api/me/password
t viewer   400 "탈퇴 API(비밀번호 틀림)" -H "$JH" -d '{"password":"WRONG"}' $B/api/me/away
q "select concat('40 회원2 닉네임=', u.we_user_nick, '(그대로여야 함) / 회원3 닉네임=', (select we_user_nick from we_user where we_user_idx=3), ' 사진=', (select concat(we_thumb_path, we_thumb_name) from we_profile where we_user_idx=3), ' 회원2 사진=', IFNULL((select concat(we_thumb_path, we_thumb_name) from we_profile where we_user_idx=2),'NULL')) from we_user u where u.we_user_idx=2"
echo "== 41 비로그인 경로와 로그인 전 계정 API (가입은 서버가 길이·중복 검사, 아이디 찾기는 맞지 않으면 같은 404)"
rm -f $J/guest
A41=$(curl -s $B/app/login | grep -o '/app/assets/[^"]*\.js' | head -1)
t guest    302 "첫 화면 / (→ /app/login)" $B/
t guest    200 "로그인 화면 /app/login" $B/app/login
t guest    200 "가입 화면 /app/join" $B/app/join
t guest    200 "화면 파일 $A41" $B$A41
t guest    302 "다른 React 화면 /app/dashboard (로그인 필요)" $B/app/dashboard
t guest    401 "내 정보 API /api/me (로그인 필요)" $B/api/me
t guest    401 "대시보드 API (로그인 필요)" $B/api/dashboard
t guest    200 "통계 API /api/account/home" $B/api/account/home
t guest    302 "옛 가입 저장 /registUser (지움, 로그인 필요)" -X POST $B/registUser
t guest    302 "옛 아이디 중복 확인 /checkUesrId (지움, 로그인 필요)" -X POST -d userId=x $B/checkUesrId
t guest    302 "옛 가입 화면 /join (→ /app/join)" $B/join
printf '{"userId":"R041.User@Taswiki.Test","name":"r041","nick":"r041nick","password":"taswiki1234"}' > $J/j41.json
t guest    200 "가입 API" -H "$JH" --data-binary @$(cygpath -m $J/j41.json) $B/api/account/join
t guest    409 "가입 API(같은 아이디, 대소문자 다름)" -H "$JH" -d '{"userId":"r041.user@taswiki.test","name":"x","nick":"r041other","password":"taswiki1234"}' $B/api/account/join
printf '{"userId":"r041b","name":"x","nick":"%s","password":"taswiki1234"}' "$OWNERNICK" > $J/j41dup.json
t guest    409 "가입 API(남의 닉네임)" -H "$JH" --data-binary @$(cygpath -m $J/j41dup.json) $B/api/account/join
t guest    400 "가입 API(닉네임 31자)" -H "$JH" -d '{"userId":"r041c","name":"x","nick":"1234567890123456789012345678901","password":"taswiki1234"}' $B/api/account/join
t guest    400 "가입 API(비밀번호 5자)" -H "$JH" -d '{"userId":"r041d","name":"x","nick":"r041d","password":"12345"}' $B/api/account/join
t guest    400 "가입 API(아이디 허용 문자 아님)" -H "$JH" -d '{"userId":"r041 e!","name":"x","nick":"r041e","password":"taswiki1234"}' $B/api/account/join
printf '{"nick":"%s","password":"taswiki1234"}' "$OWNERNICK" > $J/f41.json
t guest    200 "아이디 찾기 API" -H "$JH" --data-binary @$(cygpath -m $J/f41.json) $B/api/account/find-id
printf '{"nick":"%s","password":"WRONG"}' "$OWNERNICK" > $J/f41bad.json
t guest    404 "아이디 찾기 API(비밀번호 틀림)" -H "$JH" --data-binary @$(cygpath -m $J/f41bad.json) $B/api/account/find-id
t guest    404 "아이디 찾기 API(없는 닉네임, 같은 404)" -H "$JH" -d '{"nick":"r041none","password":"taswiki1234"}' $B/api/account/find-id
t guest    302 "로그인 실패 이동(바깥 주소 → /app/login?error=bad)" -d "j_username=x&j_password=x&spring-security-fail-redirect=https://example.invalid/" $B/user/login
echo "     이동: $(pc $J/guest -o /dev/null -w '%{redirect_url}' -d "j_username=x&j_password=x&spring-security-fail-redirect=https://example.invalid/" $B/user/login)"
t viewer   302 "로그인한 채 /app/login (→ 대시보드)" $B/app/login
q "select concat('41 가입 ', u.we_user_id, ' 승인=', u.we_user_auth_yn, ' 이름=', u.we_user_name, ' 비밀번호 BCrypt=', u.we_user_pwd like '{bcrypt}%', ' 프로필 행=', (select count(*) from we_profile p where p.we_user_idx=u.we_user_idx), ' / r041 회원 수=', (select count(*) from we_user where we_user_id like 'r041%')) from we_user u where u.we_user_nick='r041nick'"
echo "== 42 관리자 첫 화면·콘텐츠 API (관리자만, 일반 회원 403, 화면에 필요한 칸만)"
for p in /api/admin/overview /api/admin/spaces /api/admin/spaces/2 /api/admin/wikis "/api/admin/keywords?page=0" /api/admin/posts /app/admin /app/admin/spaces; do t owner 403 "일반 회원 $p" $B$p; done
t owner    403 "일반 회원 공간 수정 API" -X PUT -H "$JH" -d '{"name":"x","description":"","adminIdx":2,"exposed":"Y"}' $B/api/admin/spaces/2
t owner    403 "일반 회원 위키 삭제 API" -X DELETE "$B/api/admin/wikis?idxs=$W"
t admin    200 "첫 화면 API" $B/api/admin/overview
t admin    200 "공간 목록 API(이름 찾기)" "$B/api/admin/spaces?q=r043"
t admin    200 "공간 상세 API" $B/api/admin/spaces/2
t admin    404 "공간 상세 API(없는 공간)" $B/api/admin/spaces/999
t admin    400 "공간 수정 API(노출 값 틀림)" -X PUT -H "$JH" -d '{"name":"x","description":"","adminIdx":2,"exposed":"X"}' $B/api/admin/spaces/2
t admin    400 "공간 수정 API(없는 회원을 관리자로)" -X PUT -H "$JH" -d '{"name":"x","description":"","adminIdx":999,"exposed":"Y"}' $B/api/admin/spaces/2
t admin    200 "위키 목록 API(제목)" "$B/api/admin/wikis?title=r043"
t admin    400 "위키 목록 API(모르는 상태)" "$B/api/admin/wikis?protect=5"
t admin    400 "위키 상태 API(모르는 상태)" -X PUT -H "$JH" -d '{"status":"5"}' $B/api/admin/wikis/$W/status
t admin    404 "위키 상태 API(없는 위키)" -X PUT -H "$JH" -d '{"status":"2"}' $B/api/admin/wikis/999999/status
t admin    200 "키워드 API" "$B/api/admin/keywords?page=0"
t admin    200 "게시판 API(공간)" "$B/api/admin/posts?spaceIdx=2"
t admin    200 "게시글 API" $B/api/admin/posts/$BBS
t admin    200 "관리자 화면 /app/admin" $B/app/admin
t admin    302 "옛 관리자 첫 화면 /admin/index (→ /app/admin)" $B/admin/index
t guest    302 "옛 관리자 로그인 /admin/wikiadminlogin (비로그인 허용 지움)" $B/admin/wikiadminlogin
pc $J/admin -o $J/body $B/api/admin/wikis?title=r043; echo "     위키 목록 칸: $(head -c 400 $J/body | grep -o '"[a-zA-Z]*":' | sort -u | tr -d '":\n' | tr ':' ' ')"
pc $J/admin -o $J/body $B/api/admin/spaces/2; echo "     본문·IP 칸 없음: $(grep -c 'we_wiki_text\|weWikiText\|we_user_ip\|"text"' $J/body)"
echo "== 43 본인 위키 삭제 (R-051: 처음 쓴 사람 + 공간 수정 권한, 삭제 플래그로 행은 남김)"
t viewer   403 "위키 삭제 API(볼 권한만, 남의 글)" -X DELETE "$B/api/wikis/$W?revision=1"
t editor   403 "위키 삭제 API(수정 권한 있지만 남의 글, 등급 1)" -X DELETE "$B/api/wikis/$W?revision=1"
pc $J/editor -o $J/body -H "$JH" -d '{"title":"r051mine","markdown":"r051","tags":["r051tag"]}' $B/api/spaces/2/wikis
E=$(grep -o '"wikiIdx":[0-9]*' $J/body | head -1 | cut -d: -f2)
pc $J/editor -o $J/body -H "$JH" -d "{\"title\":\"r051child\",\"markdown\":\"x\",\"parentIdx\":$E}" $B/api/spaces/2/wikis
C=$(grep -o '"wikiIdx":[0-9]*' $J/body | head -1 | cut -d: -f2)
echo "     편집자 글 $E, 하위 글 $C"
pc $J/editor -o $J/body $B/api/wikis/$E; echo "     편집자가 본 자기 글: $(grep -o '"canDelete":[a-z]*\|"childCount":[0-9]*\|"canManage":[a-z]*' $J/body | tr '\n' ' ')"
pc $J/editor -o $J/body $B/api/wikis/$W; echo "     편집자가 본 남의 글: $(grep -o '"canDelete":[a-z]*' $J/body)"
pc $J/admin -o $J/body $B/api/wikis/$W; echo "     관리자가 본 남의 글: $(grep -o '"canDelete":[a-z]*' $J/body)"
t owner    403 "위키 삭제 API(남의 글, 등급 1)" -X DELETE "$B/api/wikis/$E?revision=1"
t editor   200 "위키 삭제 API(처음 쓴 사람)" -X DELETE "$B/api/wikis/$E?revision=1"
t editor   404 "위키 삭제 API(이미 지움)" -X DELETE "$B/api/wikis/$E?revision=1"
t editor   404 "지운 위키 보기 API" $B/api/wikis/$E
t editor   200 "하위 글은 남음" $B/api/wikis/$C
echo "     내 위키 목록에 지운 글: $(pc $J/editor $B/api/me/wikis | grep -c 'r051mine'), 공간 트리에 지운 글: $(pc $J/editor $B/api/spaces/2/wiki-tree | grep -c 'r051mine'), 트리에 하위 글: $(pc $J/editor $B/api/spaces/2/wiki-tree | grep -c 'r051child'), 검색: $(pc $J/editor "$B/api/search/wikis?q=r051" | grep -c 'r051mine')"
t admin    200 "관리자 삭제 이력 API" "$B/api/admin/wikis?deleted=true"
echo "     삭제 이력: $(grep -o '"title":"r051mine"[^}]*' $J/body | grep -o '"deletedByNick":"[^"]*"\|"deletedAt":"[^"]*"' | tr '\n' ' ')"
q "select concat('43 지운 글 ', we_wiki_idx, ' 지운 회원=', we_del_user, ' 사용=', we_use_yn, ' 보호=', we_wiki_protect, ' 지운 시각 있음=', we_del_date is not null, ' / 하위 글 사용=', (select we_use_yn from we_wiki where we_wiki_idx=$C), ' 지운 회원=', IFNULL((select we_del_user from we_wiki where we_wiki_idx=$C),'NULL'), ' / 편집자 번호=', (select we_user_idx from we_user where we_user_id='r043u4@taswiki.test')) from we_wiki where we_wiki_idx=$E"
q "select concat('43 태그 사용=', group_concat(we_use_yn)) from we_wiki_tag where we_wiki_idx=$E"
echo "== 45 관리자 회원·그룹 API (관리자만, 일반 회원 403, 비밀번호 칸 없음, 기본 그룹은 못 지움, 그룹 회원 행이 겹치지 않음)"
for p in /api/admin/users /api/admin/users/2 /api/admin/groups /api/admin/groups/managers /api/admin/groups/1/users /app/admin/users /app/admin/groups /admin/user /admin/group; do t owner 403 "일반 회원 $p" $B$p; done
t owner    403 "일반 회원 등급 수정 API(자기 등급을 9로)" -X PUT -H "$JH" -d '{"grade":9,"techYn":"N","point":0}' $B/api/admin/users/2
t owner    403 "일반 회원 그룹 회원 넣기 API" -H "$JH" -d '{"userIdxs":[2]}' $B/api/admin/groups/1/users
t owner    403 "일반 회원 비밀번호 초기화 API" -X POST $B/api/admin/users/3/password-reset
t admin    200 "회원 목록 API(찾기)" "$B/api/admin/users?q=r043"
echo "     회원 목록: $(grep -o '"userId":"[^"]*"' $J/body | tr '\n' ' ')"
t admin    400 "회원 목록 API(모르는 상태)" "$B/api/admin/users?status=x"
t admin    200 "회원 상세 API" $B/api/admin/users/3
echo "     회원 상세 칸: $(grep -o '"[a-zA-Z]*":' $J/body | sort -u | tr -d '":\n' | tr ':' ' '), 비밀번호 칸: $(grep -ci 'pwd\|password' $J/body)"
t admin    404 "회원 상세 API(없는 회원)" $B/api/admin/users/99999
t admin    400 "등급 수정 API(없는 등급)" -X PUT -H "$JH" -d '{"grade":2,"techYn":"N","point":0}' $B/api/admin/users/3
t admin    400 "등급 수정 API(자기 등급)" -X PUT -H "$JH" -d '{"grade":1,"techYn":"N","point":0}' $B/api/admin/users/1
t admin    200 "등급 수정 API(전문사용자·포인트)" -X PUT -H "$JH" -d '{"grade":1,"techYn":"Y","point":45}' $B/api/admin/users/3
R41=$(q "select we_user_idx from we_user where we_user_id='r041.user@taswiki.test'")
t admin    200 "회원 목록 API(승인 대기)" "$B/api/admin/users?status=pending"
echo "     승인 대기 목록에 41 가입 회원: $(grep -c "\"userIdx\":$R41," $J/body)"
t admin    400 "비밀번호 초기화 API(승인 대기 회원)" -X POST $B/api/admin/users/$R41/password-reset
t admin    200 "승인 API" -X POST $B/api/admin/users/$R41/approve
t admin    400 "승인 API(이미 승인)" -X POST $B/api/admin/users/$R41/approve
t admin    200 "비밀번호 초기화 API" -X POST $B/api/admin/users/$R41/password-reset
echo "     임시 비밀번호 길이: $(grep -o '"tempPassword":"[^"]*"' $J/body | cut -d'"' -f4 | tr -d '\n' | wc -c)"
q "select concat('45 회원3 등급=', we_grade, ' 전문=', we_tech_yn, ' 포인트=', we_point, ' / 41 가입 회원 승인=', (select we_user_auth_yn from we_user where we_user_idx=$R41), ' 변경 필요=', (select we_user_pwd_reset_yn from we_user where we_user_idx=$R41), ' 기본 그룹 행=', (select count(*) from we_group_user where we_group_idx=1 and we_user_idx=$R41 and we_use_yn='Y')) from we_profile where we_user_idx=3"
t admin    200 "그룹 목록 API" $B/api/admin/groups
t admin    200 "그룹 관리자 후보 API" $B/api/admin/groups/managers
t admin    400 "그룹 삭제 API(기본 그룹)" -X DELETE $B/api/admin/groups/1
t admin    400 "그룹 만들기 API(등급 1을 관리자로)" -H "$JH" -d '{"name":"r045group","type":"0","info":"","ownerIdx":3}' $B/api/admin/groups
t admin    400 "그룹 만들기 API(모르는 형태)" -H "$JH" -d '{"name":"r045group","type":"5","info":"","ownerIdx":1}' $B/api/admin/groups
t admin    200 "그룹 만들기 API" -H "$JH" -d '{"name":"r045group","type":"0","info":"r045","ownerIdx":1}' $B/api/admin/groups
G=$(grep -o '"groupIdx":[0-9]*' $J/body | cut -d: -f2)
t admin    200 "그룹 회원 넣기 API" -H "$JH" -d '{"userIdxs":[3,5]}' $B/api/admin/groups/$G/users
t admin    400 "그룹 회원 넣기 API(없는 회원)" -H "$JH" -d '{"userIdxs":[3,99999]}' $B/api/admin/groups/$G/users
t admin    200 "그룹 회원 빼기 API" -X DELETE "$B/api/admin/groups/$G/users?userIdxs=5"
t admin    200 "그룹 회원 다시 넣기 API(빠진 회원 + 있는 회원)" -H "$JH" -d '{"userIdxs":[5,3]}' $B/api/admin/groups/$G/users
echo "     다시 넣기 응답: $(cat $J/body)"
q "select concat('45 그룹 ', $G, ' 회원 행(회원:사용)=', group_concat(concat(we_user_idx, ':', we_use_yn) order by we_user_idx), ' 넣은 사람=', group_concat(distinct we_ins_user)) from we_group_user where we_group_idx=$G"
t admin    200 "그룹 삭제 API" -X DELETE $B/api/admin/groups/$G
t admin    404 "지운 그룹 회원 API" $B/api/admin/groups/$G/users
q "select concat('45 지운 그룹 사용=', we_use_yn, ' 수정자=', we_upd_user, ' 회원 행 사용=', (select group_concat(we_use_yn) from we_group_user where we_group_idx=$G), ' / 기본 그룹 사용=', (select we_use_yn from we_group_info where we_group_idx=1)) from we_group_info where we_group_idx=$G"
t admin    302 "옛 회원 관리 /admin/user (→ /app/admin/users)" $B/admin/user
t admin    302 "옛 그룹 관리 /admin/group (→ /app/admin/groups)" $B/admin/group
t admin    404 "엑셀 양식 내려받기 /common/download(지움)" "$B/common/download?filaName=user_sample.xlsx"
t admin    404 "엑셀 일괄 등록 /excelUpload(지움)" -X POST $B/excelUpload
t admin    404 "옛 그룹 회원 추가 /admin/group/adduser(지움)" -X POST -d "arrayCheckId=2&checkGroupIdx=1" $B/admin/group/adduser
echo "== 46 헤더 메뉴·메뉴 관리·접근 제어 (관리자만, 일반 회원 403, 안전한 주소만, 접근 제어는 접속 주소로)"
for p in /api/admin/menus /api/admin/access /app/admin/menus /app/admin/access /admin/menu /admin/filter; do t owner 403 "일반 회원 $p" $B$p; done
t owner    403 "일반 회원 메뉴 만들기 API" -H "$JH" -d '{"name":"x","url":"/x","orderIdx":1,"accessLevel":0,"useYn":"Y"}' $B/api/admin/menus
t owner    403 "일반 회원 차단 IP 더하기 API" -H "$JH" -d '{"ip":"203.0.113.9"}' $B/api/admin/access
t owner    200 "헤더 메뉴 API(일반 회원)" $B/api/menus
echo "     일반 회원 헤더: $(grep -o '"name":"[^"]*"' $J/body | cut -d'"' -f4 | tr '\n' ' ')"
t admin    200 "헤더 메뉴 API(관리자)" $B/api/menus
echo "     관리자 헤더: $(grep -o '"name":"[^"]*"' $J/body | cut -d'"' -f4 | tr '\n' ' '), 주소: $(grep -o '"url":"[^"]*"' $J/body | cut -d'"' -f4 | tr '\n' ' ')"
q "select concat('46 V9 메뉴(M/C, 사용): ', group_concat(concat(we_menu_type, ':', we_menu_name, '=', ifnull(we_menu_url,''), '(', we_use_yn, ',', we_access_level, ')') order by we_menu_type desc, we_menu_parent_idx, we_menu_order_idx separator ' | ')) from we_menu where we_menu_type='M' or (we_menu_type='C' and we_menu_parent_idx in (select we_menu_idx from (select we_menu_idx from we_menu where we_menu_type='M') x))"
t admin    200 "메뉴 관리 목록 API" $B/api/admin/menus
TMENU=$(q "select min(we_menu_idx) from we_menu where we_menu_type='T'")
t admin    400 "메뉴 만들기 API(javascript: 주소)" -H "$JH" -d '{"name":"r046bad","url":"javascript:alert(1)","orderIdx":1,"accessLevel":0,"useYn":"Y"}' $B/api/admin/menus
t admin    400 "메뉴 만들기 API(// 주소)" -H "$JH" -d '{"name":"r046bad","url":"//example.invalid/","orderIdx":1,"accessLevel":0,"useYn":"Y"}' $B/api/admin/menus
t admin    400 "메뉴 만들기 API(모르는 등급)" -H "$JH" -d '{"name":"r046bad","url":"/x","orderIdx":1,"accessLevel":2,"useYn":"Y"}' $B/api/admin/menus
t admin    400 "메뉴 만들기 API(제목 메뉴 아래)" -H "$JH" -d "{\"parentIdx\":$TMENU,\"name\":\"r046bad\",\"url\":\"/x\",\"orderIdx\":1,\"accessLevel\":0,\"useYn\":\"Y\"}" $B/api/admin/menus
t admin    200 "메뉴 만들기 API(맨 위 묶음)" -H "$JH" -d '{"name":"r046top","url":"","orderIdx":90,"accessLevel":0,"useYn":"Y"}' $B/api/admin/menus
MT=$(grep -o '"menuIdx":[0-9]*' $J/body | cut -d: -f2)
t admin    400 "메뉴 만들기 API(하위 메뉴 주소 없음)" -H "$JH" -d "{\"parentIdx\":$MT,\"name\":\"r046child\",\"url\":\"\",\"orderIdx\":1,\"accessLevel\":1,\"useYn\":\"Y\"}" $B/api/admin/menus
t admin    200 "메뉴 만들기 API(하위)" -H "$JH" -d "{\"parentIdx\":$MT,\"name\":\"r046child\",\"url\":\"/app/tags\",\"orderIdx\":1,\"accessLevel\":1,\"useYn\":\"Y\"}" $B/api/admin/menus
MC2=$(grep -o '"menuIdx":[0-9]*' $J/body | cut -d: -f2)
t owner    200 "헤더 메뉴 API(새 메뉴 보임)" $B/api/menus
echo "     일반 회원 헤더에 r046child: $(grep -c 'r046child' $J/body)"
t admin    400 "메뉴 지우기 API(하위가 있음)" -X DELETE $B/api/admin/menus/$MT
t admin    200 "메뉴 고치기 API(숨김)" -X PUT -H "$JH" -d '{"name":"r046child","url":"/app/tags","orderIdx":1,"accessLevel":1,"useYn":"N"}' $B/api/admin/menus/$MC2
t owner    200 "헤더 메뉴 API(숨긴 메뉴 빠짐)" $B/api/menus
echo "     일반 회원 헤더에 r046child: $(grep -c 'r046child' $J/body)"
t admin    404 "메뉴 고치기 API(제목 메뉴는 다루지 않음)" -X PUT -H "$JH" -d '{"name":"x","url":"/x","orderIdx":1,"accessLevel":1,"useYn":"Y"}' $B/api/admin/menus/$TMENU
t admin    200 "메뉴 지우기 API(하위)" -X DELETE $B/api/admin/menus/$MC2
t admin    200 "메뉴 지우기 API(맨 위)" -X DELETE $B/api/admin/menus/$MT
t admin    404 "옛 하위 메뉴 API(지움)" $B/api/admin/menus/$MT/children
t admin    200 "접근 제어 목록 API" $B/api/admin/access
CIP=$(grep -o '"currentIp":"[^"]*"' $J/body | cut -d'"' -f4)
echo "     관리자 접속 주소(서버 판정): $CIP"
t admin    400 "차단 IP 더하기 API(형식 아님)" -H "$JH" -d '{"ip":"example.invalid"}' $B/api/admin/access
t admin    400 "차단 IP 더하기 API(자기 주소)" -H "$JH" -d "{\"ip\":\"$CIP\"}" $B/api/admin/access
t admin    200 "차단 IP 더하기 API" -H "$JH" -d '{"ip":"203.0.113.7"}' $B/api/admin/access
t admin    409 "차단 IP 더하기 API(이미 막음)" -H "$JH" -d '{"ip":"203.0.113.7"}' $B/api/admin/access
t admin    200 "차단 IP 더하기 API(IPv6)" -H "$JH" -d '{"ip":"2001:db8::1"}' $B/api/admin/access
t owner    200 "막은 IP를 X-Forwarded-For로 보내도 영향 없음(헤더는 보지 않음)" -H "X-Forwarded-For: 203.0.113.7" $B/api/menus
t admin    200 "막은 IP 아닌 위장 헤더로 관리자도 그대로" -H "X-Forwarded-For: 2001:db8::1" $B/api/admin/access
A46=$(q "select we_access_idx from we_access where we_target_ip='203.0.113.7'")
t admin    200 "차단 풀기 API" -X DELETE $B/api/admin/access/$A46
t admin    404 "차단 풀기 API(이미 풂)" -X DELETE $B/api/admin/access/$A46
t admin    200 "차단 IP 다시 더하기 API(같은 행을 다시 사용)" -H "$JH" -d '{"ip":"203.0.113.7"}' $B/api/admin/access
q "select concat('46 접근 제어 행: ', group_concat(concat(we_target_ip, '=', we_use_yn) order by we_access_idx separator ' '), ', 203.0.113.7 행 수=', sum(we_target_ip='203.0.113.7')) from we_access"
for ip in 203.0.113.7 2001:db8:0:0:0:0:0:1; do t admin 200 "정리: 차단 풀기 API $ip" -X DELETE $B/api/admin/access/$(q "select we_access_idx from we_access where we_target_ip='$ip'"); done
t admin    302 "옛 메뉴 관리 /admin/menu (→ /app/admin/menus)" $B/admin/menu
t admin    302 "옛 접근 제어 /admin/filter (→ /app/admin/access)" $B/admin/filter
t admin    404 "옛 접근 제어 등록 /admin/filter/create(지움)" -X POST -d "targetIp=203.0.113.8" $B/admin/filter/create
echo "== 47 옛 형식(GLIDER) 문서: 원문만(HTML 없음), 수정하면 마크다운 문서(옛 본은 리비전 백업), 옛 주소는 React로 이동"
pc $J/editor -o $J/body -H "$JH" -d '{"title":"r047glider","markdown":"x","tags":["r047tag"]}' $B/api/spaces/2/wikis
G=$(sed -n 's/.*"wikiIdx":\([0-9]*\).*/\1/p' $J/body)
q "update we_wiki set we_wiki_format='GLIDER', we_wiki_text='[b]r047bold[/b] <script>alert(1)</script>', we_wiki_markup='' where we_wiki_idx=$G"
echo "     옛 형식 문서 $G (SQL로 형식을 GLIDER로)"
t stranger 403 "옛 형식 문서 보기 API(볼 수 없는 공간)" $B/api/wikis/$G
t viewer   200 "옛 형식 문서 보기 API" $B/api/wikis/$G
echo "     응답: $(grep -o '"format":"[A-Z]*"\|"source":"[^"]*"' $J/body | tr '\n' ' ') html 칸: $(grep -c '"html"' $J/body), markdown 칸: $(grep -c '"markdown"' $J/body)"
t viewer   403 "옛 형식 문서 수정 API(볼 권한만)" -X PUT -H "$JH" -d '{"title":"hacked","markdown":"hacked","baseRevision":1}' $B/api/wikis/$G
t editor   409 "옛 형식 문서 수정 API(옛 리비전)" -X PUT -H "$JH" -d '{"title":"r047glider","markdown":"late","baseRevision":0}' $B/api/wikis/$G
t editor   200 "옛 형식 문서 수정 API(마크다운으로 저장)" -X PUT -H "$JH" -d '{"title":"r047glider","markdown":"**r047bold**","tags":["r047tag"],"baseRevision":1}' $B/api/wikis/$G
t viewer   200 "바뀐 문서 보기 API" $B/api/wikis/$G
echo "     응답: $(grep -o '"format":"[A-Z]*"\|"revision":[0-9]*\|"source"' $J/body | tr '\n' ' ') html: $(grep -o '"html":"[^"]*"' $J/body)"
q "select concat('47 문서 형식=', w.we_wiki_format, ' 리비전=', w.we_wiki_revision, ' 원문=', w.we_wiki_text, ' / 백업(리비전 1) 형식=', (select b.we_wiki_format from we_wiki_bak b where b.we_wiki_idx=w.we_wiki_idx and b.we_wiki_revision=1 order by b.we_bak_idx desc limit 1), ' 원문=', (select b.we_wiki_text from we_wiki_bak b where b.we_wiki_idx=w.we_wiki_idx and b.we_wiki_revision=1 order by b.we_bak_idx desc limit 1)) from we_wiki w where w.we_wiki_idx=$G"
t editor   400 "옛 형식 리비전 되돌리기 API(그대로 400)" -H "$JH" -d '{"baseRevision":2}' $B/api/wikis/$G/revisions/1/restore
for p in "/wiki/$G" "/wiki/edit/$G" "/wiki/engine/$G" "/wiki/new/2" "/wiki/new/2/$G" "/template/list"; do echo "     옛 주소 $p → $(pc $J/viewer -o /dev/null -w '%{http_code} %{redirect_url}' $B$p | sed "s#$B##")"; done
echo "== 48 오류 화면(/error: 화면 요청은 HTML, /api/**는 JSON), JSP·옛 정적 파일·옛 JSON 주소 삭제"
h1(){ grep -o '<h1>[^<]*' $J/body | sed 's/<h1>//'; }
t viewer   404 "없는 화면 주소 (HTML)" $B/r048/no-such
echo "     형식: $(pc $J/viewer -o /dev/null -w '%{content_type}' $B/r048/no-such), 제목: $(pc $J/viewer -o $J/body $B/r048/no-such; h1), JSP 흔적: $(grep -c 'resource/glider\|Caution' $J/body)"
t viewer   404 "없는 API 주소 (JSON)" $B/api/r048-no-such
t viewer   404 "없는 API 주소 POST (JSON, 토큰 있음)" -X POST $B/api/r048-no-such
echo "     본문: $(cat $J/body)"
t viewer   400 "화면 요청의 요청 값 오류 /space/main/abc (HTML)" $B/space/main/abc
echo "     제목: $(h1)"
t viewer   403 "일반 회원의 관리자 화면 /app/admin (HTML)" $B/app/admin
echo "     제목: $(h1)"
t viewer   403 "일반 회원의 관리자 API (JSON)" $B/api/admin/users
t viewer   403 "일반 회원의 관리자 API POST (JSON)" -X POST -H "$JH" -d '{}' $B/api/admin/menus
t guest    302 "비로그인의 없는 주소 (로그인 필요)" $B/r048/no-such
t guest    404 "비로그인의 없는 화면 파일 /app/assets/r048-none.js (HTML)" $B/app/assets/r048-none.js
echo "     제목: $(h1)"
for p in /resource/libs/jquery/jquery-1.7.2.js /resource/glider/common/wiki.js /resource/glider/front/css/common.css /resource/glider/front/images/default_img.jpg /resource/data/visitCountInfo.dat; do
  t viewer 404 "옛 정적 파일 $p (지움)" $B$p
done
t admin    404 "옛 예시 파일 /resource/data/visitCountInfo.dat (관리자도 지움)" $B/resource/data/visitCountInfo.dat
t guest    302 "비로그인의 옛 jQuery (security=none 규칙 지움, 로그인 필요)" $B/resource/libs/jquery/jquery-1.7.2.js
for p in /menu/T /menu/sub/T "/menu/headerMenu?weMenuIdx=12&menuId=head_12" "/common/userinfo?weUserIdx=1" "/user/viewProfile?weUserIdx=1" /tempupload; do
  t viewer 404 "옛 JSON·화면 주소 GET $p (지움)" "$B$p"
done
t viewer   404 "옛 메뉴 권한 확인 GET /api/authority/wiki (지움, JSON)" "$B/api/authority/wiki?spaceIdx=2"
t viewer   404 "옛 업로드 POST /registUpload (지움)" -X POST $B/registUpload
t viewer   404 "옛 인맥 추가 POST /user/addfriend (지움)" -d arrayCheckId=2 $B/user/addfriend
t viewer   405 "옛 공간 확인 POST /space/checkSearchSpaceInfo (지움, /space/{번호}는 GET만)" -d spaceIdx=2 $B/space/checkSearchSpaceInfo
echo "== DB 확인"
q "select concat('위키', we_wiki_idx, ' 공간=', we_space_idx, ' 제목=', we_wiki_title, ' 리비전=', we_wiki_revision) from we_wiki where we_wiki_idx=$W"
q "select concat('댓글', we_wiki_comment_idx, '=', we_bbs_text, ' 사용=', we_use_yn) from we_wiki_comment where we_wiki_comment_idx=${MC:-0}"
q "select concat('마크다운 위키', we_wiki_idx, ' 형식=', we_wiki_format, ' 공간=', we_space_idx, ' 제목=', we_wiki_title, ' 리비전=', we_wiki_revision, ' 본문=', we_wiki_text, ' 보호=', we_wiki_protect) from we_wiki where we_wiki_idx=${MW:-0}"
q "select concat('공간2 이름=', we_space_name, ' 조회=', we_view_privacy, ' 수정=', we_edit_privacy) from we_space where we_space_idx=2"
q "select concat('글', we_bbs_idx, ' 제목=', we_bbs_title, ' 사용=', we_use_yn) from we_bbs where we_bbs_idx=$BBS"
q "select concat('게시판댓글', we_bbs_comment_idx, '=', we_bbs_text, ' 사용=', we_use_yn) from we_bbs_comment where we_bbs_comment_idx=$BC"
q "select concat('위키댓글', we_wiki_comment_idx, '=', we_bbs_text, ' 사용=', we_use_yn) from we_wiki_comment where we_wiki_comment_idx=$WC"
q "select concat('stranger 쓴 위키·글·댓글 수=', (select count(*) from we_wiki where we_ins_user=5)+(select count(*) from we_bbs where we_ins_user=5)+(select count(*) from we_wiki_comment where we_ins_user=5))"
q "select concat('가입 신청', we_space_join_idx, ' 상태=', we_join_status) from we_space_join where we_space_join_idx=$SJ"
q "select concat('템플릿', we_template_idx, ' 사용=', we_use_yn) from we_template where we_template_idx=$TPL"
q "select concat('첨부', we_file_idx, ' 사용=', we_use_yn) from we_wiki_file where we_file_idx=$WF"
q "select concat('32 첨부 ', we_file_save_name, ' 위키=', we_wiki_idx, ' 리비전=', we_wiki_revision, ' 사용=', we_use_yn) from we_wiki_file where we_file_save_name='${UP:-none}'"
q "select concat('32 하위 글 ', we_wiki_idx, ' 공간=', we_space_idx, ' 글타래=', we_wiki_parent_idx, ' 깊이=', we_wiki_depth_idx, ' 형식=', we_wiki_format) from we_wiki where we_wiki_title='r032child'"
q "select concat('32 템플릿 ', we_template_idx, ' 형식=', we_template_format, ' 사용=', we_use_yn) from we_template where we_template_idx=${MT:-0}"
