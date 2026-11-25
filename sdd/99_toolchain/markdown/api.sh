# 마크다운 위키 API 확인 (F19, 2026-11-25 R-016 30-markdown-engine, 31에서 옛 주소 이동·잠금·댓글, 32에서 첨부·템플릿·하위 글·리비전 추가)
# 사용(저장소 루트, Git Bash, 앱이 떠 있어야 함): bash sdd/99_toolchain/markdown/api.sh
# 개발 DB에 위키를 만들고 고친다. 먼저 백업하고 끝나면 되돌린다(README).
# 각 줄: OK|!! 확인 내용. MSYS_NO_PATHCONV=1을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라짐).
B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/markdown-api}; mkdir -p $J
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
q(){ MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider -N -e "$1" 2>/dev/null; }
ok(){ if [ "$1" = "$2" ]; then echo "OK $3 ($1)"; else echo "!! $3: 기대 [$2] 실제 [$1]"; fi; }
has(){ if grep -q -- "$2" "$1"; then echo "OK $3"; else echo "!! $3: [$2] 없음 — $(head -c 200 "$1")"; fi; }
hasnt(){ if grep -qi -- "$2" "$1"; then echo "!! $3: [$2] 있음"; else echo "OK $3"; fi; }
# JSON 문자열로(역슬래시·따옴표·탭·줄바꿈)
js(){ awk 'BEGIN{ORS=""} {gsub(/\\/,"\\\\"); gsub(/"/,"\\\""); gsub(/\t/,"\\t"); sub(/\r$/,"\\r"); if (NR>1) print "\\n"; print}' "$1"; }
JH='Content-Type: application/json'
# 원문 md5. js()는 파일 끝 줄바꿈을 옮기지 않으므로 그것을 뺀 값과 비교한다
MD5(){ printf '%s' "$(cat $MD)" | md5sum | cut -d' ' -f1; }
U=$J/user; G=$J/guest; rm -f $U $G
pc $U -o /dev/null -d 'j_username=user@taswiki.local&j_password=taswiki1234' $B/user/login

# 시험 문서(GFM·알림·각주·Mermaid·원문 HTML·XSS). 원문 그대로 저장되는지 md5로 비교한다
MD=$J/doc.md
cat > $MD <<'EOF'
# 개요

GFM **표**와 ~~취소선~~, 자동 링크 https://example.com/r016 를 쓴다.[^1]

| 항목 | 값 |
|:---|---:|
| 가 | 1 |

- [x] 끝남
- [ ] 남음

> [!NOTE]
> 알림 블록

```mermaid
graph TD
  A-->B
```

<sup>위</sup> <script>alert(1)</script> <img src=x onerror=alert(1)> [나쁜](javascript:alert(1))

## 다음 단계

[^1]: 각주 설명
EOF
printf '{"title":"r016 마크다운","markdown":"%s","tags":["r016","마크다운"]}' "$(js $MD)" > $J/create.json

echo "== 미리보기"
printf '{"markdown":"%s"}' "$(js $MD)" > $J/render.json
pc $U -o $J/r -w '%{http_code}' -H "$JH" --data-binary @$J/render.json $B/api/markdown/render > $J/code; ok "$(cat $J/code)" 200 "POST /api/markdown/render"
has $J/r '<table>' "표"; has $J/r 'markdown-alert-note' "알림 블록"; has $J/r 'language-mermaid' "Mermaid 코드 블록"; has $J/r '"mermaidCount":1' "Mermaid 수"
has $J/r '"level":2' "제목 목록"; hasnt $J/r '<script' "script 없음"; hasnt $J/r 'onerror' "onerror 없음"; hasnt $J/r 'javascript:' "javascript: 없음"

