# 위키 목록 확인 (F21)

9단계 9-1(`34-wiki-list-screens`, 2026-11-25 R-019·R-049)을 curl로 확인한다: 새 목록 API(내 위키·검색·키워드), 옛 주소 이동, 지운 시험용 주소, 원본 홍보 자료 삭제. 앱이 떠 있어야 하고, 개발 DB(공간 1)에 위키·템플릿을 만들므로 먼저 백업하고 끝나면 되돌린다.

| 파일 | 내용 |
|---|---|
| `api.sh` | 각 줄 `OK`·`!!`. 옛 주소 8개 이동, 지운 주소 7개 404, 새 API 401, 검색(제목+본문·LIKE 이스케이프·검색어 400), 내 위키, 키워드(지금 리비전 기준·공백·한글 태그), 템플릿 작성일, 화면의 홍보 문구·플러그인·DB 홍보 메뉴 없음 |

## 실행
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/wikilist/api.sh | tee f21.txt
grep -c "^OK" f21.txt; grep "^!!" f21.txt     # !! 없음
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
- 공간 권한(비공개 공간의 제목·태그가 새 API에 나오지 않는지)은 `99_toolchain/permission/lists.sh`(F16)가 본다.
- 화면 동작(헤더 검색창, 키워드 고르기, 템플릿 작성·지우기)은 `99_toolchain/browser`의 `lists` 단계가 본다.
- `MSYS_NO_PATHCONV=1`을 켜고 실행하지 않는다(쿠키 파일 경로).
