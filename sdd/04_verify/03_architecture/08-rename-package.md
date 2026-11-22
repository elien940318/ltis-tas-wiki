# 08. 패키지 이름 변경 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-012 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/08-rename-package.md` |
| 날짜 | 2026-11-22 |
| 환경 | `07-maven`과 같음 (앱 이미지 `ltis-tas-wiki-dev-app`, MySQL 5.7) |
| 배포 | **배포하지 않음** (DEV/PROD 환경 없음) |

## 회귀 범위
B1~B4, S1, S3, F1~F5, D1.

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| B3 | 이전 이름 참조 | ✅ | `grep -rI "org\.gliderwiki\|org/gliderwiki" src docker pom.xml .vscode` 0건 |
| B3 | 줄바꿈 | ✅ | `git diff --cached -M --numstat`에서 바뀐 파일 모두 추가 줄 수 = 삭제 줄 수 (합계 1,383/1,383, 새 계획 문서 제외) |
| B1 | `mvn -q -DskipTests package` | ✅ | exit 0 |
| B4 | `mvn test` | ✅ 기준선과 같음 | `Tests run: 30, Failures: 2, Errors: 0, Skipped: 4` (기존 `CalculatorTest` 2건) |
| B2 | DB 연결 기동 | ✅ | Root·`rest`·`applicationContext` `initialization completed` 3줄, `SEVERE` 없음, `Mapped URL path [/dwr/**/*] onto handler 'dwrController'` |
| F1 | 로그인 | ✅ | 관리자·사용자 302 |
| S1, S3 | 레이아웃, 헤더 하위 메뉴 | ✅ | `/` 200, `we_menu_url` 5건 |
| F2 | 위키 등록·수정·조회 | ✅ | `SUCCESS`, `SUCCESS`, `/wiki/1` 200 (TLD 함수를 쓰는 화면) |
| F3 | DWR (annotation-scan이 새 패키지를 스캔) | ✅ | `/dwr/interface/WikiFunctionService.js` 생성, 새 위키(2번) 공감 `handleCallback("0","0",1)` |
| F3 | 즐겨찾기, 인맥 추가 | ✅ | `1`; 인맥은 `07-maven` 검증에서 이미 추가해서 `ALREADY`(중복 확인 쿼리가 정상 실행됨, `we_add_friend` 1행) |
| F4 | 공간 가입·초대, `/space` | ✅ | 이미 가입·초대된 상태라 `0`/`"FAIL"`(중복 확인 쿼리가 정상 실행됨, `we_space_join` 2행). `/space`에 `기본공간` |
| F5 | 내 정보 5개 화면, `/admin/index` | ✅ | 모두 200, 일반 사용자 `/admin/index` 403 |
| D1 | 매퍼·타입 별칭 | ✅ | 위 기능이 `com/ltis/taswiki/sql/*.xml`의 쿼리를 실행함. 기동 시 매퍼 파싱 오류 없음 |

## 남은 위험
- 공간 가입·초대와 인맥 추가의 "처음 저장" 경로는 이번 검증에서 다시 실행하지 않았다(`07-maven`에서 통과한 데이터가 남아 있어서). 이 경로는 Java 패키지 외에는 바뀐 것이 없고, 같은 매퍼의 조회 쿼리는 실행되었다.
- F6~F8, REST XML(`rest` 서블릿의 JAXB 클래스 목록이 바뀜), 실제 브라우저 화면은 확인하지 않았다. `rest` 서블릿은 정상 초기화되었다(JAXB 컨텍스트 생성 포함).
