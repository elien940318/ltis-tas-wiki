# 서비스·데이터 계층 구조 (현재 기준)

최종 갱신: 2026-12-15 (R-091 `02_plan/03_architecture/88-layering-foundation.md`: 규칙·기반·대시보드 시범)

회사 표준 서비스 개발 구조(SVC·BIZ·DEM·DQM)에 익숙한 개발자가 이 서비스를 바로 유지보수하도록, Application Service Layer와 Data Access Layer를 그 구조로 맞춘다. 변경 비용을 줄이려고 **이름·호출 흐름·SQL 찾는 법만** 표준과 같게 하고, VO·패키지·API 주소는 지금 것을 쓴다(R-091 B안, 2026-12-15 사용자 결정). 다른 점은 아래 "표준과 다른 점"에 모두 적는다.

진행: 88에서 대시보드를 시범으로 옮겼다. 다른 기능은 89(데이터 계층)·90(서비스 계층)에서 옮긴다. 옮기기 전 코드는 "옛 구조"를 본다.

## 호출 흐름
```
[React 화면] ──/api/**──▶ 컨트롤러(api/*ApiController)
                            │  (주입: XxxSVC)
                            ▼
                         XxxSVC (인터페이스) ◀── XxxSVCImpl (@Service, @Transactional: 트랜잭션 경계)
                                                    │  (주입: XxxBIZ)
                                                    ▼
                                                 XxxBIZ (@Component: 업무 로직·검증·계산·권한 검사)
                                                    │  (주입: 테이블DEM, 업무DQM, 다른 BIZ, 공통 서비스)
                                                    ▼
                                    WeXxxDEM / XxxDQM (@Mapper 인터페이스)
                                                    │  namespace = 인터페이스 전체 이름, id = 메서드 이름
                                                    ▼
                                    src/main/resources/com/ltis/taswiki/sql/<인터페이스 이름>.xml ──▶ MySQL
```
예(대시보드): `DashboardApiController` → `DashboardSVC`·`DashboardSVCImpl` → `DashboardBIZ` → `DashboardDQM` → `sql/DashboardDQM.xml`.

## 구성 요소와 이름
| 구성 | 이름 | 형태 | 하는 일 |
|---|---|---|---|
| SVC | `<업무>SVC` | 인터페이스 | 컨트롤러가 부르는 서비스 명세. 요청 하나에 메서드 하나 |
| SVCImpl | `<업무>SVCImpl` | `@Service` 클래스, SVC 구현 | **트랜잭션 경계**(`@Transactional`, 조회만 하면 `readOnly = true`). 업무 흐름에 맞게 BIZ를 차례로 부르고 결과를 모은다. 로직은 두지 않는다 |
| BIZ | `<업무>BIZ` | `@Component` 클래스(인터페이스 없음) | 업무 로직·입력 검증·계산·권한 검사(R-043). DEM·DQM을 부른다. 다른 SVC나 BIZ에서 다시 쓸 수 있다 |
| DEM | `<테이블>DEM`(테이블 이름을 카멜 표기로: `WE_WIKI` → `WeWikiDEM`) | `@Mapper` 인터페이스 | **테이블 하나**의 등록·수정·삭제와 키 조회. 테이블마다 하나 |
| DQM | `<업무>DQM` | `@Mapper` 인터페이스 | **조회만**: 조인·목록·집계·검색. 업무마다 둔다 |
| Mapper XML | `<인터페이스 이름>.xml` | `src/main/resources/com/ltis/taswiki/sql/`, `mybatis-config.xml`의 `<mappers>`에 등록 | namespace는 인터페이스 전체 이름(`com.ltis.taswiki.web.main.dashboard.DashboardDQM`), 문장 id는 메서드 이름 |

- 메서드 이름: SVC·BIZ는 조회 `get…`, 바꾸는 일 `process…`·`save…`·`delete…` 등 하는 일을 쓴다. DEM은 `insert…`·`update…`·`delete…`·`select…`, DQM은 `list…`·`count…`·`select…`로 시작한다.
- 매퍼 메서드의 파라미터가 둘 이상이면 `@Param("이름")`을 단다. XML에서는 `#{이름}`으로 쓰고 `parameterType`은 적지 않는다.
- 결과는 지금처럼 `We*` 도메인·VO 또는 `LinkedHashMap`(컬럼마다 `AS 별칭`, CLAUDE.md의 HashMap 별칭 규칙)이다.
- 매퍼 인터페이스는 `applicationContext-jdbc.xml`의 `MapperScannerConfigurer`가 `@Mapper`만 골라 빈으로 만든다(기본 패키지 `com.ltis.taswiki`).
- 주입은 `@Autowired`(타입)로 하고 필드 이름은 클래스 이름의 첫 글자만 소문자로(`dashboardBIZ`, `dashboardDQM`).
- 파일 위치: 그 기능의 **지금 패키지**에 함께 둔다(예: `web/main/dashboard/`). 패키지를 표준 모양(`svc`·`biz`·`dao`)으로 옮기지 않는다.

## 의존 방향
| 부르는 쪽 | 부를 수 있는 것 | 부르면 안 되는 것 |
|---|---|---|
| 컨트롤러 | SVC | BIZ, DEM·DQM |
| SVCImpl | BIZ(여럿) | DEM·DQM(바로 부르지 않는다) |
| BIZ | DEM·DQM, 다른 BIZ, 공통 서비스(`SpacePermissionService`·`PasswordService` 등) | 컨트롤러, SVC(되부름) |

