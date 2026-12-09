# 71. 코드 지도(기능 지도·자동 코드 목록·코드 안 설명 규칙) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-072 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/71-code-map.md` |
| 구현 | `03_build/03_architecture/71-code-map.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, `python:3-alpine`). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위
- B1·B4·B2. 주석과 `package-info.java`만 바꿔 기능 시나리오는 돌리지 않았다.
- 옛 문서 변환기는 렌더러 소스 4개만 골라 컴파일한다(`converter/pom.xml` includes). 그 4개 파일과 변환기는 바꾸지 않아 F20을 돌리지 않았다.
- DB를 쓰지 않았다(스키마·데이터 변경 없음).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| AC1 | `python -I sdd/99_toolchain/codemap/build_codemap.py --check` | `클래스 267, 매퍼 19, 화면 58, 문제 0`, `OK` |
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`) | `Tests run: 170, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  157 passed (157)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app`(컨테이너 안 Maven 빌드 뒤 기동, MyBatis가 매퍼 19개를 모두 읽음) | `Started TasWikiApplication in 15.408 seconds`(2026-12-09 13:15), `/actuator/health` UP |
| 확인 | `browser/run.sh loginlayout`(기동 뒤 화면) | `OK` 2, `FAIL` 0 |
| 줄바꿈 | 바꾼 파일마다 CRLF 줄 수 변화와 줄 수 변화가 같은지 | 다른 파일 없음(`FileService`는 바이트 단위로 다시 넣어 `+2 -0`) |

- 처음 목록에서 `App.tsx`의 설명이 코드 중간 주석("4xx(권한·로그인·값 오류)는…")으로 잡혔다. 맨 위에 설명 주석을 넣어 고쳤다.
- 문장 중간에서 줄바꿈된 Javadoc의 설명이 잘리던 것("…/user/connection과")은 첫 문단을 이어 붙여 첫 문장까지 쓰도록 고쳤다.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-072-AC1 | 통과 | `--check` `문제 0`·`OK` |
| R-072-AC2 | 통과 | `code-index.md` 요약(옛 구조 101, 지울 후보 35), 참조 조사(구현 기록의 판정 기준과 묶음) |
| R-072-AC3 | 통과 | `code-map.md`(계정 7, 목록 4, 공간 5, 위키 11, 관리자 3, 공통 10줄). 비밀번호 변경·즐겨찾기 경로는 코드로 다시 확인해 고쳤다 |
| R-072-AC4 | 통과 | B4, B1·B2 |

## 남은 위험
- 지울 후보 판정은 클래스 이름 검색이다. 리플렉션이나 문자열로만 부르는 경우는 잡지 못한다. 실제로 지울 때 따로 확인하고 B4·기동·시나리오를 돌린다.
- 설명은 사람이 쓴 것이라, 코드가 바뀌면 낡을 수 있다. `--check`는 빠진 것만 잡는다(내용이 맞는지는 검토 몫).
- 메서드 단위의 쓰지 않는 코드(예: `SpaceDao.getSpaceInfo`, `SpaceManage.getGroupParticipant`)는 목록에 나오지 않는다. 72의 알려진 제약 목록에 적는다.

## 배포
- 배포 환경이 없어 배포하지 않음.
