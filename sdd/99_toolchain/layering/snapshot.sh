# 조회 API 응답 스냅숏 (R-091 계층 전환, 88~). 바꾸기 전과 뒤의 응답이 같은지 비교한다.
# 사용(저장소 루트, Git Bash, 앱이 떠 있어야 함):
#   bash sdd/99_toolchain/layering/snapshot.sh <저장 폴더> [주소 목록 파일, 기본 urls.txt]
#   diff -ri <바꾸기 전 폴더> <바꾼 뒤 폴더> && echo "SAME"   (-i: 태그 목록이 대소문자만 다른 태그 중 하나를 임의로 고른다, 89)
# 주소 목록: 한 줄에 "계정 주소"(계정은 admin | user). GET만 보내므로 DB를 바꾸지 않는다. # 줄은 주석.
# 파일마다 첫 줄은 HTTP 상태 코드, 다음 줄부터 응답 본문이다. 로그인할 때마다 바뀌는 방문 수·마지막 방문 시각은 가린다(89).
# MSYS_NO_PATHCONV=1을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라짐).
set -u
OUT=${1:?저장 폴더를 주세요}
LIST=${2:-$(dirname "$0")/urls.txt}
B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/layering-snapshot}
mkdir -p "$J" "$OUT"
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
login(){ rm -f "$J/$1"; pc "$J/$1" -o /dev/null -w "login $1 %{http_code} %{redirect_url}\n" -d "j_username=$2&j_password=taswiki1234" $B/user/login; }

login admin admin@taswiki.local
login user user@taswiki.local

n=0
while read -r who path; do
	case "$who" in ''|\#*) continue ;; esac
	name=$(printf '%s_%s' "$who" "$path" | sed 's/[^A-Za-z0-9._-]/_/g')
	curl -s -b "$J/$who" -o "$OUT/$name.body" -w '%{http_code}\n' "$B$path" > "$OUT/$name"
	sed -E 's/"visits":\{[^}]*\}/"visits":{}/g; s/"(totalVisits|todayVisits)":[0-9]+/"\1":0/g; s/"visitedAt":"[^"]*"/"visitedAt":""/g' "$OUT/$name.body" >> "$OUT/$name"
	rm -f "$OUT/$name.body"
	n=$((n + 1))
done < "$LIST"
echo "저장 $n건 → $OUT"
