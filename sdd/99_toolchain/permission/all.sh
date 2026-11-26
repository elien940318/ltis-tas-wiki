# R-043 공간 권한 확인 전체. 사용(저장소 루트): bash sdd/99_toolchain/permission/all.sh <개발 DB 백업 파일>
[ -f "$1" ] || { echo "개발 DB 백업 파일을 인자로 주세요"; exit 1; }
# DB 되돌리기 → 시험 데이터 → 조회 행렬 → 변경 행렬 → 목록 실측 (저장소 루트에서 실행)
D="$(dirname "$0")"; . "$D/lib.sh"
MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < "$(cygpath -w "$1" 2>/dev/null || echo "$1")" 2>/dev/null
MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < "$(cygpath -w "$D/setup.sql" 2>/dev/null || echo "$D/setup.sql")" 2>/dev/null
for p in "owner user@taswiki.local" "viewer r043u3@taswiki.test" "editor r043u4@taswiki.test" "stranger r043u5@taswiki.test" "admin admin@taswiki.local"; do login $p; done
# 47: 옛 위키 저장 경로는 지웠다. 시험 위키·리비전·댓글·템플릿·즐겨찾기는 API로 만든다
pc $J/owner -o $J/body -H 'Content-Type: application/json' -d '{"title":"r043secret","markdown":"secretbody","tags":["r043tag"]}' $B/api/spaces/2/wikis
W=$(sed -n 's/.*"wikiIdx":\([0-9]*\).*/\1/p' $J/body)
pc $J/owner -o /dev/null -X PUT -H 'Content-Type: application/json' -d '{"title":"r043secret","markdown":"secretbody2","tags":["r043tag"],"editReason":"r043","baseRevision":1}' $B/api/wikis/$W
pc $J/owner -o /dev/null -H 'Content-Type: application/json' -d '{"title":"r043secretpost","text":"secretpostbody"}' $B/api/spaces/2/posts   # 38: 게시판은 새 API
BBS=$(q "select max(we_bbs_idx) from we_bbs where we_space_idx=2")
pc $J/owner -o /dev/null -H 'Content-Type: application/json' -d '{"text":"r043wcomment"}' $B/api/wikis/$W/comments
pc $J/owner -o /dev/null -H 'Content-Type: application/json' -d '{"text":"r043bcomment"}' $B/api/spaces/2/posts/$BBS/comments
# 시험 데이터의 번호는 DB에 이미 있던 행 수에 따라 달라지므로 조회해서 read.sh·write.sh에 넘긴다(2026-11-24)
WC=$(q "select max(we_wiki_comment_idx) from we_wiki_comment where we_wiki_idx=$W")
BC=$(q "select max(we_bbs_comment_idx) from we_bbs_comment where we_bbs_idx=$BBS")
SJ=$(q "select max(we_space_join_idx) from we_space_join where we_space_idx=2 and we_user_idx=5")
WF=""   # 첨부는 아래에서 넣은 뒤 조회
export W BBS WC BC SJ
pc $J/owner -o /dev/null -H 'Content-Type: application/json' -d '{"name":"r043tpl","markdown":"tplbody"}' $B/api/markdown/templates
TPL=$(q "select max(we_template_idx) from we_template"); export TPL
pc $J/owner -o /dev/null -X POST $B/api/wikis/$W/favorite
# 즐겨찾기 뒤 권한을 잃은 경우: stranger(5)의 비공개 공간·위키 즐겨찾기를 직접 넣는다(화면으로는 권한이 없어 못 넣음).
# 목록 실측의 /api/me/favorites에 이름·제목이 나오면 안 된다(2026-11-24 R-019 조사에서 발견, MemberManage.getMyFavorite*)
q "insert into we_favorite (we_user_idx, we_favorite_type, we_space_idx, we_wiki_idx, we_use_yn, we_add_date) values (5,'SPACE',2,NULL,'Y',NOW()), (5,'WIKI',2,$W,'Y',NOW())"
q "insert into we_wiki_file (we_wiki_idx, we_file_real_name, we_file_save_name, we_file_save_path, we_file_type, we_file_size, we_wiki_revision, we_file_down, we_use_yn) values ($W,'r043.txt','r043.txt','/x/','txt',1,2,0,'Y')"
WF=$(q "select max(we_file_idx) from we_wiki_file where we_wiki_idx=$W"); export WF
echo "데이터: wiki=$W bbs=$BBS wikiComment=$WC bbsComment=$BC join=$SJ $(q "select concat('tag=',count(*)) from we_wiki_tag where we_wiki_idx=$W") $(q "select concat('fav=',count(*)) from we_favorite where we_wiki_idx=$W")"
echo; echo "######## 조회 행렬"; bash "$D/read.sh"
echo; echo "######## 변경 행렬"; bash "$D/write.sh"
q "delete from we_space_user where we_user_idx=5; update we_space_join set we_join_status='REQUEST' where we_space_join_idx=$SJ"
# 34: 비공개 공간의 마크다운 위키(태그 r043mdtag)를 만들고 작성자를 stranger(5)로 바꾼다 = 권한을 잃은 공간의 내 글.
#     새 목록 API(/api/me/wikis·검색·키워드)에 제목·태그가 나오면 안 된다(옛 /wiki/mywiki 쿼리는 공간 권한을 보지 않았다)
pc $J/owner -o /dev/null -H 'Content-Type: application/json' -d '{"title":"r043mdwiki","markdown":"r043private body","tags":["r043mdtag"]}' $B/api/spaces/2/wikis
q "update we_wiki set we_ins_user=5 where we_wiki_title='r043mdwiki'"
echo "데이터(34): mdwiki=$(q "select max(we_wiki_idx) from we_wiki where we_wiki_title='r043mdwiki'") $(q "select concat('mdtag=',count(*)) from we_wiki_tag where we_tag='r043mdtag' and we_use_yn='Y'")"
echo; echo "######## 목록 실측 (stranger에 비공개 이름·제목이 없어야 함)"; bash "$D/lists.sh"
# 끝나면 백업으로 되돌린다(시험 회원·공간·위키 없음)
MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < "$(cygpath -w "$1" 2>/dev/null || echo "$1")" 2>/dev/null
echo; echo "DB를 백업으로 되돌림: 회원 $(q "select count(*) from we_user")명, 공간 $(q "select count(*) from we_space")개"
