# 82. 그룹 관리자의 그룹 회원 관리 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-083 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/82-group-manager-members.md` |
| 구현 | `03_build/01_feature/82-group-manager-members.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-10 |

## 회귀 범위
- B4(자바·화면 전체, 관리자 그룹 화면 테스트 포함), B2(다시 빌드·기동), 새 도구 `permission/group-manager.sh`(관리자 그룹 회원 API로 결과 대조 포함), 내 그룹 화면 눈으로(진단용).
- 제외: `permission/all.sh` 전체(시드 상태 DB 전제, 개발 DB에는 시험 데이터를 남김). B3는 지운 코드가 없어 해당 없음.

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (Git Bash는 `MSYS_NO_PATHCONV=1`) | `Tests run: 179, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  165 passed (165)`, `BUILD SUCCESS` (자바 +4, 화면 +3) |
| B2 | `docker compose restart app` | `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}` |
| 그룹 관리자 | `bash sdd/99_toolchain/permission/group-manager.sh` | `OK` 31줄, `!!` 0. 예: `OK 개발자(등급 1)는 빈 목록 ({"data":[]})`, `OK 아이디는 내보내지 않음`, `OK 운영팀장(남의 그룹 관리자): 개발팀 회원 목록 (403)`, `OK 없는 그룹 (404)`, `OK 넣기 전: 튼튼이는 개발팀 공간을 못 봄 (403)`, `OK 개발자(등급 1)가 넣기 (403)`, `OK 403 뒤 DB 그대로 (0)`, `OK 로그인 없이(CSRF 토큰은 있음) 401 (401)`, `OK 개발팀장이 튼튼이를 개발팀에 넣기 (200)`, `OK 넣은 뒤: 튼튼이가 개발팀 공간을 바로 봄 (200)`, `OK 관리자 그룹 회원 목록에 튼튼이`, `OK 그룹 관리자 본인 빼기 400 (400)`, `OK 뺀 뒤: 튼튼이는 다시 못 봄(R-068) (403)`, `OK 정리: 그룹 회원 행 수가 시작 전과 같음 (0)` |
| 눈으로 | Playwright MCP, 개발팀장(`t02.devlead`)으로 `/app/my/groups`(진단용, 증거 아님) | 내 정보 메뉴에 "내 그룹", "[시험] 개발팀" 패널에 설명·회원 찾기·회원 3명(개발팀장에 "그룹 관리자" 배지, 고르기 칸 없음)·고른 회원 빼기. 데이터는 바꾸지 않음 |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-083-AC1 | 통과 | 화면 테스트(넣기·빼기), `group-manager.sh`(개발팀장 목록·넣기·빼기 200), 브라우저 |
| R-083-AC2 | 통과 | `group-manager.sh`(403·404·400), `MyGroupServiceTest`·`MyGroupApiControllerTest` |
| R-083-AC3 | 통과 | `group-manager.sh`(넣은 뒤 공간 200, 뺀 뒤 403) |
| R-083-AC4 | 통과 | 화면 테스트(등급 1 메뉴 없음, 그룹 없으면 안내) |
| R-083-AC5 | 통과 | B4(관리자 그룹 화면 테스트 포함), `group-manager.sh`의 관리자 API 대조, `--check` 2개 |

## 남은 위험
- 등급은 로그인할 때 세션에 담긴다. 관리자가 그룹 관리자의 등급을 내려도 그 사람이 다시 로그인할 때까지는 내 그룹을 쓸 수 있다(다른 등급 검사와 같은 한계).
- 그룹 관리자가 넣은 회원은 그 그룹이 권한을 가진 모든 공간의 권한을 받는다. 공간 관리자는 이 변경을 따로 승인하지 않는다(그룹 공개를 고른 공간 설정의 뜻 그대로).
- `permission/all.sh` 전체는 돌리지 않았다.

## 배포
- 배포 환경이 없어 배포하지 않음.
