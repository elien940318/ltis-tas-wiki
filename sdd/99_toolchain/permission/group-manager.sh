# 그룹 관리자의 그룹 회원 관리 확인 (82, R-083). 시험 계정(R-075, testdata MODE=accounts 또는 organized)으로 돌린다.
# 사용(저장소 루트, Git Bash, 앱이 떠 있어야 함): bash sdd/99_toolchain/permission/group-manager.sh
# 개발팀장(t02, "[시험] 개발팀" 그룹 관리자)이 튼튼이(user@taswiki.local)를 넣고 빼며, 운영팀장(t03)·개발자(t04, 등급 1)는 403인지,
# 넣으면 "[시험] 권한 2 개발팀" 공간을 바로 보고 빼면 바로 못 보는지 확인한다. 끝에 이 도구가 만든 그룹 회원 행을 지운다.
# 각 줄: OK|!! 확인 내용. MSYS_NO_PATHCONV=1을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라짐).
B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/group-manager}; mkdir -p $J
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
q(){ MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider -N -e "$1" 2>/dev/null; }
ok(){ if [ "$1" = "$2" ]; then echo "OK $3 ($1)"; else echo "!! $3: 기대 [$2] 실제 [$1]"; fi; }
has(){ if grep -q -- "$2" "$1"; then echo "OK $3"; else echo "!! $3: [$2] 없음 — $(head -c 200 "$1")"; fi; }
hasnt(){ if grep -q -- "$2" "$1"; then echo "!! $3: [$2] 있음"; else echo "OK $3"; fi; }
code(){ pc "$@" -o $J/body -w '%{http_code}'; }
JH='Content-Type: application/json'

# 번호는 시험 데이터를 다시 만들면 바뀌므로 이름으로 찾는다
G=$(q "select we_group_idx from we_group_info where we_group_name='[시험] 개발팀' and we_use_yn='Y' limit 1")
OG=$(q "select we_group_idx from we_group_info where we_group_name='[시험] 운영팀' and we_use_yn='Y' limit 1")
S=$(q "select we_space_idx from we_space where we_space_name='[시험] 권한 2 개발팀' and we_use_yn='Y' limit 1")
LEAD=$(q "select we_user_idx from we_user where we_user_id='t02.devlead@taswiki.local'")
TT=$(q "select we_user_idx from we_user where we_user_id='user@taswiki.local'")
if [ -z "$G" ] || [ -z "$OG" ] || [ -z "$S" ] || [ -z "$LEAD" ] || [ -z "$TT" ]; then echo "!! 시험 데이터 없음(그룹 $G·$OG, 공간 $S, 회원 $LEAD·$TT). testdata MODE=organized를 먼저"; exit 1; fi
ok "$(q "select we_group_owner from we_group_info where we_group_idx=$G")" "$LEAD" "전제: 개발팀 그룹 관리자는 개발팀장"
if [ "$(q "select count(*) from we_group_user where we_group_idx=$G and we_user_idx=$TT and we_use_yn='Y'")" != 0 ]; then
  echo "!! 전제: 튼튼이가 이미 개발팀 그룹 회원이다. 관리자 화면에서 빼고 다시 돌린다"; exit 1; fi
BEFORE=$(q "select count(*) from we_group_user where we_group_idx=$G and we_user_idx=$TT")

L=$J/lead; O=$J/ops; D=$J/dev; T=$J/tt; A=$J/admin; rm -f $L $O $D $T $A
pc $L -o /dev/null -d 'j_username=t02.devlead@taswiki.local&j_password=taswiki1234' $B/user/login
pc $O -o /dev/null -d 'j_username=t03.opslead@taswiki.local&j_password=taswiki1234' $B/user/login
pc $D -o /dev/null -d 'j_username=t04.dev@taswiki.local&j_password=taswiki1234' $B/user/login
pc $T -o /dev/null -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login
pc $A -o /dev/null -d 'j_username=admin@taswiki.local&j_password=taswiki1234' $B/user/login

