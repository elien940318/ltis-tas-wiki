# 옛 위키 변환기 확인 (F20, R-017 sdd 33-glider-converter)
# 사용(저장소 루트, Git Bash, 앱이 떠 있어야 함): bash sdd/99_toolchain/converter/run.sh build 뒤 bash sdd/99_toolchain/converter/check.sh
# 개발 DB에 옛 형식(GLIDER) 위키·리비전·템플릿을 옛 저장 경로로 만들고 변환·되돌리기를 한다. 먼저 백업하고 끝나면 되돌린다(README).
# 각 줄: OK|!! 확인 내용. MSYS_NO_PATHCONV=1을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라짐).
B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/converter-check}; mkdir -p $J
D=$(dirname "$0")
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
q(){ MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider -N -e "$1" 2>/dev/null; }
ok(){ if [ "$1" = "$2" ]; then echo "OK $3 ($1)"; else echo "!! $3: 기대 [$2] 실제 [$1]"; fi; }
has(){ if grep -q -- "$2" "$1"; then echo "OK $3"; else echo "!! $3: [$2] 없음 — $(head -c 300 "$1")"; fi; }
hasnt(){ if grep -qi -- "$2" "$1"; then echo "!! $3: [$2] 있음"; else echo "OK $3"; fi; }
# 폼 값(UTF-8 퍼센트 인코딩). 한글을 명령줄로 넘기지 않으려고 파일에서 읽는다
enc(){ od -An -tx1 -v "$1" | tr -d ' \n' | sed 's/\(..\)/%\1/g'; }
conv(){ bash $D/run.sh "$@" > $J/out.txt 2>&1; echo $? > $J/code; }
U=$J/user; rm -f $U
pc $U -o /dev/null -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login

# 옛 원문(CRLF). 옛 위키 태그를 고루 쓴다
printf '%s\r\n' 'h1. 개요' '**굵게** //기울임// __밑줄__ [d]취소[d] [sp]위[sp] [sb]아래[sb] [color|ff0000]빨강[color]' \
  '[@:http://example.com/r017|링크] [!|/resource/real/1/20261125/a.png|그림][!s|100|50][!]' \
  '||이름||값||' '|가|1|' '|row:2#나|2|' '##하나' '###둘' '--첫째' \
  '[alert]조심[alert]' '[info]참고[info]' '[field|제목]상자 내용[field]' '[t]들여쓰기[t]' \
  '[syntax]if (a < b) { **x** }[syntax]' '[%]' '[가,10],' '[나,20],' 'pie[g1]' '[%]' \
  '본문[note|용어#설명] # 제목 아님 a_b' '[hr]' '<script>alert(1)</script> 끝' > $J/old1.txt
printf '%s\r\n' 'h1. 개요' '첫 리비전 본문 **r017**' > $J/old0.txt
printf '%s\r\n' 'h1. 회의록' '##참석자' '##안건' > $J/tpl.txt
printf 'r017 옛 문서' > $J/title.txt; printf 'r017 옛 템플릿' > $J/tname.txt

