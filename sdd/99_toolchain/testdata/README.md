# 대량 시험 데이터 (R-053)

화면·성능을 시험할 데이터를 개발 DB에 만든다. 화면과 같은 API로 만들어서 위키 트리·태그·리비전·대시보드 수 같은 파생 데이터가 실제와 같게 생긴다(2026-11-27, `sdd/*/10_test/54-bulk-test-data.md`).

## 실행
앱이 떠 있을 때(`docker compose --profile app up -d`) 저장소 루트에서 실행한다. **개발 DB에 데이터를 더하므로 먼저 백업한다.**
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/testdata/run.sh                   # 기본값으로 만든다(아래 표)
bash sdd/99_toolchain/testdata/run.sh SPACES=5 WIKIS=10 CHILDREN=3 POSTS=5 COMMENTS=2
# 되돌리기
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
- 브라우저 도구와 같은 Playwright 이미지의 Node로 compose 네트워크의 `http://app:8080`에 붙는다. PC에 Node가 없어도 된다.
- 끝에 `합계 공간 n, 위키 n(하위 글 n), 게시글 n, 댓글 n, 실패 0`을 낸다. 실패가 있으면 종료 코드 1이다.
- 이미 `[시험]` 공간이 있으면 멈춘다(종료 코드 2). 그래도 더 만들려면 `FORCE=1`.

## 만드는 것 (기본값)
| 설정 | 기본 | 내용 |
|---|---|---|
| `SPACES` | 20 | 공간 `[시험] 01 개발팀 위키` … `[시험] 20 사내 공지`. 1~16번은 모두 보기·모두 수정, 17·18번은 모두 보기·관리자만 수정, 19·20번은 관리자만 보기(일반 회원에게 안 보임) |
| `WIKIS` | 35 | 공간마다 위키. 마크다운 본문(제목·목록·표, 일부 코드·Mermaid), 태그 2~3개(공통 목록 18개) |
| `CHILDREN` | 10 | 그중 하위 글 수(앞의 맨 위 글 5개 중 하나 아래) |
| `POSTS` | 15 | 공간마다 게시글 |
| `COMMENTS` | 10 | 공간마다 댓글을 다는 위키 수(위키 하나에 하나) |
| `USERS` | 개발 계정 3개 | 글쓴이를 돌아가며 쓴다(`admin`·`user`·`tester1`, 비밀번호 `PASSWORD`, 기본 `taswiki1234`). 관리자만 수정·보기 공간은 admin이 쓴다 |
| `SEED` | 20261127 | 같은 값이면 같은 내용 |

기본값으로 공간 20개, 위키 700개(하위 글 200개), 게시글 300개, 댓글 200개다. 2026-11-27 개발 DB에서 30초쯤 걸렸다.
