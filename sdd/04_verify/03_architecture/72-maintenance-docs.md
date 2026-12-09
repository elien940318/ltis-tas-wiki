# 72. 운영·유지보수 문서 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-073 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/72-maintenance-docs.md` |
| 구현 | `03_build/03_architecture/72-maintenance-docs.md` |
| 환경 | 로컬(Windows 11, Docker `python:3-alpine`, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위
- 문서만 바꿔 빌드·테스트·기능 시나리오는 돌리지 않았다(코드·DB·설정 변경 없음, 71에서 B4·기동을 마친 상태와 같다).
- 대신 문서의 경로와 사실을 확인했다.

## 결과
| 확인 | 방법 | 결과 |
|---|---|---|
| 경로 | 새 문서 8개 + `code-map.md`의 `` `…` `` 안 파일 경로를 `src`·`frontend/src`·`sdd`·`docker`·`converter`·루트에서 찾는 일회용 검사 | 없는 것 10건: 이 작업의 계획 문서(검사 때 아직 없었음) 8건, 이름 형식 예시 `NN-주제.md`, 외장 Tomcat 설정 `server.xml`(저장소 밖). 모두 의도한 것이다 |
| 데이터 사전 | 개발 DB `information_schema`의 테이블 31개·컬럼 주석, `V7`·`V8`·`V12` | 테이블 이름·컬럼 뜻·코드 값(보호 상태, 가입 상태, 메뉴 종류, 접근 레벨)이 주석과 같다. 기본그룹(1번, 필수)·기본공간(1번)을 DB로 확인 |
| 관리자 안내 | 관리자·공간 관리 화면의 라벨·제목·문구 추출, `App.tsx` 경로, `MenuManageService` | 버튼·항목 이름이 화면과 같다. 메뉴 삭제 조건과 화면 위치 표현을 고쳤다 |
| 권한 표 | `SpacePermissionService`, `WikiDeleteService.canDelete`, `WikiMoveService.canMove`, 보안 XML, `api-conventions.md` | 등급·공간 권한·기능별 조건이 코드와 같다(R-066~R-068 반영) |
| 설정 | `application.yml`, `docker/prod/.env.example`, `production-image.md` | 환경 변수 이름·기본값·prod 필수 여부가 같다 |
| 의존성 | `pom.xml` 속성·버전, `frontend/package.json` | 표의 버전이 같다 |
| 작업 목록 | `python sdd/99_toolchain/tasks/build_index.py --check` | 아래 커밋 직전 실행: `OK` |
| 코드 목록 | `python -I sdd/99_toolchain/codemap/build_codemap.py --check` | 아래 커밋 직전 실행: `OK` |

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-073-AC1 | 통과 | 문서 8개, 경로 검사, `runtime-architecture.md`·CLAUDE.md 안내 |
| R-073-AC2 | 통과 | 위 데이터 사전·관리자 안내·권한 표 대조 |
| R-073-AC3 | 통과 | `operations.md` 3~7장 |
| R-073-AC4 | 통과 | 작업 40~71 남은 위험 대조(구현 기록) |

## 남은 위험
- 운영 절차서는 실제 운영 환경에서 해 본 절차가 아니다(백업·복원 명령은 개발 환경 기준으로 정리). 첫 구축 때 직접 해 보고 고친다.
- 이 문서들은 사람이 갱신해야 한다. 기능·권한·스키마를 바꾸는 작업은 해당 문서도 고친다(CLAUDE.md 안내).

## 배포
- 배포 환경이 없어 배포하지 않음.
