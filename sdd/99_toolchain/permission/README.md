# 공간 권한 확인 (curl 권한 행렬)

공간의 조회·수정·관리 권한을 서버가 검사하는지 역할별로 확인한다(R-043, 2026-11-23). 개발 DB에 시험 회원과 비공개 공간을 만들고, 끝나면 주어진 백업으로 되돌린다.

| 파일 | 내용 |
|---|---|
| `setup.sql` | 시험 데이터: 회원 3(조회만)·4(수정 가능)·5(권한 없음)는 회원 2(user@)를 복제(같은 비밀번호), 공간 2는 회원 2가 개설한 비공개 공간(조회·수정 `USER`), 회원 5의 가입 신청 |
| `lib.sh` | `pc`(CSRF 토큰을 붙이는 curl), `login`, `q`(DB 조회) |
| `read.sh` | 조회 경로 30개(2026-11-25 36: 공간 설정·가입 관리 행을 새 API 2개·옛 주소 이동 2개로, 옛 권한 목록 API 2행 삭제. 35: 공간 메인·정보 행을 새 API 2개와 옛 메인 이동 1개로. 34: 지운 `/wiki/list/2` 행 뺌)를 역할 5개(stranger·viewer·editor·owner·admin)로 부른 표 |
| `write.sh` | 변경 요청 110개(2026-12-10 81: 템플릿 고치기 API 2행(남 403·자기 200). 2026-11-25 36: 옛 공간 관리 6행을 새 API·그룹 공개 승인·초대 수락 시험 22행으로. 35: 공간 즐겨찾기·가입 신청 API 8개. R-016: 마크다운 위키 API 11개, 31에서 댓글·즐겨찾기·조회수·잠금 13개(R-077: 잠금 2행은 잠금 API 404·등급 1 수정의 리비전 409로), 32에서 첨부·하위 글·리비전·템플릿 22개 추가). 권한 없는 역할로 먼저 보내 403·404를 확인하고, 권한 있는 역할로 성공을 확인한다. 끝에 DB 상태 |
| `lists.sh` | 목록 화면·API 31개(2026-11-25 36: 공간 설정·가입 관리·그룹·회원 고르기 API 4개. 35: 옛 공간 목록 3개를 `/api/spaces?scope=…` 3개와 공간 정보·트리 API로)에 권한 없는 회원(stranger)에게 비공개 공간의 이름·제목·태그가 나오는지(2026-11-24 R-019: `/api/me/favorites` 추가. 2026-11-25 34: 옛 목록 화면 `/search`·`/space/tag`·`/wiki/mywiki`·`/template/list`를 새 API `/api/me/wikis`·`/api/search/wikis`·`/api/tags`·`/api/tags/wikis`·`/api/markdown/templates`로 바꿈) |
| `all.sh` | 백업으로 되돌리기 → `setup.sql` → 개설자로 위키·게시글·댓글·템플릿·즐겨찾기 만들기, 권한 없는 회원(stranger)의 비공개 공간·위키 즐겨찾기를 SQL로 넣기(즐겨찾기 뒤 권한을 잃은 경우) → 위 셋(목록 실측 앞에 비공개 공간의 마크다운 위키·태그 `r043mdwiki`·`r043mdtag`를 만들고 작성자를 stranger로 바꿔 둔다 = 권한을 잃은 공간의 내 글, 34) → 백업으로 되돌리기 |
| `group-manager.sh` | 그룹 관리자의 그룹 회원 관리(82, R-083). 시드 DB가 아니라 시험 계정(R-075, testdata `MODE=organized`)으로 돈다: 개발팀장(그룹 관리자)이 튼튼이를 "[시험] 개발팀"에 넣고 빼기, 운영팀장·개발자(등급 1) 403, 없는 그룹 404, 본인 빼기·빈 목록·잘못된 번호 400, 401·CSRF 403, 넣은 뒤 "[시험] 권한 2 개발팀" 보기 200 → 뺀 뒤 403. 만든 그룹 회원 행은 끝에 지운다. 판정: `!!` 0, `OK` 31 |

## 실행
앱을 띄운 상태에서 저장소 루트에서(Git Bash).
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/permission/all.sh backup.sql | tee result.txt
grep -c '^OK ' result.txt; grep '^!!' result.txt     # 110, 없음 (81 뒤 110은 2행을 더한 기대값으로 시드 DB에서 아직 돌리지 않음, 35 뒤 92, 2026-11-24까지 38, 30 뒤 49, 31 뒤 62)
```
판정(2026-11-23 기준): 조회 표는 stranger 403(다른 공간 경로는 모두 404), viewer는 보기만, editor는 보기·수정, owner·admin은 모두(공간 설정 화면은 보안 설정의 등급 3 규칙 때문에 등급 1인 owner도 403). 변경 행렬 `OK` 38·`!!` 0. 목록은 stranger 칸이 비어 있음(`/user/myspace`는 본인이 가입 신청한 공간이라 나오는 것이 정상).

- **DB 전제**: `setup.sql`이 회원 3·4·5번과 공간 2번을 번호를 지정해 넣으므로, 백업은 회원 1·2번과 공간 1번만 있는 DB(시드 상태)여야 한다. 개발 DB에 시험하며 남은 회원·공간이 있으면 `setup.sql`이 중복 키로 실패하고 시험 회원 로그인이 `/user/null`로 이동한다. 그때는 시드 SQL(`src/main/resources/db/migration/V1__baseline.sql` + V2의 스키마 변경 3줄(`WE_USER_PWD` VARCHAR(100), `WE_USER_PWD_RESET_YN` 추가, `WE_USER_KEY` 삭제. `V2__bcrypt_passwords`는 자바라 SQL 파일이 없다, 2026-11-24 R-018) + `docker/flyway-dev/R__dev_seed.sql`, 앞에 기존 테이블 `DROP`. `flyway_schema_history`는 지우지 않는다)을 이어 붙인 파일을 백업 인자로 주고, 끝난 뒤 원래 백업을 따로 되돌린다(2026-11-24. 5-3 Flyway 전에는 initdb SQL 4개).
- 위키·글·댓글·첨부·가입 신청·템플릿 번호는 `all.sh`가 만든 뒤 조회해서 `read.sh`·`write.sh`에 넘긴다(전에는 3·1번으로 고정이라 DB에 위키가 2개일 때만 맞았다, 2026-11-24).
- **`MSYS_NO_PATHCONV=1`을 켜고 실행하지 않는다.** 쿠키 파일 경로 `/tmp/space-permission`을 curl(Windows 프로그램)과 awk(Git Bash)가 서로 다른 폴더로 읽어 CSRF 토큰이 빠지고 쓰기 요청이 403이 된다.
- 첨부 내려받기는 가짜 첨부(`/x/r043.txt`)라 권한 통과 뒤 파일이 없다는 로그가 남는다(정상).
- 앱이 막 떴을 때 실행하면 로그인이 실패할 수 있다. 첫 화면이 200이 된 뒤 몇 초 기다린다.
