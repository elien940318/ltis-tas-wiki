# 73. 최근 개선 시험 문서(시험 데이터 `MODE=recent`) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-074 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/73-recent-test-data.md` |
| 구현 | `03_build/10_test/73-recent-test-data.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7, 앱 679f965 재빌드). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위
- 앱 코드·스키마·설정 변경이 없어 B4·F 시나리오는 돌리지 않았다(72 커밋 때 상태와 같음). 앱 재기동(B2)과 도구 실행·API 확인만 했다.

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B2 기동 | `docker compose restart app` 뒤 로그·`/actuator/health` | `Started TasWikiApplication in 15.383 seconds`, `UP` |
| 실행 | `bash sdd/99_toolchain/testdata/run.sh MODE=recent` | `합계 공간 4, 위키 58(하위 글 40), 게시글 0, 댓글 2, 다양한 경우 58(첨부 8), 실패 0` |
| 공간별 수 | DB `we_wiki` 공간 24~27 | 51, 2, 1, 4 |
| 이동 표시 | `GET /api/wikis/{n}`의 `canMove`(user·tester1·admin) | A-1(user 작성, 공간 A): `true`·`false`·`true` / 남의 문서(admin 작성): `false`·`false`·`true` / 그룹 문서(user 작성, 공간 D): `true`·`true`·`true` |
| 딸린 데이터 | A-1 `revision`, 댓글 목록 | `"revision":3`, 댓글 2 |
| 공간 노출 | user `GET /api/spaces?scope=all` | 24~27 모두 보임(D는 그룹 회원) |
| 렌더 | 코드 강조 Java 문서 `html` | `language-java` 클래스(화면이 강조) |
| tester1 등급 | DB `we_profile` | 3 |
| 작업 목록 | `build_index.py --check` | 커밋 직전 `OK` |

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-074-AC1 | 통과 | 실행 `실패 0`(멈춤 조건은 코드로 둠, 다시 실행해 확인하지 않음) |
| R-074-AC2 | 통과 | 이동 표시 행 |
| R-074-AC3 | 통과 | 딸린 데이터 행, 첨부 8 |
| R-074-AC4 | 통과 | README 절, 대장 |

## 남은 위험
- 화면에서 눈으로 본 것은 아니다(기능 자체는 64~70의 브라우저 단계로 확인됨). 사용자가 이 문서로 화면 시험을 한다.
- tester1이 등급 3이 되어 개발 DB에서 남의 위키 삭제 권한도 생겼다(등급 3·8·9). 시험 데이터 도구 외에는 tester1을 쓰지 않는다.
- 실행 전 DB 백업은 세션 임시 폴더에만 있다. 되돌리려면 R-053 README의 백업·복원 절차로 새로 백업한다.

## 배포
- 배포 환경이 없어 배포하지 않음.
