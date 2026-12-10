# 83. 문서 최신화와 운영 이미지 다시 만들기 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-084 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-10) |
| 상태 | 완료 |
| 선행 작업 | `79-refactoring-history-wiki`(개발자 위키 단계·요구사항별 보고서), `51-production-image`(운영 이미지 빌드) |
| 작성일 | 2026-12-10 |
| 구현 기록 | `03_build/10_test/83-docs-and-image-refresh.md` |
| 검증 기록 | `04_verify/10_test/83-docs-and-image-refresh.md` |

## 사용자 요구·결정 (2026-12-10)
- "현재까지의 내용을 바탕으로 문서를 최신화하고, 도커 이미지도 최신화하여 올리고 사용하지 않는 이미지는 삭제해줘."
- 질문에 대한 답:
  - 이미지 올리기: **"로컬 빌드만"**(레지스트리 로그인 없음, tar.gz 저장도 하지 않음).
  - 지울 이미지: **"이번에 새로 만들며 생기는 옛 이미지만"**(이름이 떨어진 dangling 이미지. 도구 이미지 playwright·tomcat·maven·python은 남김).
  - 문서 범위: **"기준선 + 개발자 위키"**.

## 범위
- 기준선: `CLAUDE.md`, `sdd/04_verify/10_test/README.md` B4 판정(자바 179·화면 165, 82 기준).
- 개발자 위키
  - 원본: `testdata/devwiki/r081-*.md`·`r082-*.md`·`r083-*.md`(7개 항목 양식), 단계 보고서 s12(R-081·R-082)·s13(R-083)의 요구사항 줄·그림·표.
  - 도구: `organized.js`에 `PHASE=sync`(이미 있는 개발자 위키에서 제목이 없는 보고서만 그 단계 아래에 쓰고, 단계·안내 문서의 하위 목록을 지금 트리로 다시 채움. 단계 원문이 바뀌었으면 함께 반영. 캡처·실행 계획은 쓰지 않음). `run.sh MODE=organized PHASE=sync`. README.
  - 개발 DB: `PHASE=sync`로 반영(전체 다시 만들기 없이, 기존 문서 번호 유지).
- 운영 이미지: `bash docker/prod/build.sh`(WAR 빌드 + 테스트 + 이미지), `bash sdd/99_toolchain/prod/smoke.sh`로 확인. 끝나면 `docker image prune -f`(dangling만).

## 회귀 범위 (`10_test/regression_verification.md`)
- 앱 코드는 바꾸지 않는다. 운영 이미지 빌드가 `mvn package`(B4 포함)를 돌린다.
- 운영 이미지 스모크(`prod/smoke.sh`).
- 개발자 위키: `PHASE=sync` 실패 0, 보고서 수 72 → 75, 단계·안내 하위 목록에 새 보고서 링크, 화면에서 새 보고서 Mermaid 오류 0.

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-084-AC1 | 기준선 문서가 지금 B4 값(179·165)과 같다 | diff |
| R-084-AC2 | 개발자 위키에 R-081~R-083 보고서가 해당 단계 아래에 있고 단계·안내 목록에 링크가 있다. 기존 문서 번호는 그대로 | `PHASE=sync` 로그, API·화면 |
| R-084-AC3 | 운영 이미지 `ltis-tas-wiki:<버전>-<해시>`·`latest`가 새로 만들어지고 스모크가 통과한다 | `build.sh`, `smoke.sh` |
| R-084-AC4 | dangling 이미지 0, 도구 이미지는 남음 | `docker image ls` |
| R-084-AC5 | `--check` 2개 | `--check` |

## 실행 체크리스트
- [x] 대장 등록
- [x] 기준선 문서
- [x] 보고서 3건·단계 원문·`PHASE=sync`·README
- [x] 개발 DB 반영과 화면 확인
- [x] 운영 이미지 빌드·스모크·정리
- [x] 기록·커밋·푸시

## 현재 메모
- 스모크 첫 실행에서 Flyway 기대값(V13)이 낡아 있었다(R-077의 V14 뒤로 고치지 않음). 기대값을 마이그레이션 폴더의 마지막 V로 읽게 `prod/smoke.sh`를 고쳤다.
- 덮어쓴 옛 운영 이미지가 없어 `docker image prune -f`가 지운 것은 0건이다.
- 79의 결과(전체를 다시 만드는 `PHASE=dev`)는 그대로 두고 더하는 단계만 추가하므로 79 헤더에 `이후 변경`(83: `PHASE=sync`, 보고서 75건)을 단다.
