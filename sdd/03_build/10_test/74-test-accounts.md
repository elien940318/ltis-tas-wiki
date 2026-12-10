# 74. 권한이 다른 시험 계정 10개(시험 데이터 `MODE=accounts`) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-075 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/74-test-accounts.md` |
| 검증 기록 | `04_verify/10_test/74-test-accounts.md` |
| 작성일 | 2026-12-09 |
| 이후 변경 | 78-organized-test-data(R-079: 개발 DB의 `[시험] 권한 1~5` 공간을 지우고 `MODE=organized`가 같은 권한으로 다시 만듦. 계정·그룹은 유지) |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `sdd/99_toolchain/testdata/accounts.js`(새) | 가입(`POST /api/account/join`) → 승인 → 등급 → 그룹 2개(관리자 t02·t03) → 공간 5개(공간 2의 관리자 t02) → 공간마다 쓸 수 있는 사람이 위키 작성, 쓸 수 없는 사람 3건은 거절 확인 → t09 비밀번호 초기화 → 안내 문서 |
| `sdd/99_toolchain/testdata/make.js` | `MODE=accounts`. `Session`·비밀번호를 넘긴다 |
| `sdd/99_toolchain/testdata/README.md` | "권한이 다른 시험 계정" 절(계정·공간 표) |

- 계정·공간 표는 README와 같다. 안내 문서 `00 시험 계정과 권한 안내(먼저 읽기)`(공간 `[시험] 권한 1 전체 공개`)에 계정 × 공간 권한 표와 등급별 추가 권한(공간 만들기, 남의 위키 삭제·이동)을 적었다.
- 임시 비밀번호는 실행 출력에만 남기고 문서·저장소에는 적지 않는다(R-018).
