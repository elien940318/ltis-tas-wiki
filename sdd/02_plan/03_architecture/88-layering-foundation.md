# 88. 서비스·데이터 계층 표준 구조: 규칙·기반·대시보드 시범 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-15) |
| 상태 | 완료 (2026-12-15) |
| 선행 작업 | `39-dashboard-screen`(대시보드 서비스·DAO·쿼리) |
| 작성일 | 2026-12-15 |
| 구현 기록 | `03_build/03_architecture/88-layering-foundation.md` |
| 검증 기록 | `04_verify/03_architecture/88-layering-foundation.md` |
| 이후 변경 | 89-layering-data-mappers(`DashboardDQM.xml`의 조각 이름 `SpaceManage.viewableSpace` → `CommonSQL.viewableSpace`, 규칙 문서의 메서드 이름·DEM 위치·대응표 보강, `AutowiredSqlSessionDaoSupport`는 자체 ORM 때문에 지우지 않음), 90-layering-service-svc-biz(`LayeringRuleTest`에 서비스 규칙 2건, 규칙 문서에 공통 서비스·옛 서비스 대응표·트랜잭션 규칙) |

## 사용자 요구와 결정 (2026-12-15)
- 요구: 회사 표준 서비스 개발 구조(컨트롤러 → `SVC` 인터페이스·`SVCImpl` → `BIZ` → `DEM`·`DQM` 매퍼 인터페이스 → Mapper XML)에 익숙한 개발자가 이 서비스를 쉽게 유지보수하게 한다. 변경 비용은 최대한 줄인다.
- 결정: 대장 R-091 상세. 요약하면 접미사는 표준 그대로, DEM은 테이블 이름, 조회 전용 DQM은 업무 이름. API 주소 규칙·감사 컬럼 기반 클래스·`rowStatus`·JUnit 5 전환은 들여오지 않는다. 회원 번호(R-022)·권한 검사 위치(R-043)는 지금 규칙대로.
- 방식(B안): 이름·호출 흐름·SQL 찾는 법만 표준과 같게 하고 VO·패키지·API 주소·자체 ORM은 그대로 둔다. 다른 점은 대응표로 설명한다.

## 전체 순서 (R-091)
| 작업 | 내용 |
|---|---|
| **88 (이 작업)** | 규칙 문서·대응표, 매퍼 인터페이스 스캔 설정, 이름 규칙 검사 테스트, 응답 비교 도구, 대시보드를 표준 구조로(시범) |
| 89 | 데이터 계층: 남은 DAO 클래스를 DEM·DQM 인터페이스로, SQL XML을 문장 단위로 나누어 옮김. `AutowiredSqlSessionDaoSupport` 삭제 |
| 90 | 서비스 계층: 지금 서비스를 `BIZ`로 이름 바꾸고 위임만 하는 `SVC`·`SVCImpl`을 씌움, 컨트롤러는 SVC 주입 |
| 91 | 기능 지도·코드 목록·CLAUDE.md·runtime-architecture 정리, R-091 완료 |

## 조사 결과
- 서비스류 53개 파일, DAO류 42개 파일. DAO 메서드 188개 중 89개는 SQL을 그대로 넘기기만 하고, 나머지도 대부분 파라미터 Map을 만들어 넘긴다. 매퍼 인터페이스(`@Param`)로 기계적으로 바꿀 수 있다.
- SQL은 기능별 XML 19개(185문)이고 `mybatis-config.xml`의 `<mappers>`에 하나씩 등록한다. namespace는 짧은 이름(`Dashboard`)이고 문장 id에도 namespace를 붙여 쓴다(`Dashboard.wikis`).
- mybatis-spring 2.1.2, MyBatis 3.5.16. `mybatis-spring-boot-starter`는 없어서 매퍼 자동 스캔이 없다. `MapperScannerConfigurer`(`annotationClass` = `@Mapper`, `sqlSessionFactoryBeanName`)를 `applicationContext-jdbc.xml`에 둔다.
- 대시보드(39): `DashboardApiController` → `DashboardService`(구간 고르기·쪽 나눔·요약, `@Transactional(readOnly = true)`) → `DashboardDao`(문장 이름을 인자로 받는 범용 메서드 3개) → `Dashboard.xml`(조회 9문, 모두 조인·집계). 쓰기가 없어서 DEM 없이 DQM 하나가 된다. 테스트 `DashboardServiceTest`(5건)는 `FakeDao extends DashboardDao`.
- 같은 영역의 이전 작업: 39-dashboard-screen(대시보드를 만든 작업). 이 작업이 클래스 구성을 바꾸므로 39의 02_plan·03_build 헤더에 `이후 변경`을 단다.

