# 83. 문서 최신화와 운영 이미지 다시 만들기 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-084 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/83-docs-and-image-refresh.md` |
| 구현 | `03_build/10_test/83-docs-and-image-refresh.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7, 앱 287e0e6). **배포하지 않음**(레지스트리에도 올리지 않음, 사용자 결정 "로컬 빌드만") |
| 날짜 | 2026-12-10 |

## 회귀 범위
- 앱 코드는 바꾸지 않았다. 운영 이미지 빌드가 `mvn clean package`(자바·화면 단위 테스트 포함)를 돌린다.
- 운영 이미지 스모크(`prod/smoke.sh`), 개발자 위키 `PHASE=sync`, 브라우저로 새 보고서 확인.

## 결과
| AC | 확인 | 명령·방법 | 결과 |
|---|---|---|---|
| R-084-AC1 | 기준선 | `CLAUDE.md`·`04_verify/10_test/README.md` B4를 82의 실행 값과 비교 | 둘 다 자바 179·화면 165, 실패 0 |
| R-084-AC2 | 개발자 위키 | `bash sdd/99_toolchain/testdata/run.sh MODE=organized PHASE=sync` | 실패 0. 새 문서 1463·1464·1465(R-081·R-082는 s12, R-083은 s13 아래), 고친 문서 1388·1389·1375(리비전 2→3). 다시 돌리면 `새로 0건, 고친 문서 0건` |
| R-084-AC2 | 화면 | 브라우저(Playwright MCP, 진단용)로 새 보고서 3건과 단계 s12·s13 열기 | 문서마다 Mermaid 그림 1개, 오류 0. 단계·안내 하위 목록에 새 보고서 링크 |
| R-084-AC3 | 운영 이미지 | `bash docker/prod/build.sh` | `exit=0`(테스트가 실패하면 `package`가 실패한다). `[prod] ltis-tas-wiki:0.1.0-SNAPSHOT-287e0e6 449MB`, `latest`도 같은 ID `386cba5d6bcc` |
| R-084-AC3 | 스모크 | `SKIP_BUILD=1 bash sdd/99_toolchain/prod/smoke.sh` | 첫 실행 `합계 OK 20, !! 1`: `기대 13 1 prodadmin 실제 14 1 prodadmin`. R-077이 V14를 더한 뒤 스크립트 기대값이 V13에 머물러 있었다. 기대값을 마이그레이션 폴더의 마지막 V로 읽게 고친 뒤 다시 실행: `OK 기대 14 1 prodadmin 실제 14 1 prodadmin`, `ERROR 로그: 0`, `합계 OK 21, !! 0` |
| R-084-AC4 | 이미지 정리 | `docker image prune -f`, `docker image ls -f dangling=true -q \| wc -l` | `Total reclaimed space: 0B`, `dangling=0`. 이 PC에서 운영 이미지를 처음 만들어 덮어쓴 옛 이미지가 없었다. 남은 이미지: `ltis-tas-wiki`(2개 태그), `ltis-tas-wiki-dev-app`, `tomcat:9.0-jdk11-temurin`, `python:3-alpine`, `playwright:v1.49.1-jammy`, `maven:3.9.9-eclipse-temurin-11`, `mysql:5.7` |
| R-084-AC5 | 목록 | `build_index.py --check`, `build_codemap.py --check` | 커밋 전에 통과 |

## 남은 위험
- `build.sh`는 `mvn -q`로 돌아 테스트 건수 줄을 남기지 않는다. 테스트 통과는 exit 0으로만 확인했다(앱 코드는 82 뒤로 바뀌지 않았고, 82에서 B4 자바 179·화면 165 실패 0).
- `PHASE=sync`는 캡처·실행 계획을 쓰는 보고서나 새 단계를 더하지 못한다. 그때는 `reset.sh` 뒤 `PHASE=dev`로 전체를 다시 만든다.
