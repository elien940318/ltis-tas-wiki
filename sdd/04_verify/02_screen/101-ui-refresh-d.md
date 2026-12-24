# 101. 화면 전체 UI 개선(D안: 2단 탭형 헤더 + 플랫) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-101 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/101-ui-refresh-d.md` |
| 구현 | `03_build/02_screen/101-ui-refresh-d.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7.44, Playwright 1.49.1). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위와 DB
- 회귀 범위: B4(자바·화면), B1, B2, 브라우저 18단계(화면이 바뀐 곳 전부: `join` `react` `markdown` `lists` `spaces` `spacemanage` `board` `dashboard` `admin` `members` `system` `myinfo` `darkmode` `loginlayout` `wikidelete` `wikimove` `editorview` `semutree`), 코드 목록·작업 목록 도구. 서버·API·DB를 바꾸지 않아 권한 행렬·마이그레이션은 하지 않았다.
- DB 순서:
  1. 개발 DB를 백업했다(`backup-101.sql`, 저장소 밖).
  2. 개발 DB에서 18단계를 돌렸다(단계마다 백업으로 되돌림).
  3. 빈 DB `fresh_101`을 만들고 둘째 앱 컨테이너(`docker compose --profile app run -d --no-deps --name tw-seed101 -e DB_NAME=fresh_101 app`)로 시드 DB를 만들어 덤프했다(`seed-101.sql`, 회원 2·공간 1).
  4. 그 앱에 `BASE=http://tw-seed101:8080`으로 18단계를 돌렸다(단계마다 시드로 되돌림).
  5. 끝난 뒤 둘째 컨테이너와 `fresh_101`을 지웠다.
- 개발 DB는 지우지 않았다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 195, Failures: 0, Errors: 0, Skipped: 0`. 화면 `Test Files  24 passed (24)`·`Tests  173 passed (173)`(`Duration  86.62s`). `BUILD SUCCESS`(5분 9초) |
| B1·B2 | `docker compose restart app`(컨테이너 안 `mvn clean package`, 화면 빌드 포함) | ✅ `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}`, `/app/login` 200(새 CSS `assets/index-CWjiAIws.css`) |
| 브라우저(시드) | 단계별, 시드로 되돌린 뒤 실행(아래 표) | ✅ 16단계 `FAIL` 0(`wikimove`·`editorview`는 개발 DB 결과를 씀, 아래) |
| 브라우저(개발 DB) | `wikimove`·`editorview` | ✅ `wikimove` `OK` 8·`FAIL` 0, `합계 29, 403 또는 토큰 없음 4`(일부러 낸 403), `== 콘솔·페이지 오류 0`. `editorview` `OK` 11·`FAIL` 0, `합계 6, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| 되돌리기 | `backup-101.sql` 복원 | ✅ 회원 15·사용 중 위키 290·공간 11(시험 전과 같음) |
| 코드 목록 | `build_codemap.py --check` | ✅ `OK` |
| 작업 목록 | `build_index.py --check` | ✅ `OK` |

### 브라우저 단계(시드)
| 단계 | OK·FAIL | 요청·오류 |
|---|---|---|
| join | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0`, `find-id: 200 {"data":{"maskedId":"u***@taswiki.local"}}` |
| react | 7·0 | `합계 5, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| markdown | 15·0 | `합계 33, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| lists | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| spaces | 10·0 | `합계 19, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| spacemanage | 7·0 | `합계 7, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| board | 8·0 | `합계 13, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| dashboard | 7·0 | `합계 16, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| admin | 8·0 | `합계 11, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| members | 6·0 | `합계 6, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| system | 5·0(3번 모두) | `합계 6, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0`. `공간 만들기 단추 1, 개설한 공간 탭 1` |
| myinfo | 6·0 | `합계 11, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| darkmode | 5·0 | `합계 3, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| loginlayout | 2·0 | `합계 0, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| wikidelete | 5·0 | `합계 8, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| semutree | 8·0 | `합계 13, 403 또는 토큰 없음 1`(일부러 낸 403), `== 콘솔·페이지 오류 0` |

## 메모
- **B4 첫 실행의 실패.** 처음 B4는 화면 테스트 38건이 실패했다(시간 초과·요소 못 찾음). 그때 PC에서 Vite 개발 서버와 브라우저가 함께 돌고 있었다. 원인을 나누려고 Docker에서 화면 테스트만 바꾸기 전 판(HEAD)과 이번 판으로 따로 돌렸다.
  - HEAD는 두 번 모두 통과했다(79·84초).
  - 이번 판은 한 번은 2건이 시간 초과(98초)였고, 한 번은 모두 통과했다(86초).
  - 파일별 시간은 비슷했다. 가장 큰 차이는 `WikiPages.test.tsx`로 26초에서 30초가 됐다.
  - 4초에 가까운 테스트는 HEAD에도 있었다.
  - 다른 일을 끈 뒤 B4는 실패 0이었다(위 표). 시간 한도를 늘리는 설정은 넣지 않았다.
- **개발 DB 결과.** 개발 DB에서 먼저 돌린 18단계는 `join`·`lists`·`spacemanage`·`board`·`dashboard`·`system`에서 실패가 있었다. 시드에서는 `system` 말고는 모두 통과했다. 원인은 DB였고 화면 변경은 아니었다.
  - 2026-12-14 시험이 남긴 같은 이름의 데이터가 있었다. 회원 `r026@taswiki.test`, 공간 `r039 비공개`, `r039 공지` 3건, `r034 …` 위키들. 88 검증에 적은 것과 같다.
  - 개발 DB의 회원 닉네임은 `튼튼이`이고, 스크립트는 시드 닉네임 `tester`를 쓴다.
- **`system`.** 개발 DB 첫 실행(앱을 막 띄운 직후)과 시드 첫 실행에서 실패했다. 공간 목록의 단추·탭을 화면이 다 그려지기 전에 세서 0이 나왔다(`공간 만들기 단추 0`). 다시 돌리면 통과했다. 스크립트가 세기 전에 잠깐 기다리게 고쳤고, 고친 뒤 시드에서 세 번 모두 `OK` 5·`FAIL` 0이었다.
- **`wikimove`·`editorview`.** 이 두 단계는 시드에서 돌리지 않는다.
  - `wikimove`는 회원이 고칠 수 있는 다른 공간이 필요하다(`옮길 다른 공간이 없음`). 89 검증과 같다.
  - `editorview`는 개발 시험 데이터(55)의 Mermaid 문서가 필요하다(README).
  - 그래서 개발 DB 결과를 판정으로 쓴다.

## 판정
통과. 모든 화면이 D안 모양이다. 기능·접근 이름·서버 요청은 바꾸기 전과 같고, 계획대로 이름이 바뀐 것은 로그아웃·위키 부가 동작의 `menuitem`, 로그인 h1뿐이다. 단위 테스트와 브라우저 단계가 통과했다. 배포하지 않음.
