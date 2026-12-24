# 98. 문서·사용 방법 최신화 (R-093~R-097 반영) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-098 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `93`~`97`, `72` |
| 계획 | `02_plan/03_architecture/98-docs-refresh-semu.md` |
| 검증 | `04_verify/03_architecture/98-docs-refresh-semu.md` |
| 날짜 | 2026-12-24 |

## 바꾼 문서
| 문서 | 내용 |
|---|---|
| `README.md` | 머리 숫자: 파일 1,800여 개, 요구사항 96건(완료 89), 테스트 368건(자바 195·화면 173). 기능 목록: `@Autowired` 정리(R-093), 사내 DB 테이블·컬럼(R-094·R-095), 메뉴별 위키 트리(R-096·R-097). 실행하기: 메뉴별 위키 쓰는 법 한 줄, 단위 테스트의 `node_modules` 가리기. 작업 기록 97건, 운영 문서에 관리자 안내 |
| `02_screen/admin-guide.md` | 9장 "대시보드 메뉴별 위키": 쓰는 법(찾기·툴팁·더블클릭·연결 저장·지우기·상자 접기, 권한), 메뉴 데이터 넣기(컬럼 뜻, 예시 SQL, 숨기기·지우기, 위키 번호는 DB마다 다름), 자주 받는 문의 3개 |
| `09_security/permission-matrix.md` | "대시보드 메뉴별 위키" 표(보기·연결·메뉴 만들기), 정책상 빈틈에 연결 이력 없음 |
| `06_iac/operations.md` | 8장 "메뉴별 위키 메뉴 데이터 옮기기"(사내 DB에서 `mysqldump --no-create-info --replace`, 연결은 같은 DB일 때만). 정기 점검은 9장으로 |
| `08_nonfunctional/known-issues.md` | 기능 제약 3(메뉴 관리 화면 없음, 연결 이력 없음, 처음 펼침), 운영·데이터 3(응답 크기·압축, 연결 테이블 키·인덱스 없음, 쓰지 않는 사내 DB 테이블·컬럼). 코드 정리 거리: 지울 후보 25, 옛 구조 67(표준 구조에 맞춤), 쓰지 않는 메서드 행에서 없어진 옛 DAO 이름 정리 |
| `03_architecture/runtime-architecture.md` | 대시보드 행에 메뉴별 위키와 API, 메뉴별 위키 경로 한 줄, "DAO" 메모에 지금 상태(자체 ORM `EntityDaoImpl`만, 업무 SQL은 매퍼) |
| `03_architecture/glossary.md` | SEMU 메뉴, 메뉴별 위키(헤더 메뉴와 다름) |
| `01_feature/requirements.md` | R-098 등록·완료, R-097 커밋 칸 `7f0a7f8`, 최종 갱신 2026-12-24 |

## 메모
- 하위 메뉴의 상위가 숨김이거나 없으면 맨 위로 올라온다는 안내는 `SemuMenuTree.buildMenuTree`(부모가 목록에 없으면 맨 위)를 보고 적었다.
- 메뉴 ID 글자 제한(영문·숫자·`_`·`-` 20자)은 연결 저장 API(`SemuMenuBIZ`)의 조건이다. 테이블은 20자 문자열이면 받는다.
