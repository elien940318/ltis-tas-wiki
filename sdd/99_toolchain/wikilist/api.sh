# 위키 목록 API·옛 주소 이동·시험 주소 삭제·홍보 자료 삭제 확인 (F21, 2026-11-25 R-019 9-1·R-049, 34-wiki-list-screens)
# 사용(저장소 루트, Git Bash, 앱이 떠 있어야 함): bash sdd/99_toolchain/wikilist/api.sh
# 개발 DB(공간 1)에 위키를 만들고 고친다. 먼저 백업하고 끝나면 되돌린다(README).
# 각 줄: OK|!! 확인 내용. MSYS_NO_PATHCONV=1을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라짐).
B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/wikilist-api}; mkdir -p $J
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
q(){ MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider -N -e "$1" 2>/dev/null; }
ok(){ if [ "$1" = "$2" ]; then echo "OK $3 ($1)"; else echo "!! $3: 기대 [$2] 실제 [$1]"; fi; }
has(){ if grep -q -- "$2" "$1"; then echo "OK $3"; else echo "!! $3: [$2] 없음 — $(head -c 200 "$1")"; fi; }
hasnt(){ if grep -qi -- "$2" "$1"; then echo "!! $3: [$2] 있음"; else echo "OK $3"; fi; }
# 대소문자 구분(화면 JS 객체 GliderWiki·자원 경로 /resource/glider/는 원본 이름이지만 홍보가 아니다)
hasntc(){ if grep -q -- "$2" "$1"; then echo "!! $3: [$2] 있음"; else echo "OK $3"; fi; }
code(){ curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' "$@"; }
JH='Content-Type: application/json'
U=$J/user; G=$J/guest; rm -f $U $G
pc $U -o /dev/null -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login

echo "== 옛 주소 → React (메뉴·JSP 헤더 검색창·태그 구름 링크)"
ok "$(code $B/wiki/mywiki)" "302 $B/app/my/wikis" "내 위키목록"
ok "$(code "$B/search?qry=%ED%9A%8C%EC%9D%98%20%EB%A1%9D")" "302 $B/app/search?q=%ED%9A%8C%EC%9D%98%20%EB%A1%9D" "검색(한글·공백 인코딩)"
ok "$(code "$B/search?qry=")" "302 $B/app/search" "빈 검색"
ok "$(code $B/space/tag)" "302 $B/app/tags" "키워드 목록"
ok "$(code "$B/space/tag/r034tag")" "302 $B/app/tags?tag=r034tag" "키워드의 위키"
ok "$(code $B/template)" "302 $B/app/templates/new" "템플릿 생성하기"
ok "$(code $B/template/list)" "302 $B/app/templates" "템플릿 목록"
ok "$(code $B/template/view/5)" "302 $B/app/templates/5" "템플릿 보기"

echo "== 지운 시험용 주소 (R-049) → 404"
for p in /sysinfo /list /syntax /calendar /wiki/list/1; do ok "$(code $B$p)" "404 " "GET $p"; done
ok "$(pc $U -o /dev/null -w '%{http_code}' -X POST $B/upload)" 404 "POST /upload"
ok "$(pc $U -o /dev/null -w '%{http_code}' -X POST $B/calendar)" 404 "POST /calendar"

echo "== 새 API: 비로그인 401"
for p in /api/me/wikis "/api/search/wikis?q=x" /api/tags "/api/tags/wikis?tag=x"; do
  ok "$(curl -s -o $J/g -w '%{http_code}' "$B$p")" 401 "비로그인 $p"
done
has $J/g '"code":"UNAUTHORIZED"' "401 JSON"

echo "== 시험 문서 (공간 1, 마크다운)"
mk(){ pc $U -o $J/mk -w '%{http_code}' -H "$JH" --data-binary @$1 $B/api/spaces/1/wikis > $J/code; sed -n 's/.*"wikiIdx":\([0-9]*\).*/\1/p' $J/mk; }
printf '{"title":"r034 회의록 100%%","markdown":"본문에는 검색어가 없다","tags":["r034tag"]}' > $J/w1.json
printf '{"title":"r034 본문 문서","markdown":"이 본문에 회의록이 있다","tags":["r034tag","r034 둘"]}' > $J/w2.json
W1=$(mk $J/w1.json); W2=$(mk $J/w2.json); ok "$(cat $J/code)" 200 "작성 (W1=$W1 W2=$W2)"

echo "== 검색 (제목+본문, LIKE 이스케이프, 검색어 검사)"
curl -s -b $U "$B/api/search/wikis?q=%ED%9A%8C%EC%9D%98%EB%A1%9D" > $J/s1   # 회의록
has $J/s1 "\"wikiIdx\":$W1," "제목에만 있는 말로 찾음(옛 검색은 본문만)"; has $J/s1 "\"wikiIdx\":$W2," "본문에 있는 말로 찾음"
ok "$(grep -o '"wikiIdx":[0-9]*' $J/s1 | head -1)" "\"wikiIdx\":$W1" "제목에 있는 문서가 먼저"
has $J/s1 '"truncated":false' "truncated"; has $J/s1 '"spaceName":' "공간 이름"; hasntc $J/s1 "\"markdown\":" "본문은 내보내지 않음"
curl -s -b $U "$B/api/search/wikis?q=100%25" > $J/s2; has $J/s2 "\"wikiIdx\":$W1," "%는 글자 그대로(100%)"; hasnt $J/s2 "\"wikiIdx\":$W2," "%가 아무 글자와 맞지 않음"
curl -s -b $U "$B/api/search/wikis?q=r034_" > $J/s3; has $J/s3 '"items":\[\]' "_는 글자 그대로(r034_ 없음)"
ok "$(curl -s -b $U -o $J/s4 -w '%{http_code}' "$B/api/search/wikis?q=%20%20")" 400 "빈 검색어 400"; has $J/s4 '"code":"BAD_REQUEST"' "400 JSON"
L=$(printf 'a%.0s' $(seq 1 101)); ok "$(curl -s -b $U -o /dev/null -w '%{http_code}' "$B/api/search/wikis?q=$L")" 400 "101자 400"

echo "== 내 위키"
curl -s -b $U $B/api/me/wikis > $J/m; has $J/m "\"wikiIdx\":$W1," "내가 만든 위키"; has $J/m '"format":"MARKDOWN"' "형식"; has $J/m '"createdAt":"20' "작성일 문자열"

echo "== 키워드 (지금 리비전 기준)"
curl -s -b $U $B/api/tags > $J/t1; has $J/t1 '{"tag":"r034tag","wikiCount":2}' "태그와 문서 수"; has $J/t1 '"tag":"r034 둘"' "공백 있는 태그"
curl -s -b $U "$B/api/tags/wikis?tag=r034%20%EB%91%98" > $J/t2; has $J/t2 "\"wikiIdx\":$W2," "공백·한글 태그의 위키"; hasnt $J/t2 "\"wikiIdx\":$W1," "다른 태그의 위키는 없음"
printf '{"title":"r034 본문 문서","markdown":"이 본문에 회의록이 있다","tags":["r034new"],"baseRevision":1}' > $J/e.json
ok "$(pc $U -o /dev/null -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/e.json $B/api/wikis/$W2)" 200 "W2 태그를 바꿔 수정(리비전 2)"
curl -s -b $U $B/api/tags > $J/t3; has $J/t3 '{"tag":"r034tag","wikiCount":1}' "옛 리비전의 태그는 세지 않음"; hasnt $J/t3 '"tag":"r034 둘"' "빠진 태그"; has $J/t3 '"tag":"r034new"' "새 태그"
ok "$(curl -s -b $U -o /dev/null -w '%{http_code}' "$B/api/tags/wikis?tag=")" 400 "빈 태그 400"

echo "== 템플릿 목록의 작성일 (34)"
printf '{"name":"r034 템플릿","markdown":"## x"}' > $J/tp.json
pc $U -o $J/tp -H "$JH" --data-binary @$J/tp.json $B/api/markdown/templates; TP=$(sed -n 's/.*"templateIdx":\([0-9]*\).*/\1/p' $J/tp)
curl -s -b $U $B/api/markdown/templates > $J/tl; has $J/tl "\"templateIdx\":$TP" "목록"; has $J/tl "\"name\":\"r034 템플릿\"" "이름"; has $J/tl '"createdAt":"20' "작성일"
pc $U -o /dev/null -X DELETE $B/api/markdown/templates/$TP

echo "== 홍보 자료 삭제 (R-049)"
curl -s -b $U $B/dashboard > $J/d; curl -s -c $G -b $G $B/ > $J/i
for f in d i; do for w in gliderwiki.org GLiDER "OpenSource Team" about_glider glider_license glider_support "기술지원 및 교육" "라이센스 정책"; do hasntc $J/$f "$w" "$( [ $f = d ] && echo 대시보드 || echo 로그인 화면): $w"; done; done
has $J/d "href=\"/app/tags?tag=r034tag\"" "대시보드 태그 구름 → React 키워드(인코딩, 지금 리비전·볼 수 있는 공간 기준)"; hasntc $J/d "/space/tag/" "태그 구름이 옛 주소를 쓰지 않음"
curl -s -b $U $B/app/dashboard > $J/ad; curl -s $B/app/login > $J/al   # 86: 옛 주소(/dashboard, /)는 48 뒤 이동(302)만 해서 본문이 비어 React 주소를 직접 받는다
has $J/ad '<title>Wiki - LTIS</title>' "대시보드 탭 제목(86: 운영 서비스와 같게)"; has $J/al '<title>Wiki - LTIS</title>' "로그인 화면 탭 제목"
for p in jquery-about-glider.js jquery-glider-license.js jquery-glider-support.js; do ok "$(curl -s -b $U -o /dev/null -w '%{http_code}' $B/resource/libs/plugin/$p)" 404 "플러그인 $p 없음"; done
ok "$(q "select count(*) from we_menu where we_menu_type='S' and we_menu_name in ('Wiki란','GLiDER소개','라이센스정책','다운로드','Wiki 100% 활용하기','Wiki 버전정보','후원하기')")" 0 "시스템 홍보 메뉴 7개 없음(V6)"
ok "$(q "select count(*) from we_menu where we_menu_type='S' and we_menu_url='/dashboard'")" 1 "둘러보기는 남음"
ok "$(q "select concat(version,' ',success) from flyway_schema_history where version='6'")" "6 1" "V6 적용"
