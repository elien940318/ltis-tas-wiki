# 88. 서비스·데이터 계층 표준 구조: 규칙·기반·대시보드 시범 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `39-dashboard-screen` |
| 계획 | `02_plan/03_architecture/88-layering-foundation.md` |
| 검증 | `04_verify/03_architecture/88-layering-foundation.md` |
| 이후 변경 | 89-layering-data-mappers(`DashboardDQM.xml`의 조각 이름 `SpaceManage.viewableSpace` → `CommonSQL.viewableSpace`, 규칙 문서의 메서드 이름·DEM 위치·대응표 보강, `AutowiredSqlSessionDaoSupport`는 자체 ORM 때문에 지우지 않음), 90-layering-service-svc-biz(`LayeringRuleTest`에 서비스 규칙 2건, 규칙 문서에 공통 서비스·옛 서비스 대응표·트랜잭션 규칙) |
| 날짜 | 2026-12-15 |

## 결과 요약
- 서비스·데이터 계층 규칙 문서(`application-layering.md`)를 만들었다. 호출 흐름, 이름, 의존 방향, 지금 규칙과의 관계, 표준과 다른 점을 적은 대응표, 옛 구조를 담았다.
- `@Mapper` 인터페이스를 빈으로 만드는 스캔 설정을 넣었다.
- 이름 규칙·의존 방향은 단위 테스트 `LayeringRuleTest`(6건)가 검사한다.
- 대시보드를 시범으로 옮겼다: `DashboardApiController` → `DashboardSVC`·`DashboardSVCImpl` → `DashboardBIZ` → `DashboardDQM` → `DashboardDQM.xml`. 주소·응답·SQL 본문은 그대로다.
- 옮기기 전과 뒤의 조회 응답을 비교하는 도구 `99_toolchain/layering/snapshot.sh`를 만들었다(새 회귀 F49).

## 바꾼 것
| 대상 | 내용 |
|---|---|
| `applicationContext-jdbc.xml` | `MapperScannerConfigurer`(기본 패키지 `com.ltis.taswiki`, `annotationClass` = `org.apache.ibatis.annotations.Mapper`, `sqlSessionFactoryBeanName` = `sqlSessionFactory`). `@Mapper`가 붙은 인터페이스만 빈이 된다. 옛 DAO 클래스(`SqlSessionDaoSupport`)는 그대로 돈다 |
| `sql/Dashboard.xml` → `sql/DashboardDQM.xml`(`git mv`) | namespace `Dashboard` → `com.ltis.taswiki.web.main.dashboard.DashboardDQM`. 문장 id를 메서드 이름으로 바꿨다(`Dashboard.wikis` → `listWikis`, `spaces` → `listSpaces`, `notices` → `listNotices`, `updates` → `listUpdates`, `spaceCount` → `countSpaces`, `wikiCount` → `countWikis`, `topAgree`·`topFavorite`·`topPoint` → `listTop…`). `parameterType="java.util.HashMap"`은 지웠다(`@Param`). **SQL 본문은 그대로다** |
| `mybatis-config.xml` | `<mappers>`의 `Dashboard.xml` → `DashboardDQM.xml`. 이 파일은 CRLF라서 `sed -i` 뒤 `sed -b`로 줄바꿈을 되돌렸다(한 줄만 바뀜) |
| `DashboardDQM`(새) | `@Mapper` 인터페이스. 조회 9개(`listWikis(viewerIdx, order, offset, size)` 등, 파라미터마다 `@Param`) |
| `DashboardService` → `DashboardBIZ`(`git mv`) | `@Service("dashboardService")`·`@Transactional(readOnly = true)` → `@Component`. 로직(구간 고르기·쪽 나눔·0·1을 참·거짓으로·본문 요약)은 그대로다. 문장 이름을 들고 있던 `Section.statement`를 없애고 구간에 맞는 DQM 메서드를 고르는 `rows()`를 두었다. 메서드 이름 `summary`·`section` → `getSummary`·`getSection` |
| `DashboardDao` | 지웠다(DQM이 대신함) |
| `DashboardSVC`·`DashboardSVCImpl`(새) | SVC 인터페이스와 구현. SVCImpl이 `@Service`·`@Transactional(readOnly = true)`(트랜잭션 경계)이고 BIZ에 위임만 한다 |
| `DashboardApiController` | `@Resource(name = "dashboardService") DashboardService` → `@Autowired DashboardSVC dashboardSVC`. 주소·응답 그대로 |
| `package-info.java`(대시보드) | 설명을 표준 계층 시범으로 |
| 테스트 | `DashboardServiceTest` → `DashboardBIZTest`(`git mv`): `FakeDao extends DashboardDao` → `FakeDQM implements DashboardDQM`(부른 메서드 이름을 기록), 확인 값 `"Dashboard.wikis"` → `"listWikis"` 등. 5건 그대로. 새 `LayeringRuleTest`(아래) |
| `build_codemap.py` | 이름이 `SVCImpl`·`SVC`·`BIZ`·`DEM`·`DQM`으로 끝나면 그 접미사를 종류로 쓴다(코드 목록에서 `부품`·`인터페이스` 대신 `BIZ`·`DQM` 등) |