echo "== 작성"
pc $U -o $J/c -w '%{http_code}' -H "$JH" --data-binary @$J/create.json $B/api/spaces/1/wikis > $J/code; ok "$(cat $J/code)" 200 "POST /api/spaces/1/wikis"
W=$(sed -n 's/.*"wikiIdx":\([0-9]*\).*/\1/p' $J/c); echo "   위키 번호 $W"
ok "$(q "select concat(we_wiki_format,' ',we_wiki_revision,' ',we_wiki_parent_idx=we_wiki_idx) from we_wiki where we_wiki_idx=$W")" "MARKDOWN 1 1" "형식·리비전·부모"
ok "$(q "select md5(we_wiki_text) from we_wiki where we_wiki_idx=$W")" "$(MD5)" "원문 그대로 저장(md5)"
ok "$(q "select count(*) from we_wiki where we_wiki_idx=$W and we_wiki_markup like '%<script%'")" 0 "저장된 HTML에 script 없음"
ok "$(q "select group_concat(concat(we_summary_tag,':',we_summary_title) order by we_summary_idx separator ',') from we_wiki_summary where we_wiki_idx=$W and we_wiki_revision=1 and we_use_yn='Y'")" "h1:개요,h2:다음 단계" "제목 → WE_WIKI_SUMMARY"
ok "$(q "select group_concat(we_link_url) from we_wiki_link where we_wiki_idx=$W and we_wiki_revision=1 and we_use_yn='Y'")" "https://example.com/r016" "링크 → WE_WIKI_LINK(javascript: 제외)"
ok "$(q "select concat(we_wiki_note_name,'=',we_wiki_note_desc) from we_wiki_note where we_wiki_idx=$W and we_wiki_revision=1")" "1=각주 설명" "각주 → WE_WIKI_NOTE"
ok "$(q "select group_concat(we_tag order by we_wiki_tag_idx) from we_wiki_tag where we_wiki_idx=$W and we_use_yn='Y'")" "r016,마크다운" "태그(사용 Y)"
ok "$(q "select we_wiki_action_type from we_wiki_log where we_wiki_idx=$W and we_wiki_revision=1")" I "작성 기록"

echo "== 조회"
curl -s -b $U -o $J/g -w '%{http_code}' $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 200 "GET /api/wikis/$W"
has $J/g '"format":"MARKDOWN"' "형식"; has $J/g '"canEdit":true' "수정 가능"; has $J/g '"markdown":"# 개요' "원문"; has $J/g '"tags":\["r016","마크다운"\]' "태그"
# 원문(markdown 필드)에는 시험용 <script>가 글자로 들어 있다. 화면에 넣는 html 필드만 본다
sed -n 's/.*"html":"\(.*\)","headings".*/\1/p' $J/g > $J/gh
has $J/gh 'markdown-alert-note' "html 필드"; hasnt $J/gh '<script' "html에 script 없음"; hasnt $J/gh 'onerror' "html에 onerror 없음"; hasnt $J/gh 'javascript:' "html에 javascript: 없음"
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' $B/wiki/$W > $J/code; ok "$(cat $J/code)" "302 $B/app/wikis/$W" "옛 보기 주소 → React 보기(31)"
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' $B/wiki/edit/$W > $J/code; ok "$(cat $J/code)" "302 $B/app/wikis/$W/edit" "옛 편집 주소 → React 수정(31)"
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' $B/wiki/new/1 > $J/code; ok "$(cat $J/code)" "302 $B/app/spaces/1/wikis/new" "새 문서 주소 → React 작성(31)"
curl -s -b $U -o $J/v -w '%{http_code}' "$B/wiki/pdf/$W?pdfView=ok" > $J/code; ok "$(cat $J/code)" 200 "PDF용 JSP 보기는 그대로(새니타이즈 HTML)"; has $J/v 'markdown-alert-note' "PDF용 보기에 렌더링 결과"; hasnt $J/v 'onerror=alert' "PDF용 보기에 onerror 없음"

echo "== 수정"
printf '{"title":"r016 수정","markdown":"# 바뀐 제목\\n\\n본문","tags":["r016"],"editReason":"r016 수정","baseRevision":1}' > $J/u.json
pc $U -o $J/p -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/u.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 200 "PUT /api/wikis/$W"; has $J/p '"revision":2' "리비전 2"
ok "$(q "select concat(we_wiki_revision,' ',we_wiki_title,' ',we_edit_text) from we_wiki where we_wiki_idx=$W")" "2 r016 수정 r016 수정" "위키 리비전·제목·사유"
ok "$(q "select concat(count(*),' ',max(we_wiki_format),' ',max(we_wiki_revision),' ',max(md5(we_wiki_text))) from we_wiki_bak where we_wiki_idx=$W")" "1 MARKDOWN 1 $(MD5)" "이전 본 → WE_WIKI_BAK(형식·원문)"
ok "$(q "select concat(sum(we_wiki_revision=1 and we_use_yn='N'),'/',sum(we_wiki_revision=1),' ',sum(we_wiki_revision=2 and we_use_yn='Y')) from we_wiki_summary where we_wiki_idx=$W")" "2/2 1" "제목: 리비전 1은 N, 리비전 2 새로"
ok "$(q "select concat(sum(we_use_yn='N'),' ',sum(we_wiki_revision=2 and we_use_yn='Y')) from we_wiki_tag where we_wiki_idx=$W")" "2 1" "태그: 이전 N, 새 리비전 Y"
pc $U -o $J/p -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/u.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 409 "옛 리비전으로 저장"; has $J/p '"code":"CONFLICT"' "CONFLICT"
ok "$(q "select we_wiki_revision from we_wiki where we_wiki_idx=$W")" 2 "충돌 뒤에도 리비전 2"