echo "== 옛 형식 문서·리비전·템플릿 만들기(옛 저장 경로)"
printf 'we_space_idx=1&we_wiki_title=%s&we_wiki_text=%s&we_wiki_markup=old&weTag=' "$(enc $J/title.txt)" "$(enc $J/old0.txt)" > $J/new.form
pc $U -o $J/r --data-binary @$J/new.form $B/wiki/new; has $J/r SUCCESS "옛 저장으로 위키 만들기"
W=$(q "select max(we_wiki_idx) from we_wiki where we_wiki_title='r017 옛 문서'"); echo "   위키 $W"
printf 'we_wiki_idx=%s&we_space_idx=1&we_wiki_title=%s&we_wiki_text=%s&we_wiki_markup=old&we_wiki_revision=1&weTag=&weEditText=r017' "$W" "$(enc $J/title.txt)" "$(enc $J/old1.txt)" > $J/edit.form
pc $U -o $J/r --data-binary @$J/edit.form $B/wiki/edit; has $J/r SUCCESS "옛 수정(리비전 2, 리비전 1은 백업으로)"
printf 'we_wiki_title=%s&we_wiki_text=%s' "$(enc $J/tname.txt)" "$(enc $J/tpl.txt)" > $J/tpl.form
pc $U -o $J/r --data-binary @$J/tpl.form $B/template/new/save; has $J/r SUCCESS "옛 템플릿 저장"
T=$(q "select max(we_template_idx) from we_template where we_template_name='r017 옛 템플릿'")
ok "$(q "select concat(w.we_wiki_format,' ',w.we_wiki_revision,' ',(select group_concat(b.we_wiki_format) from we_wiki_bak b where b.we_wiki_idx=w.we_wiki_idx),' ',(select we_template_format from we_template where we_template_idx=$T)) from we_wiki w where w.we_wiki_idx=$W")" "GLIDER 2 GLIDER GLIDER" "모두 GLIDER"
M0=$(q "select md5(we_wiki_text) from we_wiki where we_wiki_idx=$W"); MB0=$(q "select md5(we_wiki_text) from we_wiki_bak where we_wiki_idx=$W"); MT0=$(q "select md5(we_template_text) from we_template where we_template_idx=$T")
# 옛 저장 경로는 [syntax] 안의 <·>·$를 &lt;·&gt;·\$로 바꿔 저장한다(변환기가 코드 블록에서 되돌린다)
ok "$M0" "$(sed -b 's/a < b/a \&lt; b/' $J/old1.txt | md5sum | cut -d' ' -f1)" "옛 원문(CRLF, 코드 안 < → &lt;) 저장"

echo "== report(시험 실행)"
conv report; ok "$(cat $J/code)" 0 "종료 코드"
has $J/out.txt 'WIKI(WE_WIKI): 변환 가능(시험 실행, DB는 그대로) 1,' "위키 1건"
has $J/out.txt 'BAK(WE_WIKI_BAK): 변환 가능(시험 실행, DB는 그대로) 1,' "리비전 백업 1건"
has $J/out.txt 'TEMPLATE(WE_TEMPLATE): 변환 가능(시험 실행, DB는 그대로) 1,' "템플릿 1건"
has $J/out.txt '^그래프 1' "그래프 건수"; has $J/out.txt '^색 1' "무시한 색 건수"; has $J/out.txt '^표 칸 병합 1' "표 칸 병합 건수"
ok "$(q "select concat(we_wiki_format,' ',md5(we_wiki_text)) from we_wiki where we_wiki_idx=$W")" "GLIDER $M0" "시험 실행은 DB를 바꾸지 않음"
ok "$(q "select count(*) from we_glider_backup")" 0 "백업 행 없음"

echo "== convert"
conv convert; ok "$(cat $J/code)" 0 "종료 코드"; has $J/out.txt 'WIKI(WE_WIKI): 변환 1,' "위키 1건 변환"
ok "$(q "select concat(w.we_wiki_format,' ',w.we_wiki_revision,' ',(select group_concat(b.we_wiki_format) from we_wiki_bak b where b.we_wiki_idx=w.we_wiki_idx),' ',(select we_template_format from we_template where we_template_idx=$T)) from we_wiki w where w.we_wiki_idx=$W")" "MARKDOWN 2 MARKDOWN MARKDOWN" "모두 MARKDOWN(리비전은 그대로)"
ok "$(q "select group_concat(concat(we_target,':',md5(we_orig_text)) order by we_backup_idx) from we_glider_backup")" "WIKI:$M0,BAK:$MB0,TEMPLATE:$MT0" "백업에 원문 그대로"
ok "$(q "select count(*) from we_wiki where we_wiki_idx=$W and we_wiki_markup like '%<script%'")" 0 "저장한 HTML에 script 없음"
curl -s -b $U $B/api/wikis/$W > $J/g; has $J/g '"format":"MARKDOWN"' "조회 API 형식"
sed -n 's/.*"html":"\(.*\)","headings".*/\1/p' $J/g > $J/gh
has $J/gh '<table>' "표"; has $J/gh '<ul>' "목록"; has $J/gh 'markdown-alert-warning' "경고 상자 → 알림 블록"; has $J/gh 'language-mermaid' "그래프 → Mermaid"
has $J/gh '/resource/real/1/20261125/a.png' "이미지 주소 그대로"; has $J/gh 'footnote' "각주"; hasnt $J/gh '<script' "html에 script 없음"
has $J/g '"markdown":"# 개요' "원문은 마크다운"; has $J/g 'if (a < b) {' "코드 블록은 원래 글자(&lt; 되돌림)"
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' $B/wiki/$W > $J/code; ok "$(cat $J/code)" "302 $B/app/wikis/$W" "옛 보기 주소 → React(마크다운 문서)"
curl -s -b $U $B/api/markdown/templates > $J/tl; has $J/tl '"name":"r017 옛 템플릿"' "템플릿이 React 목록에"
curl -s -b $U $B/api/wikis/$W/revisions/1 > $J/r1; has $J/r1 '"format":"MARKDOWN"' "리비전 1도 마크다운"

