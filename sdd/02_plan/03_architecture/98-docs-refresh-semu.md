# 98. 문서·사용 방법 최신화 (R-093~R-097 반영) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-098 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-24) |
| 상태 | 완료 (2026-12-24) |
| 선행 작업 | `93`~`97`, 유지보수 문서 `72`(R-073) |
| 작성일 | 2026-12-24 |
| 구현 기록 | `03_build/03_architecture/98-docs-refresh-semu.md` |
| 검증 기록 | `04_verify/03_architecture/98-docs-refresh-semu.md` |

## 목표
- 사용자 요구: "현재까지 작업과정을 바탕으로 문서 및 사용방법을 최신화해줘."
- 지금 상태 문서(`01_planning`)와 README가 R-093~R-097(빈 이름 주입 정리, 사내 DB 테이블·컬럼, 메뉴별 위키 트리와 성능)을 담게 한다. 사용 방법(회원·관리자·운영)도 함께 적는다.

## 점검 결과 (고치기 전)
| 문서 | 어긋난 것 |
|---|---|
| `README.md` | 머리 숫자(요구사항 94건·테스트 366건), 비교표 화면 테스트 171건, 기능 목록에 R-093~R-097 없음 |
| `09_security/permission-matrix.md` | 메뉴별 위키 API 권한 없음 |
| `02_screen/admin-guide.md` | 메뉴별 위키 사용법·메뉴 데이터 넣는 법 없음 |
| `06_iac/operations.md` | 사내 DB의 메뉴를 옮기는 방법 없음 |
| `08_nonfunctional/known-issues.md` | 메뉴별 위키·사내 DB 테이블 제약 없음. 옛 구조 101·지울 후보 35(지금 67·25), 이미 없어진 옛 DAO 메서드 이름 |
| `03_architecture/runtime-architecture.md` | 대시보드 행에 메뉴별 위키 API·경로 없음. "DAO는 `AutowiredSqlSessionDaoSupport` 상속" 메모가 지금(자체 ORM만)과 다름 |
| `03_architecture/glossary.md` | SEMU 메뉴·메뉴별 위키 용어 없음 |
| `01_feature/requirements.md` | 최종 갱신 날짜, R-097 커밋 칸 |

## 방법
- 위 문서를 고친다. 끝난 작업 기록(02_plan·03_build·04_verify)과 코드는 고치지 않는다.
- 사내 주소·사내 메뉴 데이터는 넣지 않는다(예시는 지어낸 메뉴, 명령은 `<사내 DB 주소>` 같은 자리 표시).
- CRLF 파일(README·runtime-architecture)은 줄바꿈을 유지한다.

## 회귀 범위
- 문서만 바뀐다. 작업 목록·코드 목록 검사(`build_index.py --check`, `build_codemap.py --check`), README 링크·문서 경로 존재 확인, 줄바꿈 확인.