echo "== 보기 화면 API (31: 조회수·댓글·즐겨찾기)"
V0=$(q "select we_wiki_view_cnt from we_wiki where we_wiki_idx=$W")
curl -s -b $U -o /dev/null $B/api/wikis/$W; ok "$(q "select we_wiki_view_cnt from we_wiki where we_wiki_idx=$W")" "$V0" "조회 API는 조회수를 올리지 않음"
pc $U -o /dev/null -X POST $B/api/wikis/$W/views; ok "$(q "select we_wiki_view_cnt from we_wiki where we_wiki_idx=$W")" "$((V0 + 1))" "조회수 API +1"
printf '{"text":"  <b>r016 댓글</b>  "}' > $J/cm.json
pc $U -o $J/e -w '%{http_code}' -H "$JH" --data-binary @$J/cm.json $B/api/wikis/$W/comments > $J/code; ok "$(cat $J/code)" 200 "댓글 쓰기"
CM=$(q "select max(we_wiki_comment_idx) from we_wiki_comment where we_wiki_idx=$W")
ok "$(q "select concat(we_bbs_text,'|',we_ins_name) from we_wiki_comment where we_wiki_comment_idx=$CM")" "<b>r016 댓글</b>|$(q "select we_user_nick from we_user where we_user_id='user@taswiki.local'")" "댓글 원문 그대로(앞뒤 공백만 제거), 이름은 로그인 닉네임"
curl -s -b $U $B/api/wikis/$W/comments > $J/cl; has $J/cl '"text":"<b>r016 댓글</b>"' "댓글 목록(글자 그대로)"; has $J/cl '"canEdit":true' "자기 댓글 수정 가능"
pc $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" -d '{"text":"r016 edited"}' $B/api/wikis/$W/comments/$CM > $J/code; ok "$(cat $J/code)" 200 "댓글 수정"
pc $U -o $J/e -w '%{http_code}' -H "$JH" -d '{"text":"   "}' $B/api/wikis/$W/comments > $J/code; ok "$(cat $J/code)" 400 "빈 댓글"
pc $U -o $J/e -w '%{http_code}' -X DELETE $B/api/wikis/$W/comments/$CM > $J/code; ok "$(cat $J/code)" 200 "댓글 삭제"
ok "$(q "select concat(we_bbs_text,' ',we_use_yn) from we_wiki_comment where we_wiki_comment_idx=$CM")" "r016 edited N" "댓글 삭제는 사용 N"
pc $U -o $J/e -X POST $B/api/wikis/$W/favorite; has $J/e '"added":true' "즐겨찾기 추가"
pc $U -o $J/e -X POST $B/api/wikis/$W/favorite; has $J/e '"added":false' "이미 즐겨찾기"

