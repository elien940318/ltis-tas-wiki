# 65. 위키 이동(부모 변경·공간 이동, 하위 글과 딸린 데이터 함께) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-066 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/65-wiki-move.md` |
| 구현 | `03_build/01_feature/65-wiki-move.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright Chromium 1.49.1). **배포하지 않음** |
| 날짜 | 2026-12-08 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - 기본: B1·B2·B4
  - 새 항목: F44(`wikimove`)
  - 영향: F22·F16·F29는 `wikimove` 안에서 트리·권한을 보고, 삭제 코드는 B4(`WikiDeleteServiceTest`)로 봤다.
  - 기존 항목: F19(`markdown`)
- 스키마 변경이 없어 스키마 확인은 하지 않았다(배포 환경도 없음).
- DB는 사용자 개발 DB(위키 719, 최대 번호 741, 즐겨찾기 2행)를 썼다.
  - `wikimove`·`markdown` 전에 백업하고, 끝난 뒤 되돌렸다. 두 단계가 올린 파일(데이터 폴더의 새 파일 3개)도 지웠다.
  - 되돌린 뒤 위키 719개, 최대 번호 741, 즐겨찾기 2행이다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`, 앱이 기동을 마친 뒤 단독 실행) | `Tests run: 167, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  20 passed (20)`, `Tests  137 passed (137)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` (컨테이너 안 Maven 빌드 뒤 기동) | `Started TasWikiApplication in 17.965 seconds`(17:07) |
| F44 | `bash sdd/99_toolchain/browser/run.sh wikimove` | 아래 원문. `OK` 7, `FAIL` 0, `합계 18, 403 또는 토큰 없음 2`(일부러 보낸 403 두 건, 토큰 헤더는 있음), `콘솔·페이지 오류 2`(아래 참고) |
| F19 | `browser/run.sh markdown` | `OK` 15, `FAIL` 0, `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |

`wikimove` 원문
```
     P 742, C 743, G 744, 옮길 공간 3(ADDT 문서, 후보 18개), 새 부모 745
OK   회원: 공간 1에 문서 P ─ 하위 C ─ 하위 G, P에 댓글·즐겨찾기 (API)
OK   화면: 이동 → 창에 하위 글 안내 → 공간·부모 고르기 → 옮기기 → 공간 이름이 바뀜
OK   새 공간 트리: 새 부모 ─ P ─ C ─ G, 원래 공간 트리에는 없음
     공간 3, 댓글 1, 태그 r066, 리비전 1, 즐겨찾기 공간 3, G 공간 3
OK   딸린 데이터: 댓글·태그·리비전·즐겨찾기가 따라감
     하위 글 아래 400, 지금 자리 400
OK   막는 경우: 자기 하위 글 아래·지금 자리 400
OK   맨 위로: 공간 1의 맨 위로 옮기면 P가 맨 위 묶음이 되고 C·G가 그 아래
     남의 글 canMove false, 버튼 0, 이동 403, 후보 403 / 관리자가 회원 글 이동 200 / 수정 권한 없는 공간(20) 403
OK   권한: 남의 글은 이동 버튼 없음·403, 관리자는 남의 글도, 수정 권한 없는 공간으로는 403

== GET 외 요청
400 POST /api/wikis/742/move  header=true field=false (user, fetch)
400 POST /api/wikis/742/move  header=true field=false (user, fetch)
403 POST /api/wikis/746/move  header=true field=false (user, fetch)
403 POST /api/wikis/742/move  header=true field=false (user, fetch)

합계 18, 403 또는 토큰 없음 2
== 콘솔·페이지 오류 2
== 404 응답 user GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png, admin GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png
```
- 콘솔 오류 2건은 대시보드의 위 404 두 건(회원·관리자 화면)이다. 이번 변경과 관계없는 개발 데이터 문제다.
  - 이 파일은 `user@taswiki.local`의 프로필 사진이다(`we_profile`에 저장 이름이 있다). 데이터 폴더에 파일이 없다.
  - 이 단계에서 회원이 최근 문서를 써서 대시보드 최근 목록에 그 회원 사진이 보이게 되면서 드러났다.
  - 앞선 단계(`persona64` 등)에서는 회원 문서가 대시보드 목록에 오르지 않아 보이지 않았다.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-066-AC1 | 통과 | `wikimove` 화면·새 공간 트리 단계, `WikiMoveServiceTest`(깊이 계산) |
| R-066-AC2 | 통과 | `wikimove` 딸린 데이터 단계(댓글 1·태그·리비전·즐겨찾기 공간 3, 하위 글 G도 공간 3). 첨부는 위키 번호로만 이어지는 것을 매퍼·스키마로 확인(`WE_WIKI_FILE`에 공간 컬럼 없음) |
| R-066-AC3 | 통과 | `wikimove` 맨 위로 단계, `WikiMoveServiceTest` |
| R-066-AC4 | 통과 | `wikimove` 권한 단계(남의 글 버튼 0·403, 수정 권한 없는 공간 20으로 403, 관리자는 200), `WikiMoveServiceTest`(등급 3·8 거부) |
| R-066-AC5 | 통과 | `wikimove` 막는 경우 단계, `WikiMoveServiceTest` |
| 회귀 | 통과 | B4, `markdown` FAIL 0 |

## 남은 위험
- 첨부 파일을 단 문서의 이동은 브라우저 단계로 직접 보지 않았다. 첨부 행(`WE_WIKI_FILE`)과 파일 권한 검사(`/api/files`)는 위키 번호로 공간을 찾으므로 고칠 것이 없다고 판단했다.
- 같은 부모 안 순서 바꾸기는 범위 밖이다. 같은 공간에서 다른 부모로 옮기면 그 부모의 마지막 하위 글이 된다.

## 배포
- 배포 환경이 없어 배포하지 않음.
