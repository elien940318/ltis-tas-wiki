# 56. 목록 화면 페이지 나눔과 한 번에 볼 개수 선택 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-055 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/56-list-paging.md` |
| 구현 | `03_build/02_screen/56-list-paging.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright 1.49.1 Chromium). **배포하지 않음** |
| 날짜 | 2026-11-27 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B4, F21~F31(React 화면), F13·F16(권한 행렬, 게시판·트리 API 포함), 새 F39.
- 스키마 변경은 없다. API는 게시판·위키 트리에 쿼리 값 `size`만 더했다.
- DB는 다음 순서로 썼다.
  - 새 단계 `paging`은 사용자 개발 DB(V13, 시험 데이터 54·55)에서 돌렸다. 이 단계는 DB를 바꾸지 않는다.
  - 기존 브라우저 단계와 권한 행렬은 그 DB를 백업(`backup56pre.sql`)한 뒤 시드(`seed53.sql`)에서 단계마다 되돌리며 돌렸다.
  - 끝나고 백업으로 되돌렸다(`[시험]` 공간 20, 위키 719). 되돌린 DB에서 `paging`을 한 번 더 돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면) | `Tests run: 154, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  18 passed (18)`, `Tests  104 passed (104)`, `BUILD SUCCESS` |
| B1·B2 | 앱 다시 빌드·기동(`docker compose restart app`) | `Started TasWikiApplication in 24.484 seconds`, 헬스 `healthy` |
| F39 | `bash sdd/99_toolchain/browser/run.sh paging` (개발 DB, 시험 데이터) | 아래 원문. `OK` 7, `FAIL` 0, `합계 1, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| F21~F31 | `browser/run.sh` 기존 17단계(시드에서 차례로) | `OK` 122, `FAIL` 0. 모든 단계 `403 또는 토큰 없음 0`(join 7·main 7·rest 7·account 6·legacy 6·system 6·members 6·admin 11·wikidelete 8·spaces 19·react 5·markdown 33·lists 7·dashboard 16·board 12·spacemanage 7·myinfo 11). spaces의 "위키 트리(맨 위 10개, 하위 문서) → 2페이지"와 board 단계 그대로 통과 |
| F13·F16 | `bash sdd/99_toolchain/permission/all.sh seed53.sql` | `OK` 290, `!!` 0. 위키 트리 API·게시판 API 조회는 stranger 403, 다른 칸 200(이전과 같음) |

`paging` 단계 원문(개발 DB)
```
OK   로그인
     공간 22개, 첫 페이지 20행, 기본 20, 선택 상자가 번호 오른쪽 true
     50개씩: 22행
     다시 열기: 개수 50, 22행
OK   전체공간보기: 20개씩, 페이지 번호 맨 오른쪽에 개수 선택, 50개로 바꾸면 한 페이지
     공간 4
OK   [시험] 01 공간 번호 찾기 (API)
     전체 341건, 1페이지 20건, 2페이지 20건, 10개씩 10건(1페이지 선택 true)
OK   내 위키목록: 20건씩, 2페이지, 10개로 바꾸면 첫 페이지부터 10건
     맨 위 문서 10개씩 10, 20개씩 20, 요청 wiki-tree page=1 size=10 / wiki-tree page=2 size=10 / wiki-tree page=1 size=20
OK   위키 트리(서버 나눔): 기본 10개, 20개로 바꾸면 size=20으로 첫 페이지
     20개씩 16행, 요청 posts page=2 size=10 / posts page=2 size=20 / posts page=1 size=20
OK   게시판(서버 나눔): 기본 10건, 20개로 바꾸면 size=20으로 한 쪽
     posts size=100000 → pageSize 10(10건), wiki-tree size=7 → 10(10개), posts size=50 → 50
OK   서버는 정한 값 밖의 size를 10으로 (게시판·트리 API)
합계 1, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 0
```

- 기존 단계의 콘솔 오류·404는 이전 검증과 같은 것뿐이다.
  - rest가 일부러 보내는 `POST /api/wikis/1/agree` 404.
  - wikidelete가 일부러 연 지운 글 `GET /api/wikis/23` 404.
  - 시드 DB의 회원 2번 프로필 사진 파일이 없어서 나는 `/resource/real/2/…/thumb_….png` 404(wikidelete·myinfo).
- 화면 단위 테스트가 확인하는 것
  - 선택 상자가 페이지 번호 뒤(오른쪽)에 있고, 선택지는 "10개씩·20개씩·50개씩·100개씩"이다.
  - 45건이 20건씩 나뉘고 3페이지에 41~45가 보인다. 50개로 바꾸면 한 페이지가 된다.
  - 다시 열어도 50개씩이다(`taswiki.pageSize.myWikis`).
  - 10건 이하 목록에는 번호도 선택 상자도 없다.
  - 저장이 막힌 브라우저에서도 동작한다.
  - 게시판은 `?page=1&size=20`을 보내고 주소의 쪽을 지운다. 위키 트리는 `?page=1&size=20`을 보낸다.

## 남은 위험
- 내 위키·공간 목록은 서버가 전부 준다(관리자 내 위키 341건에서 문제없음). 한 사람의 글이 수천 건이 되면 응답이 커지므로 서버 나눔으로 옮긴다.
- 게시판에서 개수를 바꾸면 앞 쪽·새 개수 요청이 한 번 더 나간다(원문의 `posts page=2 size=20`). 화면 결과는 맞다.
- 즐겨찾기·템플릿·관리자 목록의 나눔은 화면 단위 테스트와 같은 공통 부품으로 확인했다. 브라우저 단계는 전체공간보기·내 위키목록·위키 트리·게시판만 본다.
- 배포하지 않았다.