echo "== 첨부 (32: 저장 전 올린 사람만, 저장 뒤 조회 권한, 이미지만 바로 보임)"
A=$J/admin; rm -f $A
pc $A -o /dev/null -d 'j_username=admin@taswiki.local&j_password=taswiki1234' $B/user/login
# 1x1 PNG, HTML 첨부(허용 확장자지만 실행되면 안 됨)
echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==' | base64 -d > $J/r032.png
printf '<script>alert(1)</script>' > $J/r032.html
pc $U -o $J/up -w '%{http_code}' -F "file=@$(cygpath -m $J/r032.png);type=image/png" $B/api/uploads > $J/code; ok "$(cat $J/code)" 200 "POST /api/uploads(이미지)"
S=$(sed -n 's/.*"saveName":"\([^"]*\)".*/\1/p' $J/up); has $J/up "\"url\":\"/api/files/$S\"" "주소는 저장 이름 하나"; has $J/up '"image":true' "이미지"
printf 'not a png' > $J/r032bad.png
pc $U -o $J/e -w '%{http_code}' -F "file=@$(cygpath -m $J/r032bad.png);type=image/png" $B/api/uploads > $J/code; ok "$(cat $J/code)" 400 "읽을 수 없는 이미지는 400(500 아님)"
pc $U -o $J/up2 -F "file=@$(cygpath -m $J/r032.html);type=text/html" $B/api/uploads; S2=$(sed -n 's/.*"saveName":"\([^"]*\)".*/\1/p' $J/up2)
curl -s -b $U -o /dev/null -D $J/h -w '%{http_code}' $B/api/files/$S > $J/code; ok "$(cat $J/code)" 200 "저장 전: 올린 사람은 열림"
has $J/h 'Content-Type: image/png' "이미지는 image/png"; has $J/h 'X-Content-Type-Options: nosniff' "nosniff"; has $J/h 'Content-Security-Policy: sandbox' "sandbox"
curl -s -b $A -o /dev/null -w '%{http_code}' $B/api/files/$S > $J/code; ok "$(cat $J/code)" 404 "저장 전: 다른 사람은 404"
curl -s -b $U -o /dev/null -w '%{http_code}' "$B/api/files/..%2F..%2Fetc%2Fpasswd" > $J/code; ok "$(cat $J/code)" 400 "경로 조작(인코딩한 /는 앞단에서 400)"
curl -s -b $U -o /dev/null -w '%{http_code}' "$B/api/files/passwd.png" > $J/code; ok "$(cat $J/code)" 404 "저장 이름 형식이 아닌 이름"
pc $A -o $J/upa -F "file=@$(cygpath -m $J/r032.png);type=image/png" $B/api/uploads; SA=$(sed -n 's/.*"saveName":"\([^"]*\)".*/\1/p' $J/upa)
printf '{"title":"r016 첨부","markdown":"![x](/api/files/%s)","tags":[],"baseRevision":2,"uploads":["%s"]}' "$SA" "$SA" > $J/ua.json
pc $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/ua.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 400 "남이 올린 임시 첨부는 붙일 수 없음"
printf '{"title":"r016 첨부","markdown":"![그림](/api/files/%s)\\n\\n[페이지](/api/files/%s)\\n","tags":["r016"],"baseRevision":2,"uploads":["%s","%s"]}' "$S" "$S2" "$S" "$S2" > $J/uf.json
pc $U -o $J/p -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/uf.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 200 "첨부를 넣어 수정(리비전 3)"
ok "$(q "select count(*) from we_wiki where we_wiki_idx=$W and we_wiki_text like '%/api/files/$S)%'")" 1 "원문의 주소는 그대로"
ok "$(q "select group_concat(concat(we_wiki_revision,':',we_use_yn) order by we_file_idx) from we_wiki_file where we_wiki_idx=$W")" "3:Y,3:Y" "WE_WIKI_FILE(리비전 3)"
ok "$(q "select count(*) from we_file where we_file_save_name in ('$S','$S2')")" 0 "임시 행은 지움"
curl -s -b $A -o /dev/null -w '%{http_code}' $B/api/files/$S > $J/code; ok "$(cat $J/code)" 200 "저장 뒤: 조회 권한이 있는 다른 사람도 열림"
curl -s -b $U -o $J/hf -D $J/h -w '%{http_code}' $B/api/files/$S2 > $J/code; ok "$(cat $J/code)" 200 "HTML 첨부"
has $J/h 'Content-Type: application/octet-stream' "HTML 첨부는 octet-stream"; has $J/h 'Content-Disposition: attachment' "HTML 첨부는 내려받기"
curl -s -b $U $B/api/wikis/$W/files > $J/fl; has $J/fl "\"saveName\":\"$S\"" "첨부 목록"; hasnt $J/fl 'savePath' "목록에 저장 경로 없음"
F2=$(q "select we_file_idx from we_wiki_file where we_file_save_name='$S2'")
pc $U -o /dev/null -w '%{http_code}' -X DELETE $B/api/wikis/$W/files/$F2 > $J/code; ok "$(cat $J/code)" 200 "첨부 지우기"
curl -s -b $U -o /dev/null -w '%{http_code}' $B/api/files/$S2 > $J/code; ok "$(cat $J/code)" 404 "지운 첨부는 열리지 않음"

