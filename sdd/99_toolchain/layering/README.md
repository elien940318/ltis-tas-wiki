# 계층 전환 응답 비교 (R-091)

서비스·데이터 계층을 표준 구조(SVC·BIZ·DEM·DQM, `01_planning/03_architecture/application-layering.md`)로 옮기는 작업(88~)은 **동작을 바꾸지 않는다.** 그래서 옮기기 전과 뒤의 조회 API 응답이 같은지 비교한다.

| 파일 | 내용 |
|---|---|
| `snapshot.sh` | 관리자(`admin@taswiki.local`)·회원(`user@taswiki.local`)으로 로그인해 `urls.txt`의 GET 주소를 부르고, 주소마다 파일 하나(첫 줄 상태 코드, 다음 줄부터 본문)로 저장한다. DB를 바꾸지 않는다 |
| `urls.txt` | `계정 주소` 목록. 작업이 옮긴 기능의 조회 API를 더한다(88: 대시보드 16건, 89: 데이터 계층을 옮긴 기능 68건, 모두 84건) |

## 실행
앱을 띄운 상태에서 저장소 루트에서(Git Bash). `MSYS_NO_PATHCONV=1`을 켜지 않는다(쿠키 파일 경로).
```bash
S=<임시 폴더>
bash sdd/99_toolchain/layering/snapshot.sh $S/before    # 코드를 바꾸기 전(앱이 옛 코드로 떠 있을 때)
bash sdd/99_toolchain/layering/snapshot.sh $S/before2   # 한 번 더: 같은지(응답이 안정적인지) 먼저 본다
diff -ri $S/before $S/before2 && echo SAME
# 코드를 바꾸고 docker compose restart app, Started TasWikiApplication 확인 뒤
bash sdd/99_toolchain/layering/snapshot.sh $S/after
diff -ri $S/before $S/after && echo SAME
```
판정: 마지막 줄 `SAME`(차이 없음)이면 통과. `-i`는 태그 목록이 대소문자만 다른 태그(`XSS`·`xss`) 중 하나를 임의로 골라서 쓴다. 로그인할 때마다 바뀌는 방문 수·마지막 방문 시각은 `snapshot.sh`가 가린다(89). 두 번 저장한 "바꾸기 전"끼리 다르면(시각·방문 수처럼 부를 때마다 바뀌는 값) 그 주소는 목록에서 빼거나 따로 확인한다.

- 바꾸기 전 응답은 반드시 **옛 코드가 떠 있을 때** 저장한다. 같은 DB 상태에서 비교해야 하므로 사이에 데이터를 바꾸는 시험(브라우저·권한 행렬)을 돌리지 않는다.
- 저장 폴더는 저장소 밖(작업 폴더)에 둔다. 응답에 개발 DB 내용이 들어 있다.
