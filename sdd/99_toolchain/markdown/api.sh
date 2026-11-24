# 마크다운 위키 API 확인 (F19, 2026-11-25 R-016 30-markdown-engine, 31에서 옛 주소 이동·잠금·댓글 추가)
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

echo "== 오류·보안"
curl -s -c $G -b $G -o $J/e -w '%{http_code}' $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 401 "비로그인 조회"
curl -s -b $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" --data-binary @$J/u.json $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 403 "CSRF 토큰 없는 수정"; has $J/e CSRF_INVALID "CSRF_INVALID"
printf '{"title":"  ","markdown":"x"}' > $J/bad.json
pc $U -o $J/e -w '%{http_code}' -H "$JH" --data-binary @$J/bad.json $B/api/spaces/1/wikis > $J/code; ok "$(cat $J/code)" 400 "빈 제목"
pc $U -o $J/e -w '%{http_code}' -X PUT -H "$JH" -d '{"title":"x","markdown":"x"}' $B/api/wikis/$W > $J/code; ok "$(cat $J/code)" 400 "baseRevision 없음"
head -c 200001 /dev/zero | tr '\0' 'a' > $J/long.txt; printf '{"markdown":"%s"}' "$(cat $J/long.txt)" > $J/long.json
pc $U -o $J/e -w '%{http_code}' -H "$JH" --data-binary @$J/long.json $B/api/markdown/render > $J/code; ok "$(cat $J/code)" 400 "200,000자 넘는 원문"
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