echo "== 목록"
ok "$(code $L $B/api/me/groups)" 200 "개발팀장 내 그룹"; has $J/body "\"groupIdx\":$G," "개발팀장 내 그룹에 개발팀"; hasnt $J/body "\"groupIdx\":$OG," "개발팀장 내 그룹에 운영팀 없음"
ok "$(code $D $B/api/me/groups)" 200 "개발자(등급 1) 내 그룹"; ok "$(cat $J/body)" '{"data":[]}' "개발자(등급 1)는 빈 목록"
ok "$(code $L $B/api/me/groups/$G/users)" 200 "개발팀장: 개발팀 회원 목록"; has $J/body "\"userIdx\":$LEAD,[^}]*\"manager\":true" "그룹 관리자 표시"; hasnt $J/body '"userId"' "아이디는 내보내지 않음"
ok "$(code $O $B/api/me/groups/$G/users)" 403 "운영팀장(남의 그룹 관리자): 개발팀 회원 목록"
ok "$(code $D $B/api/me/groups/$G/users)" 403 "개발자(그룹 회원, 등급 1): 개발팀 회원 목록"
ok "$(code $L $B/api/me/groups/999999999/users)" 404 "없는 그룹"

echo "== 넣기"
ok "$(code $T $B/api/spaces/$S)" 403 "넣기 전: 튼튼이는 개발팀 공간을 못 봄"
ok "$(code $O -H "$JH" -d "{\"userIdxs\":[$TT]}" $B/api/me/groups/$G/users)" 403 "운영팀장이 개발팀에 넣기"
ok "$(code $D -H "$JH" -d "{\"userIdxs\":[$TT]}" $B/api/me/groups/$G/users)" 403 "개발자(등급 1)가 넣기"
ok "$(q "select count(*) from we_group_user where we_group_idx=$G and we_user_idx=$TT and we_use_yn='Y'")" 0 "403 뒤 DB 그대로"
ok "$(code $L -H "$JH" -d '{"userIdxs":[]}' $B/api/me/groups/$G/users)" 400 "빈 목록 넣기 400"
ok "$(curl -s -c $L -b $L -o /dev/null -w '%{http_code}' -H "$JH" -d "{\"userIdxs\":[$TT]}" $B/api/me/groups/$G/users)" 403 "CSRF 토큰 없이 403"
X=$J/guest; rm -f $X
ok "$(code $X -H "$JH" -d "{\"userIdxs\":[$TT]}" $B/api/me/groups/$G/users)" 401 "로그인 없이(CSRF 토큰은 있음) 401"
ok "$(code $L -H "$JH" -d "{\"userIdxs\":[$TT]}" $B/api/me/groups/$G/users)" 200 "개발팀장이 튼튼이를 개발팀에 넣기"; has $J/body '"added":1' "새로 넣은 회원 1명"
ok "$(q "select we_ins_user from we_group_user where we_group_idx=$G and we_user_idx=$TT and we_use_yn='Y'")" "$LEAD" "DB: 넣은 사람은 개발팀장"
ok "$(code $T $B/api/spaces/$S)" 200 "넣은 뒤: 튼튼이가 개발팀 공간을 바로 봄"
ok "$(code $A $B/api/admin/groups/$G/users)" 200 "관리자 화면 API에도 보임"; has $J/body "\"userIdx\":$TT," "관리자 그룹 회원 목록에 튼튼이"

echo "== 빼기"
ok "$(code $L -X DELETE "$B/api/me/groups/$G/users?userIdxs=$LEAD")" 400 "그룹 관리자 본인 빼기 400"
ok "$(code $L -X DELETE "$B/api/me/groups/$G/users?userIdxs=x")" 400 "번호가 아닌 값 400"
ok "$(code $O -X DELETE "$B/api/me/groups/$G/users?userIdxs=$TT")" 403 "운영팀장이 개발팀에서 빼기"
ok "$(code $L -X DELETE "$B/api/me/groups/$G/users?userIdxs=$TT")" 200 "개발팀장이 튼튼이를 빼기"
ok "$(code $T $B/api/spaces/$S)" 403 "뺀 뒤: 튼튼이는 다시 못 봄(R-068)"

# 이 도구가 만든 행만 지운다(시작 전에 없던 행이 새로 생겼으면 지우고, 전에 있던 빠진 행은 남긴다)
if [ "$BEFORE" = 0 ]; then q "delete from we_group_user where we_group_idx=$G and we_user_idx=$TT"; fi
ok "$(q "select count(*) from we_group_user where we_group_idx=$G and we_user_idx=$TT")" "$BEFORE" "정리: 그룹 회원 행 수가 시작 전과 같음"
echo "== 끝(위 줄에 !!가 없어야 한다)"
