# 57. 한 번에 볼 개수: 처음 20건, 마지막으로 고른 값 하나를 모든 목록에 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-055 (`01_planning/01_feature/requirements.md`, 변경) |
| 계획 | `02_plan/02_screen/57-page-size-global.md` |
| 구현 | `03_build/02_screen/57-page-size-global.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright 1.49.1 Chromium). **배포하지 않음** |
| 날짜 | 2026-11-27 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다: B1·B2·B4, F39, 목록 관련 브라우저 단계(spaces·board·lists·admin·members·react·dashboard), F13·F16. 스키마 변경 없음.
- DB는 다음 순서로 썼다.
  - `paging`은 사용자 개발 DB(시험 데이터 54·55)에서 돌렸다. DB를 바꾸지 않는다.
  - 나머지는 그 DB를 백업(`backup57pre.sql`)한 뒤 시드(`seed53.sql`)에서 단계마다 되돌리며 돌렸다.
  - 끝나고 백업으로 되돌렸다(위키 719).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면) | `Tests run: 154, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  18 passed (18)`, `Tests  108 passed (108)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` | `Started TasWikiApplication in 25.053 seconds`, 헬스 `healthy` |
| F39 | `bash sdd/99_toolchain/browser/run.sh paging` (개발 DB) | 아래 원문. `OK` 7, `FAIL` 0, `403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| F21~F30 | `browser/run.sh` spaces·board·lists·admin·members·react·dashboard (시드) | `OK` 54, `FAIL` 0, 모든 단계 `403 또는 토큰 없음 0`(19·13·7·11·6·5·16). spaces의 `회원: 공간 메인 → 위키 트리(10개씩 고름, 하위 문서) → 2페이지` 통과 |
| F13·F16 | `bash sdd/99_toolchain/permission/all.sh seed53.sql` | `OK` 290, `!!` 0 |

`paging` 단계 원문(개발 DB)
```
OK   로그인
     공간 22개, 첫 페이지 20행, 처음 값 20(저장 null), 선택 상자가 번호 오른쪽 true
     50개 고름 → 다시 열기: 개수 50, 22행, 저장 50
OK   전체공간보기: 처음 20개, 페이지 번호 맨 오른쪽에 개수 선택, 50개로 바꾸면 한 페이지·다시 열어도 50
     공간 4
OK   [시험] 01 공간 번호 찾기 (API)
     이어 쓴 개수 50, 전체 341건, 1페이지 50건, 2페이지 50건, 10개씩 10건(1페이지 선택 true), 저장 10
OK   내 위키목록: 공간 목록에서 고른 50을 이어 씀, 2페이지, 10개로 바꾸면 첫 페이지부터 10건
     맨 위 문서 10개씩 10, 20개씩 20, 요청 wiki-tree page=1 size=10 / wiki-tree page=2 size=10 / wiki-tree page=1 size=20
OK   위키 트리(서버 나눔): 내 위키에서 고른 10을 이어 씀(size=10), 20개로 바꾸면 size=20으로 첫 페이지
     20개씩 16행 → 10개씩 10행, 요청 posts page=1 size=20 / posts page=1 size=10 / posts page=2 size=10
OK   게시판(서버 나눔): 트리에서 고른 20을 이어 씀, 10개로 바꾸면 size=10으로 첫 쪽
     posts size=100000 → 20(16건), wiki-tree size=7 → 20(20개), posts size 없음 → 20, posts size=50 → 50
OK   서버는 size가 없거나 정한 값 밖이면 20 (게시판·트리 API)
합계 1, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 0
```

- 첫 실행에서 게시판 단계가 `FAIL … 게시판 요청이 맞지 않음`이었다. 시나리오가 2쪽 요청이 나가기 전에 판정했기 때문이다. 응답을 기다리게 고친 뒤 위 원문처럼 통과했다.
- 화면 단위 테스트가 확인하는 것
  - 처음 값은 20이다. 고른 값은 `taswiki.pageSize` 하나에 저장되고, 다시 열면 그 값이다.
  - 같은 화면의 두 목록이 함께 바뀌고 첫 페이지로 간다.
  - 저장된 10이 있으면 게시판·위키 트리가 `size=10`으로 읽는다.
  - 저장이 막혀도 동작한다. 잘못 저장된 값이면 20이다.

## 남은 위험
- 56에서 화면마다 저장한 값(`taswiki.pageSize.<화면>`)은 읽지 않는다. 같은 날 만든 값이라 옮기지 않았고, 브라우저에 남아도 쓰이지 않는다.
- 배포하지 않았다.