echo "== 템플릿 (32: 마크다운 템플릿은 옛 편집기에 섞이지 않음)"
printf '{"name":"r016 회의록","markdown":"## 참석자\\n\\n- "}' > $J/t.json
pc $U -o $J/t -w '%{http_code}' -H "$JH" --data-binary @$J/t.json $B/api/markdown/templates > $J/code; ok "$(cat $J/code)" 200 "템플릿 저장"
T=$(sed -n 's/.*"templateIdx":\([0-9]*\).*/\1/p' $J/t)
ok "$(q "select concat(we_template_format,' ',we_use_yn) from we_template where we_template_idx=$T")" "MARKDOWN Y" "형식 MARKDOWN"
curl -s -b $U $B/api/markdown/templates > $J/tl; has $J/tl '"name":"r016 회의록"' "목록"; has $J/tl '"canDelete":true' "자기 템플릿은 지울 수 있음"
curl -s -b $U $B/api/markdown/templates/$T > $J/tg; has $J/tg '"markdown":"## 참석자' "원문"
curl -s -b $U -o /dev/null -w "%{http_code} %{redirect_url}" $B/template/list > $J/code; ok "$(cat $J/code)" "302 $B/app/templates" "옛 템플릿 목록 주소 → React(34)"
pc $A -o /dev/null -w '%{http_code}' -X DELETE $B/api/markdown/templates/$T > $J/code; ok "$(cat $J/code)" 200 "관리자는 지울 수 있음"
curl -s -b $U -o /dev/null -w '%{http_code}' $B/api/markdown/templates/$T > $J/code; ok "$(cat $J/code)" 404 "지운 템플릿"

echo "== 하위 글 (32)"
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' $B/wiki/new/1/$W > $J/code; ok "$(cat $J/code)" "302 $B/app/spaces/1/wikis/new?parent=$W" "옛 하위 글 주소 → React 작성"
mk(){ printf '{"title":"%s","markdown":"x","tags":[],"parentIdx":%s}' "$1" "$2" > $J/ch.json; pc $U -o $J/ch -w '%{http_code}' -H "$JH" --data-binary @$J/ch.json $B/api/spaces/1/wikis > $J/code; sed -n 's/.*"wikiIdx":\([0-9]*\).*/\1/p' $J/ch; }
C1=$(mk r016c1 $W); ok "$(cat $J/code)" 200 "하위 글 1"
C2=$(mk r016c2 $W); C11=$(mk r016c11 $C1)
pos(){ q "select concat(we_wiki_parent_idx=$W,' ',we_wiki_order_idx,' ',we_wiki_depth_idx) from we_wiki where we_wiki_idx=$1"; }
ok "$(pos $C1)" "1 1 1" "하위 글 1: 글타래·순서·깊이"
ok "$(pos $C11)" "1 2 2" "하위 글 1의 하위 글: 하위 글 1 바로 뒤"
ok "$(pos $C2)" "1 3 1" "하위 글 2: 한 칸 밀림"
ok "$(mk r016bad 999999 >/dev/null; cat $J/code)" 400 "없는 부모"

echo "== 리비전 (32)"
curl -s -b $U $B/api/wikis/$W/revisions > $J/rv; ok "$(grep -o '"revision":[0-9]*' $J/rv | tr '\n' ' ')" '"revision":3 "revision":2 "revision":1 ' "목록(새 것부터 3·2·1)"; has $J/rv '"current":true' "지금 표시"; has $J/rv '"title":"r016 첨부"' "지금 제목"
curl -s -b $U $B/api/wikis/$W/revisions/1 > $J/r1; has $J/r1 '"markdown":"# 개요' "리비전 1 원문"; sed -n 's/.*"html":"\(.*\)"}.*/\1/p' $J/r1 > $J/r1h; hasnt $J/r1h '<script' "리비전 html에 script 없음"
pc $U -o $J/e -w '%{http_code}' -H "$JH" -d '{"baseRevision":2}' $B/api/wikis/$W/revisions/1/restore > $J/code; ok "$(cat $J/code)" 409 "옛 리비전 기준 되돌리기"
pc $U -o $J/e -w '%{http_code}' -H "$JH" -d '{"baseRevision":3}' $B/api/wikis/$W/revisions/1/restore > $J/code; ok "$(cat $J/code)" 200 "리비전 1로 되돌리기"
ok "$(q "select concat(we_wiki_revision,' ',md5(we_wiki_text)) from we_wiki where we_wiki_idx=$W")" "4 $(MD5)" "리비전 4 = 리비전 1 원문"
curl -s -b $U -o /dev/null -w '%{http_code} %{redirect_url}' $B/wiki/engine/$W > $J/code; ok "$(cat $J/code)" "302 $B/app/wikis/$W/revisions" "옛 리비전 주소 → React"
pc $U -o /dev/null -w '%{http_code}' -X POST $B/wiki/replace/$W/4/2 > $J/code; ok "$(cat $J/code)" 302 "옛 되돌리기는 이동만"
ok "$(q "select we_wiki_revision from we_wiki where we_wiki_idx=$W")" 4 "옛 되돌리기로 바뀌지 않음"

