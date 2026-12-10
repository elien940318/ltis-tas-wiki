#!/bin/bash
# 개선 보고서의 쿼리 실행 계획 수집 (R-079). run.sh MODE=organized가 공간·문서를 만든 뒤 부른다.
#   bash sdd/99_toolchain/testdata/explain.sh <출력 폴더>
# plans/*.sql 하나가 쿼리 하나다. 맨 앞의 SET 줄은 준비(변수), 나머지가 쿼리다(MyBatis 변수는 @변수로 바꿔 둔다).
# 결과 <출력 폴더>/<이름>.txt: 대상 행 수, EXPLAIN 표, 20회 실행 평균 시간(SHOW PROFILES). organized.js가 {{plan:이름}} 자리에 넣는다.
set -e
export MSYS_NO_PATHCONV=1
DIR="$(cd "$(dirname "$0")" && pwd)"
OUT="${1:?출력 폴더}"
mkdir -p "$OUT"
run() { docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider "$@" 2>/dev/null; }

counts=$(run -N -e "SELECT CONCAT('WE_WIKI ', (SELECT COUNT(*) FROM we_wiki), '행, WE_WIKI_TAG ', (SELECT COUNT(*) FROM we_wiki_tag), '행, WE_SPACE ', (SELECT COUNT(*) FROM we_space), '행, WE_SPACE_GROUP ', (SELECT COUNT(*) FROM we_space_group), '행, WE_GROUP_USER ', (SELECT COUNT(*) FROM we_group_user), '행')")
for f in "$DIR"/plans/*.sql; do
  name=$(basename "$f" .sql)
  setup=$(grep -E '^SET ' "$f" | tr -d '\r' || true)
  query=$(grep -vE '^(SET |--)' "$f" | tr -d '\r' | sed '/^\s*$/d')
  explain=$(run -t -e "$setup
EXPLAIN $query" | sed 's/[[:space:]]*$//')
  # 20회 실행 시간(초). 결과는 버리고 SHOW PROFILES의 Duration만 모은다. 명령줄 길이 한도(Windows 약 32KB) 때문에 표준 입력으로 보낸다
  loop=""; for i in $(seq 1 20); do loop="$loop
$query;"; done
  stats=$(printf '%s\n' "SET profiling_history_size = 100; SET profiling = 1;" "$setup" "$loop" "SHOW PROFILES;" | run -N | awk -F'\t' 'toupper($3) ~ /SELECT/ && toupper($3) !~ /^(\\N|[ \t])*SET / {print $2}' | tail -20 | awk '{s+=$1; if ($1>m) m=$1; n++} END {if (n) printf "%.3f ms 평균, 최대 %.3f ms (%d회)", s/n*1000, m*1000, n}')
  rows=$(run -N -e "$setup
SELECT COUNT(*) FROM ($query) x" | tail -1)
  {
    echo "-- $name (개발 DB, $(date '+%Y-%m-%d %H:%M'))"
    echo "-- 대상: $counts"
    echo "-- 결과 ${rows}행, 실행 시간 $stats"
    echo "$explain"
  } > "$OUT/$name.txt"
  echo "     실행 계획 $name: 결과 ${rows}행, $stats"
done