echo "== 다시 convert(이미 변환한 것은 대상이 아님)"
conv convert; has $J/out.txt 'WIKI(WE_WIKI): 변환 0,' "위키 0건"; has $J/out.txt 'TEMPLATE(WE_TEMPLATE): 변환 0,' "템플릿 0건"

echo "== restore"
conv restore; ok "$(cat $J/code)" 0 "종료 코드"; has $J/out.txt 'WIKI(WE_WIKI): 되돌림 1,' "위키 되돌림"
ok "$(q "select concat(we_wiki_format,' ',md5(we_wiki_text)) from we_wiki where we_wiki_idx=$W")" "GLIDER $M0" "위키 원문 md5 그대로"
ok "$(q "select concat(we_wiki_format,' ',md5(we_wiki_text)) from we_wiki_bak where we_wiki_idx=$W")" "GLIDER $MB0" "리비전 백업 원문 그대로"
ok "$(q "select concat(we_template_format,' ',md5(we_template_text)) from we_template where we_template_idx=$T")" "GLIDER $MT0" "템플릿 원문 그대로"
ok "$(q "select count(*) from we_glider_backup")" 0 "백업 행 지움"

echo "== 다시 convert → 마크다운으로 고친 뒤 restore(고친 것은 건너뜀)"
conv convert --wiki=$W; has $J/out.txt 'WIKI(WE_WIKI): 변환 1,' "위키 하나만(--wiki)"; has $J/out.txt '대상: \[WIKI, BAK\], 위키' "--wiki면 템플릿 제외"
printf '{"title":"r017 고침","markdown":"# 고친 본문","tags":[],"baseRevision":2}' > $J/u.json
pc $U -o $J/p -w '%{http_code}' -X PUT -H 'Content-Type: application/json' --data-binary @$J/u.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 200 "변환한 문서를 마크다운 API로 수정"
conv restore --wiki=$W; has $J/out.txt '건너뜀 위키 '"$W"'.*변환 뒤 고쳐졌습니다' "고친 위키는 되돌리지 않음"
ok "$(q "select we_wiki_format from we_wiki where we_wiki_idx=$W")" MARKDOWN "고친 위키는 마크다운 그대로"

echo "== 스키마 검사"
ok "$(q "select count(*) from flyway_schema_history where version='5' and success=1")" 1 "Flyway V5 적용(변환기 전제, 34부터 V6도 있어 최신 버전이 아니라 V5 행을 본다)"
ok "$(q "select group_concat(concat(table_name,'.',column_name,'=',data_type) order by table_name, column_name) from information_schema.columns where table_schema='glider' and column_name in ('WE_WIKI_TEXT','WE_WIKI_MARKUP','WE_TEMPLATE_TEXT','WE_TEMPLATE_MARKUP')")" \
  "we_template.WE_TEMPLATE_MARKUP=mediumtext,we_template.WE_TEMPLATE_TEXT=mediumtext,we_wiki.WE_WIKI_MARKUP=mediumtext,we_wiki.WE_WIKI_TEXT=mediumtext,we_wiki_bak.WE_WIKI_MARKUP=mediumtext,we_wiki_bak.WE_WIKI_TEXT=mediumtext" "본문 컬럼 MEDIUMTEXT"
echo "끝: 위키 $W, 템플릿 $T. DB를 백업으로 되돌리세요"