### `LayeringRuleTest` (JUnit 4, 새 의존성 없음)
Spring의 `PathMatchingResourcePatternResolver`로 앱 클래스(`test-classes` 제외)를 모아 이름 접미사로 검사한다.
1. 시범이 있다: SVC·BIZ·DQM이 하나 이상(검사가 아무것도 안 보고 통과하는 것을 막음).
2. 이름이 DEM·DQM이면 `@Mapper` 인터페이스이고, `@Mapper` 인터페이스면 이름이 DEM·DQM이다.
3. 매퍼마다 `sql/<이름>.xml`이 있고 namespace가 인터페이스 전체 이름이며, `mybatis-config.xml`에 등록돼 있고, 메서드마다 같은 id의 문장이 있다.
4. SVC는 인터페이스이고 `…SVCImpl`이 있다. SVCImpl은 `@Service` 클래스이고 같은 패키지의 SVC를 구현한다.
5. BIZ는 `@Component` 클래스다.
6. SVCImpl은 DEM·DQM 필드를 갖지 않는다. 컨트롤러(`@Controller`·`@RestController`)는 BIZ·DEM·DQM 필드를 갖지 않는다.

## 문서
- 새 문서: `01_planning/03_architecture/application-layering.md`, `99_toolchain/layering/README.md`·`snapshot.sh`·`urls.txt`.
- 고친 문서
  - `runtime-architecture.md`: 머리에 규칙 문서 연결, 대시보드 경로.
  - `code-map.md`: 대시보드 행, 표기 설명.
  - `code-index.md`: 다시 만듦.
  - `regression_verification.md`: 새 F49.
  - `04_verify/10_test/README.md`: B4 기준선 185, `node_modules` 가리기 안내.
  - CLAUDE.md: 계층 규칙 한 줄, 테스트 기준선.
  - 대장: R-091 등록·진행.
  - 39의 02_plan·03_build 헤더: `이후 변경`.

## 겪은 문제
- **`sed -i`가 CRLF 파일의 줄바꿈을 LF로 바꿨다**(`mybatis-config.xml`, 파일 전체가 diff에 잡힘). Git Bash의 `grep -c $'\r$'`는 CR을 세지 못해 처음에 LF 파일로 잘못 봤다. 줄바꿈은 `tr -cd '\r' < 파일 | wc -c`로 세고, CRLF 파일은 Edit 도구로 고치거나 `sed -b`로 되돌린다.
- **B4가 화면 파일 복사(`copy-frontend`)에서 40분 넘게 멈춘 것처럼 보였다.** PC에 `frontend/node_modules`(화면 개발 서버용)가 있으면 Maven이 제외 설정과 상관없이 그 폴더를 훑는다(스레드 덤프: `DirectoryScanner.scandir` 7단계). 컨테이너 안에서만 빈 볼륨으로 가리니(`-v /src/frontend/node_modules`) 3분 38초에 끝났다. 검증 README와 CLAUDE.md에 적었다.
- 브라우저 `dashboard` 단계를 지금 개발 DB(정리된 시험 데이터, R-079)에서 돌리면, 이전 시험에서 남은 같은 이름(`r039 공지`, 같은 이름의 비공개 공간)과 부딪혀 FAIL 3건이 나왔다(계층 변경과 무관). README대로 시드 DB에서 다시 돌렸다(검증 기록).