## 범위
1. 규칙 문서 `01_planning/03_architecture/application-layering.md`(현재 기준): 계층·역할·이름 규칙·의존 방향·트랜잭션·권한·회원 번호·예외·VO 대응표·표준과 다른 점·옛 구조. `runtime-architecture.md` 머리 목록과 계층 설명에 연결.
2. 기반
   - `applicationContext-jdbc.xml`에 `MapperScannerConfigurer`(기본 패키지 `com.ltis.taswiki`, `@Mapper`만).
   - Mapper XML은 지금처럼 `src/main/resources/com/ltis/taswiki/sql/`에 두고 파일 이름을 인터페이스 이름과 같게(`DashboardDQM.xml`), namespace는 인터페이스 전체 이름, 문장 id는 메서드 이름. `mybatis-config.xml`의 `<mappers>`에 등록한다(한곳에서 SQL 파일을 찾게).
   - 이름 규칙 검사 테스트 `LayeringRuleTest`(JUnit 4, 새 의존성 없음): `*DEM`·`*DQM`은 `@Mapper` 인터페이스이고 그 XML이 있고 등록돼 있으며 namespace가 맞음, `*SVC`는 인터페이스, `*SVCImpl`은 같은 이름 SVC를 구현한 `@Service`, `*BIZ`는 `@Component` 클래스, SVCImpl·컨트롤러는 DEM·DQM을 바로 갖지 않음, 컨트롤러는 BIZ를 바로 갖지 않음.
   - 응답 비교 도구 `99_toolchain/layering/snapshot.sh`·`urls.txt`·README: 조회 API 응답(상태 코드 + 본문)을 저장해 바꾸기 전과 뒤를 `diff -r`로 비교. 89·90도 주소를 더해 쓴다.
3. 대시보드 시범
   - `DashboardDQM`(`@Mapper`, 조회 9개) + `DashboardDQM.xml`(SQL 본문은 그대로 옮김). `Dashboard.xml`·`DashboardDao` 삭제.
   - `DashboardBIZ`(`@Component`, 지금 `DashboardService`의 로직 그대로, 문장 이름 대신 DQM 메서드 호출).
   - `DashboardSVC` + `DashboardSVCImpl`(`@Service`, `@Transactional(readOnly = true)`, BIZ에 위임).
   - `DashboardApiController`는 `DashboardSVC`를 주입. 주소·응답 그대로.
   - 테스트 `DashboardServiceTest` → `DashboardBIZTest`(`FakeDQM implements DashboardDQM`), 5건 그대로.
4. 문서: 대장 R-091, `code-map.md` 대시보드 행, `code-index.md` 다시 만들기, `runtime-architecture.md`, 39 헤더 `이후 변경`, 작업 목록. CLAUDE.md에 계층 규칙 한 줄(새 코드는 표준 구조, 규칙 문서 경로).

## 범위 밖
- 다른 기능의 DAO·서비스(89·90), 자체 ORM(`framework/orm`, 그대로 두고 `[옛 구조]`로 설명), JUnit 5, VO 이름, 패키지 이동, API 주소.

## 완료 기준
- 대시보드가 컨트롤러 → `DashboardSVC` → `DashboardSVCImpl` → `DashboardBIZ` → `DashboardDQM` → `DashboardDQM.xml`로 돈다.
- 대시보드 조회 API 16건의 응답이 바꾸기 전과 같다(`snapshot.sh` 비교 `SAME`).
- B4: 자바 테스트 실패 0, 실행 수 = 179 + `LayeringRuleTest` 건수(대시보드 5건은 그대로). 화면 167건 그대로.
- B1·B2 통과(기동 중 매퍼 스캔 오류 없음), B3(옛 이름 `DashboardService`·`DashboardDao`·`Dashboard.xml` 참조 없음, `src/main`·`src/test`), 브라우저 `dashboard` 단계 FAIL 0.

## 회귀 범위
- B1·B2·B3·B4, F25(대시보드 화면: 브라우저 `dashboard` 단계), 새 F49(계층 전환 응답 비교, `snapshot.sh`). 쿼리 본문은 바꾸지 않으므로 권한 행렬(F16)은 응답 비교(관리자·회원 계정의 목록·수가 같음)로 대신한다.
- 배포하지 않는다.

## 실행 체크리스트
- [x] 바꾸기 전 응답 저장(`snapshot.sh`, 두 번 저장해 같은지 확인)
- [x] 규칙 문서·대응표
- [x] 매퍼 스캔 설정·이름 규칙 테스트
- [x] 대시보드 시범(DQM·BIZ·SVC·컨트롤러·테스트)
- [x] 검증(B1·B2·B3·B4·응답 비교·브라우저)
- [x] 문서(code-map·code-index·runtime-architecture·CLAUDE.md·39 헤더·대장)·작업 목록
- [x] 커밋·푸시(`ltis-tas-wiki` 브랜치)