- 위 표와 이름 규칙은 단위 테스트 `LayeringRuleTest`(B4)가 검사한다: DEM·DQM은 `@Mapper` 인터페이스이고 같은 이름 XML이 등록돼 있으며 namespace·문장 id가 맞음, SVC는 인터페이스, SVCImpl은 같은 이름 SVC를 구현한 `@Service`, BIZ는 `@Component`, SVCImpl·컨트롤러에 DEM·DQM 필드 없음, 컨트롤러에 BIZ 필드 없음.

## 지금 규칙과의 관계 (바뀌지 않는 것)
- **회원 번호(R-022)**: SVC 메서드는 회원 번호를 요청 객체에 넣지 않고 **따로 인자로** 받는다. 컨트롤러가 `@LoginUser` 세션에서 꺼내 넘긴다.
- **권한(R-043)**: 지금처럼 업무 로직 안(새 구조에서는 BIZ)에서 `SpacePermissionService`로 검사하고, 여러 공간 목록 쿼리에는 `SpaceManage.viewableSpace`를 넣는다.
- **트랜잭션(R-040)**: 새 코드는 SVCImpl의 `@Transactional`만 쓴다. BIZ에는 붙이지 않는다. 옛 프로그램 방식(`tx.getTransaction()`) 코드는 옮길 때까지 R-040 규칙(`try/finally` + `rollbackIfActive`)대로 둔다.
- **예외**: 지금 예외를 그대로 쓴다. API는 `ApiException`(상태 코드·`code`), 화면 요청은 `sendError`(R-044).
- **API 주소**: 지금 REST 규칙(`05_api/api-conventions.md`) 그대로. 표준의 `/api/[서비스]/[오퍼레이션]`은 쓰지 않는다.

## 표준과 다른 점 (대응표)
| 표준 | 이 프로젝트 | 이유 |
|---|---|---|
| SVC 입출력은 SVO 하나 | 기본형·`Map`·API 전용 VO(`api/*Vo`, camelCase)를 그대로 받고 돌려준다. 회원 번호는 별도 인자 | VO를 새로 만드는 비용을 줄임(B안), R-022 |
| SVO(화면과 주고받는 VO) | `api/*Vo`(예: `WikiListItemVo`, `MeVo`) 또는 `Map` 응답 | 같음 |
| DEM용 DVO(테이블 한 행) | `web/domain/We*`(예: `WeWiki`, 필드는 컬럼 이름 snake_case) | 같음 |
| DQM용 DVO(조회 결과) | `web/vo/*Vo` 또는 `LinkedHashMap`(별칭 camelCase) | 같음 |
| 감사 컬럼 기반 클래스(등록자·등록일·수정자·수정일) | 없음. 테이블에 있는 등록·수정 컬럼(`WE_INS_USER`·`WE_INS_DATE`·`WE_UPD_USER`·`WE_UPD_DATE` 등, 테이블마다 다름)을 지금처럼 쿼리에 적는다 | 사용자 결정(2026-12-15) |
| `rowStatus`(C·U·D) 일괄 저장 | 없음. 등록·수정·삭제를 API마다 나눈다 | 사용자 결정 |
| SVCImpl·BIZ 공통 부모 클래스 | 없음 | 넣을 공통 기능이 없음 |
| `BusinessException` | `ApiException`(API), `sendError`(화면) | 지금 오류 응답 규칙(R-044) |
| API 주소 `/api/[서비스]/[오퍼레이션]`, 모두 POST | REST 주소, 조회는 GET(`api-conventions.md`) | 사용자 결정. 화면·보안 설정·검증 도구가 이 규칙을 쓴다 |
| 패키지 `<업무>/svc`·`svc/impl`·`biz`·`biz/dao`·`biz/dao/vo` | 기능 패키지 하나에 함께(`web/main/dashboard/`) | 옮기면 import·이력이 모두 흔들림 |
| JUnit 5 + Mockito | JUnit 4.13 + 손으로 만든 가짜 객체(`FakeDQM implements …`), 일부 Mockito 1.8 | 사용자 결정(필요할 때 따로) |
| Lombok `@Getter/@Setter`, `@Slf4j` | 쓰지 않는다(getter·setter 직접, slf4j `LoggerFactory`) | 새 VO를 만들지 않음 |

## 옛 구조 (옮기기 전, 89·90에서 바뀜)
- **DAO 클래스**: `*Dao`·`*DaoImpl`이 `AutowiredSqlSessionDaoSupport`를 상속하고 문자열 문장 이름(`"SpaceView.getSpace"`)으로 `getSqlSession()`을 부른다. SQL은 기능별 XML(`sql/SpaceView.xml` 등, namespace가 짧은 이름)이다. 89에서 DEM·DQM으로 바꾼다.
- **서비스**: `*Service`·`*ServiceImpl`에 트랜잭션과 로직이 함께 있다. 90에서 `BIZ`로 이름을 바꾸고 `SVC`·`SVCImpl`을 씌운다.
- **자체 ORM**: `framework/orm`·`web/common/service/EntityService`(어노테이션으로 테이블 CRUD를 만듦)는 그대로 둔다. 그 기능을 고칠 때 DEM으로 바꾼다. `WeWiki`의 `WE_WIKI_FORMAT`·`WE_DEL_*` 규칙(CLAUDE.md "마크다운 위키")은 이 ORM 때문이다.
