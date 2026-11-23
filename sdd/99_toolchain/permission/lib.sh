B=${BASE:-http://localhost:8080}; J=${JAR_DIR:-/tmp/space-permission}
mkdir -p $J
tok(){ awk '$6=="XSRF-TOKEN"{v=$7} END{print v}' "$1" 2>/dev/null; }
pc(){ j=$1; shift; [ -n "$(tok "$j")" ] || curl -s -c "$j" -b "$j" -o /dev/null $B/; curl -s -c "$j" -b "$j" -H "X-XSRF-TOKEN: $(tok "$j")" "$@"; }
login(){ rm -f $J/$1; pc $J/$1 -o /dev/null -w "login $1 %{http_code} %{redirect_url}\n" -d "j_username=$2&j_password=taswiki1234" $B/user/login; }
q(){ MSYS_NO_PATHCONV=1 docker compose exec -T mysql mysql -uroot -ppass glider -N -e "$1" 2>/dev/null; }
