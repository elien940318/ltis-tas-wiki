# 마크다운 위키 확인 (F19)

마크다운 위키 API(R-016 8단계, 2026-11-25 `30-markdown-engine`)를 curl로 확인한다. 앱이 떠 있어야 하고, 개발 DB에 위키를 만들고 고치므로 먼저 백업하고 끝나면 되돌린다.

| 파일 | 내용 |
|---|---|
| `api.sh` | 미리보기 → 작성 → DB(형식·원문 md5·파생 행) → 조회 → 수정(리비전·백업·파생 행) → 옛 리비전 409 → (31) 옛 주소·조회수·댓글·즐겨찾기 → (32) 첨부·템플릿·하위 글·리비전 → 401·CSRF·400·404 → 옛 형식(GLIDER) 문서. 줄마다 `OK`·`!!` |
| `template-edit.sh` | 템플릿 고치기 API(81, R-082): 작성자·관리자 200, 남(등급 1) 403과 DB 그대로, 빈 이름·본문 400, 없는·지운 템플릿 404, 로그인 없이 401, CSRF 없이 403, 목록·보기의 `canEdit`. 만든 템플릿은 끝에 DB에서 지워 백업 없이 돌려도 된다. 개발 계정과 시험 계정 `t07.viewer`(R-075)를 쓴다. 판정: `!!` 0, `OK` 19 |

- 첨부 업로드는 `curl -F "file=@$(cygpath -m 경로)"`로 보낸다. Git Bash의 curl은 Windows 프로그램이라 `/tmp/…`를 읽지 못한다(curl exit 26, 2026-11-25 32).

## 실행
저장소 루트에서(Git Bash). `MSYS_NO_PATHCONV=1`을 켜지 않는다(쿠키 파일 경로가 curl과 awk에서 달라져 CSRF 토큰이 빠진다).
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/markdown/api.sh | tee f19.txt
grep -c '^OK' f19.txt; grep '^!!' f19.txt     # 119, 없음 (2026-11-25 34: 옛 템플릿 목록 화면 확인 2줄을 이동 확인 1줄로. 33 기준 120, 30 기준 53, 31 기준 68, 32 기준 118)
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
- 시험 문서(`api.sh` 안의 heredoc)는 한글·GFM·알림 블록·각주·Mermaid·원문 HTML·XSS 입력을 담고 있다. 파일로 만들어 `--data-binary @파일`로 보내므로 Windows 명령줄의 CP949 문제가 없다.
- 원문 비교: DB의 `md5(we_wiki_text)`와 시험 파일의 md5(파일 끝 줄바꿈 제외. JSON으로 옮길 때 빠지므로)가 같아야 한다.
- 조회 응답의 `markdown` 필드에는 시험용 `<script>`가 글자로 들어 있다(원문). 화면에 넣는 `html` 필드만 위험 값이 없는지 본다.
- 회원 `user@taswiki.local`이 공간 1(기본 공간, 수정 `ALLGROUP`)에 쓴다. 공간 권한(비공개 공간의 403)은 `../permission/all.sh`의 "마크다운 위키 API".