echo "== 오류·보안"
curl -s -c $G -b $G -o $J/e -w '%{http_code}' $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 401 "비로그인 조회"
curl -s -b $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/u.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 403 "CSRF 토큰 없는 수정"; has $J/e CSRF_INVALID "CSRF_INVALID"
printf '{"title":"  ","markdown":"x"}' > $J/bad.json
pc $U -o $J/e -w '%{http_code}' -H "$JH" --data-binary @$J/bad.json $B/api/spaces/1/wikis > $J/code; ok "$(cat $J/code)" 400 "빈 제목"
pc $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" -d '{"title":"x","markdown":"x"}' $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 400 "baseRevision 없음"
head -c 200001 /dev/zero | tr '\0' 'a' > $J/long.txt; printf '{"markdown":"%s"}' "$(cat $J/long.txt)" > $J/long.json
pc $U -o $J/e -w '%{http_code}' -H "$JH" --data-binary @$J/long.json $B/api/markdown/render > $J/code; ok "$(cat $J/code)" 400 "200,000자 넘는 원문"
# 33(V5): 본문 컬럼 MEDIUMTEXT. 전에는 TEXT(65,535바이트)라 긴 한글 문서가 오류 없이 잘렸다
printf '가%.0s' $(seq 1 30000) > $J/ko.txt; printf '{"title":"r017 긴 문서","markdown":"%s","tags":[]}' "$(cat $J/ko.txt)" > $J/ko.json
pc $U -o $J/e -w '%{http_code}' -H "$JH" --data-binary @$J/ko.json $B/api/spaces/1/wikis > $J/code; ok "$(cat $J/code)" 200 "한글 30,000자(약 90KB) 문서 저장"
ok "$(q "select concat(char_length(we_wiki_text),' ',length(we_wiki_text)) from we_wiki where we_wiki_title='r017 긴 문서'")" "30000 90000" "긴 본문이 잘리지 않음(V5 MEDIUMTEXT)"
curl -s -b $U -o $J/e -w '%{http_code}' $B/api/wikis/999999 > $J/code; ok "$(cat $J/code)" 404 "없는 위키"

echo "== 옛 형식(GLIDER) 문서"
pc $U -o /dev/null -d 'we_space_idx=1&we_wiki_title=r016glider&we_wiki_text=old&we_wiki_markup=old&weTag=' $B/wiki/new
GW=$(q "select max(we_wiki_idx) from we_wiki where we_wiki_title='r016glider'")
ok "$(q "select we_wiki_format from we_wiki where we_wiki_idx=$GW")" GLIDER "옛 편집기로 만든 문서는 GLIDER"
curl -s -b $U -o $J/o $B/api/wikis/$GW; has $J/o '"format":"GLIDER"' "조회: 형식만"; hasnt $J/o '"html"' "조회: 옛 HTML 내보내지 않음"
pc $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" -d '{"title":"x","markdown":"x","baseRevision":1}' $B/api/wikis/$GW > $J/code; ok "$(cat $J/code)" 400 "GLIDER 문서를 마크다운 API로 수정"
pc $U -o $J/e -d "we_wiki_idx=$GW&we_space_idx=1&we_wiki_title=r016glider2&we_wiki_text=old2&we_wiki_markup=old2&we_wiki_revision=1&weTag=&weEditText=x" $B/wiki/edit; has $J/e SUCCESS "GLIDER 문서는 옛 편집기로 수정"
ok "$(q "select concat(we_wiki_revision,' ',we_wiki_format) from we_wiki where we_wiki_idx=$GW")" "2 GLIDER" "옛 수정 뒤 형식 그대로"
ok "$(q "select max(we_wiki_format) from we_wiki_bak where we_wiki_idx=$GW")" GLIDER "옛 수정의 백업 형식"
echo "끝: 마크다운 위키 $W, 옛 위키 $GW. DB를 백업으로 되돌리세요"
