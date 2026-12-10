# 템플릿 고치기 API 확인 (81, R-082). 만들기 → 작성자 고치기 → 남(등급 1) 고치기 403 → 관리자 고치기 → 400·404·401·CSRF → 목록·보기의 canEdit → 지운 것 404.
# 사용(저장소 루트, Git Bash, 앱이 떠 있어야 함): bash sdd/99_toolchain/markdown/template-edit.sh
# 개발 계정(user·admin)과 시험 계정 t07.viewer(R-075, 없으면 그 줄만 !!)를 쓴다. 만든 템플릿은 끝에 DB에서 지워 시험 데이터에 남기지 않는다.
# 각 줄: OK|!! 확인 내용. MSYS_NO_PATHCONV=1을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라짐).
# 한글 본문은 파일로 보낸다(--data-binary @파일. Windows 명령줄 인자는 CP949로 넘어간다).
B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/template-edit}; mkdir -p $J
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
q(){ MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider -N -e "$1" 2>/dev/null; }
ok(){ if [ "$1" = "$2" ]; then echo "OK $3 ($1)"; else echo "!! $3: 기대 [$2] 실제 [$1]"; fi; }
has(){ if grep -q -- "$2" "$1"; then echo "OK $3"; else echo "!! $3: [$2] 없음 — $(head -c 200 "$1")"; fi; }
JH='Content-Type: application/json'
U=$J/user; O=$J/other; A=$J/admin; rm -f $U $O $A
pc $U -o /dev/null -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login
pc $O -o /dev/null -d 'j_username=t07.viewer@taswiki.local&j_password=taswiki1234' $B/user/login
pc $A -o /dev/null -d 'j_username=admin@taswiki.local&j_password=taswiki1234' $B/user/login
# 본문 JSON을 파일에 써서 보낸다
body(){ printf '%s' "$1" > $J/req.json; echo "@$(cygpath -m $J/req.json)"; }
put(){ pc $1 -o $J/body -w '%{http_code}' -X PUT -H "$JH" --data-binary "$(body "$2")" $B/api/markdown/templates/$3; }

pc $U -o $J/body -H "$JH" --data-binary "$(body '{"name":"r082 시험","markdown":"## 처음"}')" $B/api/markdown/templates
T=$(sed -n 's/.*"templateIdx":\([0-9]*\).*/\1/p' $J/body); ok "$([ -n "$T" ] && echo made)" made "작성자가 템플릿을 만듦($T)"

ok "$(put $U '{"name":"  r082 고침 ","markdown":"## 고친 본문\n- 항목"}' $T)" 200 "작성자 고치기"
ok "$(q "select concat(we_template_name,'|',we_template_text like '## 고친 본문%','|',we_upd_user is not null) from we_template where we_template_idx=$T")" "r082 고침|1|1" "DB: 이름 앞뒤 공백 지움·원문·고친 사람"
ok "$(put $O '{"name":"남이 고침","markdown":"## x"}' $T)" 403 "남(등급 1)의 고치기"
ok "$(q "select we_template_name from we_template where we_template_idx=$T")" "r082 고침" "403 뒤 DB 그대로"
ok "$(put $A '{"name":"r082 관리자","markdown":"## 관리자"}' $T)" 200 "관리자(등급 9) 고치기"
ok "$(put $U '{"name":"   ","markdown":"## x"}' $T)" 400 "빈 이름 400"
ok "$(put $U '{"name":"r082","markdown":"  "}' $T)" 400 "빈 본문 400"
ok "$(put $U '{"name":"r082","markdown":"## x"}' 999999999)" 404 "없는 템플릿 404"
G=$J/guest; rm -f $G
ok "$(pc $G -o /dev/null -w '%{http_code}' -X PUT -H "$JH" -d '{"name":"x","markdown":"x"}' $B/api/markdown/templates/$T)" 401 "로그인 없이(CSRF 토큰은 있음) 401"
ok "$(curl -s -c $U -b $U -o /dev/null -w '%{http_code}' -X PUT -H "$JH" -d '{"name":"x","markdown":"x"}' $B/api/markdown/templates/$T)" 403 "CSRF 토큰 없이 403"

curl -s -b $U $B/api/markdown/templates/$T > $J/v; has $J/v '"canEdit":true' "보기: 작성자 canEdit true"; has $J/v '"name":"r082 관리자"' "보기: 관리자가 고친 이름"
curl -s -b $O $B/api/markdown/templates/$T > $J/v; has $J/v '"canEdit":false' "보기: 남 canEdit false"
curl -s -b $O $B/api/markdown/templates > $J/l; has $J/l "\"templateIdx\":$T,[^}]*\"canEdit\":false" "목록: 남 canEdit false"
curl -s -b $A $B/api/markdown/templates > $J/l; has $J/l "\"templateIdx\":$T,[^}]*\"canEdit\":true" "목록: 관리자 canEdit true"

ok "$(pc $U -o /dev/null -w '%{http_code}' -X DELETE $B/api/markdown/templates/$T)" 200 "작성자 지우기"
ok "$(put $U '{"name":"r082","markdown":"## x"}' $T)" 404 "지운 템플릿 고치기 404"
q "delete from we_template where we_template_idx=$T"
ok "$(q "select count(*) from we_template where we_template_idx=$T")" 0 "시험 템플릿을 DB에서 지움"
echo "== 끝(위 줄에 !!가 없어야 한다)"
