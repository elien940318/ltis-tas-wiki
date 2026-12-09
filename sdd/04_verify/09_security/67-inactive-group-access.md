# 67. 지운 그룹·뺀 그룹 회원이 공간 권한을 계속 받는 문제 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-068 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/09_security/67-inactive-group-access.md` |
| 구현 | `03_build/09_security/67-inactive-group-access.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright Chromium 1.49.1). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - 기본: B1·B2·B4
  - 새 항목: F45(`groupaccess`)
  - 영향: 기존 브라우저 단계 `spaces`·`spacemanage`·`wikimove`
- 권한 도구 `99_toolchain/permission/`은 시드 DB 전제라 돌리지 않았다(계획에 적은 이유).
- 스키마 변경이 없어 스키마 확인은 하지 않았다(배포 환경도 없음).
- DB는 사용자 개발 DB를 썼다.
  - 시작 상태: 위키 719, 최대 번호 741, 그룹 2, 공간 23
  - 시험 전에 백업하고, 단계마다 되돌렸다. 마지막에 되돌린 뒤 같은 수치다.
  - `spacemanage`가 올린 공간 로고 파일 하나를 지웠다. 그 뒤 데이터 폴더의 새 파일은 방문 수 파일(`visitCountInfo.dat`)뿐이다.

## 수정 전 상태 (66 검증 기록의 DB 확인)
- 그룹을 지운 뒤 그룹 행과 그룹 회원 행은 모두 `N`이었지만 공간 권한 행은 남아 있었다. 회원은 그 공간 수정 권한을 계속 받았다(`04_verify/01_feature/66-wiki-move-group-manager.md`).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`, 앱이 기동을 마친 뒤 단독 실행) | `Tests run: 170, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  20 passed (20)`, `Tests  137 passed (137)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` (컨테이너 안 Maven 빌드 뒤 기동) | `Started TasWikiApplication in 15.67 seconds`(2026-12-09 09:49) |
| F45 | `bash sdd/99_toolchain/browser/run.sh groupaccess` | 아래 원문. `OK` 5, `FAIL` 0, `합계 13, 403 또는 토큰 없음 2`(일부러 보낸 403 두 건, 토큰 헤더 있음), `콘솔·페이지 오류 2`(아래 참고) |
| 영향 | `browser/run.sh spaces` | `OK` 10, `FAIL` 0, `합계 19, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 1`(아래 참고) |
| 영향 | `browser/run.sh spacemanage` | `OK` 7, `FAIL` 0, `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| 영향 | `browser/run.sh wikimove` | `OK` 8, `FAIL` 0, `합계 29, 403 또는 토큰 없음 4`(일부러 보낸 403), `콘솔·페이지 오류 3`(아래 참고) |

`groupaccess` 원문
```
     그룹 3, 공간 24, 위키 742, 회원 2
OK   준비: 관리자가 그룹(회원 포함)·그룹 공개 공간(조회·수정 그룹)·위키를 만든다 (API)
     보기 200, canEdit true, 공간 목록 true, 들어간 공간 true, 검색 true, 글쓰기 200
OK   그룹 회원: 공간 목록·검색에 나오고 보기·쓰기 가능
     보기 403, canEdit null, 공간 목록 false, 들어간 공간 false, 검색 false, 글쓰기 403
OK   그룹에서 뺀 회원: 보기·쓰기 403, 공간 목록·검색에서 빠짐
     보기 200, canEdit true, 공간 목록 true, 들어간 공간 true, 검색 true, 글쓰기 200
OK   다시 넣은 회원: 권한이 돌아옴
     보기 403, canEdit null, 공간 목록 false, 들어간 공간 false, 검색 false, 글쓰기 403 / 구성원의 그룹 0, 설정의 고른 그룹 0
OK   지운 그룹: 회원 403, 공간 정보 구성원·설정의 고른 그룹에 지운 그룹이 없음

== GET 외 요청
403 POST /api/spaces/24/wikis  header=true field=false (user, fetch)
403 POST /api/spaces/24/wikis  header=true field=false (user, fetch)

합계 13, 403 또는 토큰 없음 2
== 콘솔·페이지 오류 2
== 404 응답 user GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png, admin GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png
```
- 위 "GET 외 요청"에는 200·302 줄을 빼고 적었다.
- 세 단계의 콘솔 오류는 모두 대시보드의 프로필 사진 404다. 65 검증 기록에 적은 개발 데이터 문제(`user@taswiki.local`의 사진 파일이 데이터 폴더에 없음)이고, 사용자가 처리하지 않기로 했다(2026-12-09).
- `spaces`·`spacemanage`·`wikimove`를 처음 한꺼번에 돌릴 때 로그 파일 이름을 잘못 써서 세 로그가 한 파일에 덮어써졌다. 판정 수치는 단계마다 바로 읽어 맞다. 콘솔 오류 내용은 `spaces`만 다시 돌려 확인했다(`OK` 10, `FAIL` 0, 콘솔 오류 1 = 관리자 대시보드의 위 404).

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-068-AC1 | 통과 | `groupaccess` 그룹에서 뺀 회원 단계(보기·쓰기 403, 공간 목록·들어간 공간·검색 false) |
| R-068-AC2 | 통과 | `groupaccess` 지운 그룹 단계(403, 구성원의 그룹 0, 설정의 고른 그룹 0) |
| R-068-AC3 | 통과 | `groupaccess` 그룹 회원·다시 넣은 회원 단계, `spaces`·`spacemanage`·`wikimove` FAIL 0 |
| 회귀 | 통과 | B4, 브라우저 4단계 FAIL 0 |

## 남은 위험
- 대시보드·회원 목록 등 `viewableSpace`를 쓰는 다른 목록은 검색 목록과 같은 조각이라 따로 확인하지 않았다.
- 권한 행렬 도구(`permission/`)는 돌리지 않았다. 시드 DB로 다시 돌릴 때 이 변경도 함께 확인된다.

## 배포
- 배포 환경이 없어 배포하지 않음.
