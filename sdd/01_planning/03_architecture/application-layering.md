# 서비스·데이터 계층 구조 (현재 기준)

최종 갱신: 2026-12-24 (R-093 남은 빈 이름 주입 정리 `02_plan/03_architecture/93-autowired-cleanup.md`. R-092 패키지 배치 `02_plan/03_architecture/92-layering-packages.md`. R-091 완료 `02_plan/03_architecture/91-layering-cleanup.md`: 남은 정리. `90-layering-service-svc-biz.md`: 업무 서비스를 SVC·SVCImpl·BIZ로. `89-layering-data-mappers.md`: 데이터 계층을 모두 DEM·DQM으로. 처음 `88-layering-foundation.md`: 규칙·기반·대시보드 시범)

회사 표준 서비스 개발 구조(SVC·BIZ·DEM·DQM)에 익숙한 개발자가 이 서비스를 바로 유지보수하도록, Application Service Layer와 Data Access Layer를 그 구조로 맞춘다. 변경 비용을 줄이려고 **이름·호출 흐름·SQL 찾는 법만** 표준과 같게 하고, VO·패키지·API 주소는 지금 것을 쓴다(R-091 B안, 2026-12-15 사용자 결정). 다른 점은 아래 "표준과 다른 점"에 모두 적는다.

브랜치: 이 구조는 `ltis-tas-wiki` 브랜치에만 있다. `community`에는 병합하지 않고 따로 유지한다(2026-12-16 사용자 결정).

진행: 88에서 대시보드를 시범으로 옮겼고, 89에서 데이터 계층(옛 DAO)을 모두 DEM·DQM으로(아래 "옛 DAO → 매퍼 대응표"), 90에서 업무 서비스 28개를 BIZ로 바꾸고 컨트롤러가 부르는 23개에 SVC·SVCImpl을 씌웠다("옛 서비스 → 새 이름 대응표"). 남은 `*Service`는 표준 구조 밖의 공통 서비스뿐이다("공통 서비스"). 91에서 쓰지 않는 클래스(`AdminMainService`·`FileService`·`ApacheFileUtilService`, VO 3개)와 MyBatis 별칭 9개를 지우고 R-091을 끝냈다. 설정과 매퍼 XML이 읽히는지는 `MybatisConfigTest`(B4)가 본다(별칭은 대소문자를 가리지 않는다). 옮기기 전 코드는 "옛 구조"를 본다. 92(R-092)에서 기능 패키지마다 `svc`·`svc/impl`·`biz`·`biz/dao`·`biz/dao/vo` 폴더를 두고 파일을 옮겼다(아래 "패키지 배치").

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
                                    src/main/resources/<인터페이스와 같은 경로>/<인터페이스 이름>.xml ──▶ MySQL
```
예(대시보드): `DashboardApiController` → `DashboardSVC`·`DashboardSVCImpl` → `DashboardBIZ` → `DashboardDQM` → `web/main/dashboard/biz/dao/DashboardDQM.xml`(resources).
예(위키 삭제, BIZ가 다른 BIZ를 부름): `WikiApiController` → `WikiDeleteSVC`·`WikiDeleteSVCImpl`(트랜잭션) → `WikiDeleteBIZ` → `AdminWikiBIZ`·`AdminKeywordBIZ` → `WeWikiDEM`·`WeWikiTagDEM`.

- SVC는 컨트롤러가 부르는 메서드만 갖는다. 다른 BIZ만 부르는 업무(`AdminKeywordBIZ`·`AdminSpaceBIZ`·`AdminWikiBIZ`·`MainBIZ`·`UserProfileBIZ`)는 SVC 없이 BIZ만 있다.
- Spring Security가 부르는 클래스(`MetanetUserDetailService`·`UserIdPasswordAuthenticationService`)도 컨트롤러처럼 SVC(`LoginSVC`)를 부른다.

## 구성 요소와 이름
| 구성 | 이름 | 형태 | 하는 일 |
|---|---|---|---|
| SVC | `<업무>SVC` | 인터페이스 | 컨트롤러가 부르는 서비스 명세. 요청 하나에 메서드 하나 |
| SVCImpl | `<업무>SVCImpl` | `@Service` 클래스, SVC 구현 | **트랜잭션 경계**(`@Transactional`, 조회만 하면 `readOnly = true`). 업무 흐름에 맞게 BIZ를 차례로 부르고 결과를 모은다. 로직은 두지 않는다 |
| BIZ | `<업무>BIZ` | `@Component` 클래스(인터페이스 없음) | 업무 로직·입력 검증·계산·권한 검사(R-043). DEM·DQM을 부른다. 다른 SVC나 BIZ에서 다시 쓸 수 있다 |
| DEM | `<테이블>DEM`(테이블 이름을 카멜 표기로: `WE_WIKI` → `WeWikiDEM`) | `@Mapper` 인터페이스 | **테이블 하나**의 등록·수정·삭제와 키 조회. 테이블마다 하나 |
| DQM | `<업무>DQM` | `@Mapper` 인터페이스 | **조회만**: 조인·목록·집계·검색. 업무마다 둔다 |
| Mapper XML | `<인터페이스 이름>.xml` | 인터페이스 옆(resources의 같은 패키지 경로, 92), `mybatis-config.xml`의 `<mappers>`에 등록 | namespace는 인터페이스 전체 이름(`com.ltis.taswiki.web.main.dashboard.biz.dao.DashboardDQM`), 문장 id는 메서드 이름 |

- 메서드 이름: SVC·BIZ는 조회 `get…`, 바꾸는 일 `process…`·`save…`·`delete…` 등 하는 일을 쓴다. 새로 만드는 DEM 메서드는 `insert…`·`update…`·`delete…`·`select…`, DQM은 `list…`·`count…`·`select…`로 시작한다. **89에서 옮긴 메서드는 옛 DAO 메서드 이름을 그대로 쓴다**(`SpaceViewDQM.spaces`, `WeSpaceUserDEM.insertUsers` 등. 부르는 코드를 덜 바꾸려고). 한 DEM에서 이름이 겹친 것만 바꿨다(`WikiMove.shiftOrders` → `WeWikiDEM.shiftOrdersBy`).
- 매퍼 메서드의 파라미터가 둘 이상이면 `@Param("이름")`을 단다. XML에서는 `#{이름}`으로 쓰고 `parameterType`은 적지 않는다. 생성 키를 받는 insert(`useGeneratedKeys`)와 서비스가 원래 Map으로 넘기던 문장은 `Map<String, Object>` 하나를 받는다(insert 뒤 `map.get("groupIdx")`처럼 키를 꺼낸다).
- 여러 매퍼가 쓰는 SQL 조각은 `web/common/biz/dao/CommonSQL.xml`(resources, namespace `CommonSQL`, 인터페이스 없음)에 두고 `<include refid="CommonSQL.viewableSpace">`로 부른다. 한 매퍼만 쓰는 조각은 그 XML 안에 둔다(`SpaceViewDQM.xml`의 `granted` 등).
- 결과는 지금처럼 `We*` 도메인·VO 또는 `LinkedHashMap`(컬럼마다 `AS 별칭`, CLAUDE.md의 HashMap 별칭 규칙)이다.
- 매퍼 인터페이스는 `applicationContext-jdbc.xml`의 `MapperScannerConfigurer`가 `@Mapper`만 골라 빈으로 만든다(기본 패키지 `com.ltis.taswiki`).
- 주입은 `@Autowired`(타입)로 하고 필드 이름은 클래스 이름의 첫 글자만 소문자로(`dashboardBIZ`, `dashboardDQM`).
- 파일 위치: 아래 "패키지 배치"(92). 88~91에서는 기능 패키지 하나에 함께 두었다.

## 패키지 배치 (R-092, 92)
기능 패키지마다 계층 폴더를 둔다. 폴더 이름은 소문자(자바 관례, Windows는 폴더 대소문자를 가리지 않음)이고 클래스 이름은 그대로다. `LayeringRuleTest`(`계층마다_정한_폴더에_있다`)가 검사한다.
```
<기능 패키지>/                 예: web/space/view/
├─ svc/                        XxxSVC        (SpaceViewSVC)
│  └─ impl/                    XxxSVCImpl    (SpaceViewSVCImpl)
└─ biz/                        XxxBIZ        (SpaceViewBIZ)
   └─ dao/                     XxxDQM        (SpaceViewDQM, + resources 같은 경로의 SpaceViewDQM.xml)
      └─ vo/                   이 기능만 쓰는 VO (WikiTree)
```
- 여러 기능이 함께 쓰는 것은 공통 패키지 `web/common/biz/dao`(테이블 매퍼 DEM 27개, `CommonSQL.xml`)와 `web/common/biz/dao/vo`(자체 ORM 엔티티 `We*`·업무 열거형·`MemberSessionVo` 등, 옛 `web/domain`·`web/vo`).
- 옛 `service`·`dao` 하위 폴더를 쓰던 기능은 부모 기능 패키지로 합쳤다: `web/login`(옛 `service`·`dao`), `web/main`(옛 `service`·`dao`, 방문 수 `VisitCounter`는 `web/main/biz`), `web/user`(옛 `service`·`dao`), `web/space`(옛 `dao`의 `SpaceDQM`만), `admin`(옛 `service`의 BIZ 3개), `web/wiki/common`(옛 `service`), `web/wiki/parser`(옛 `service`).
- 계층 폴더 밖에 두는 것: 컨트롤러(`api`·`api/admin` 등), API 응답 VO(`api/*Vo`, 컨트롤러 계층의 응답 객체), 공통 서비스(`web/login/service/PasswordService`, `web/space/service/SpacePermissionService`, `web/wiki/common/service/RestrictIpService` 등), 자체 ORM(`web/common/dao`·`web/common/service`), 옛 문서 변환기가 경로로 컴파일하는 마크다운 렌더러 4개(`web/wiki/markdown/MarkdownRenderer` 등).
- 같은 기능의 SVC·SVCImpl·BIZ는 `svc`·`svc/impl`·`biz`로 패키지가 갈려서 패키지 전용(package-private) 멤버를 서로 쓰지 못한다. BIZ의 패키지 전용 메서드를 시험하는 테스트는 BIZ와 같은 패키지(`…/biz`)에 둔다.

## 의존 방향
| 부르는 쪽 | 부를 수 있는 것 | 부르면 안 되는 것 |
|---|---|---|
| 컨트롤러 | SVC | BIZ, DEM·DQM |
| SVCImpl | BIZ(여럿) | DEM·DQM(바로 부르지 않는다) |
| BIZ | DEM·DQM, 다른 BIZ, 공통 서비스(`SpacePermissionService`·`PasswordService` 등) | 컨트롤러, SVC(되부름) |

- 컨트롤러는 BIZ의 **static** 상수·판단 함수·결과 타입은 쓴다(`MarkdownTemplateBIZ.canEdit`, `MarkdownFileBIZ.cleanSaveNames`·`StoredFile`, `MarkdownWikiBIZ.FORMAT_MARKDOWN`, `WikiDeleteBIZ.canDelete`, `SpaceViewBIZ.JoinInfo`). 상태가 없는 코드라 주입하지 않으므로 의존 방향 규칙에 걸리지 않는다. SVC 시그니처의 결과 타입도 BIZ의 중첩 클래스를 그대로 쓴다(`WikiListBIZ.SearchResult`).

- 위 표와 이름 규칙은 단위 테스트 `LayeringRuleTest`(B4)가 검사한다: DEM·DQM은 `@Mapper` 인터페이스이고 같은 이름 XML이 등록돼 있으며 namespace·문장 id가 맞음, `sql/`의 XML은 매퍼 이름이거나 `CommonSQL.xml`(89), SVC는 인터페이스, SVCImpl은 같은 이름 SVC를 구현한 `@Service`, BIZ는 `@Component`, SVCImpl·컨트롤러에 DEM·DQM 필드 없음, 컨트롤러에 BIZ 필드 없음. 90부터: `@Service`는 SVCImpl과 공통 서비스 목록뿐, SVCImpl의 필드는 BIZ뿐, BIZ에 SVC 필드 없음.

## 지금 규칙과의 관계 (바뀌지 않는 것)
- **회원 번호(R-022)**: SVC 메서드는 회원 번호를 요청 객체에 넣지 않고 **따로 인자로** 받는다. 컨트롤러가 `@LoginUser` 세션에서 꺼내 넘긴다.
- **권한(R-043)**: 지금처럼 업무 로직 안(새 구조에서는 BIZ)에서 `SpacePermissionService`로 검사하고, 여러 공간 목록 쿼리에는 `CommonSQL.viewableSpace`를 넣는다.
- **트랜잭션(R-040)**: SVCImpl의 `@Transactional`만 쓴다. BIZ에는 붙이지 않는다(BIZ끼리 부르면 같은 트랜잭션). SVCImpl 클래스에 `@Transactional(rollbackFor = Throwable.class)`, 조회만 하는 메서드에 `@Transactional(readOnly = true)`(모두 조회면 클래스에 `readOnly = true`). 프로그램 방식(`tx.getTransaction()`) 코드는 90에서 모두 선언 방식으로 바꿨다. 예외 대신 실패 결과를 돌려주며 롤백해야 하면 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`(`AdminWikiBIZ.entityDeleteWiki`).
- **예외**: 지금 예외를 그대로 쓴다. API는 `ApiException`(상태 코드·`code`), 화면 요청은 `sendError`(R-044).
- **API 주소**: 지금 REST 규칙(`05_api/api-conventions.md`) 그대로. 표준의 `/api/[서비스]/[오퍼레이션]`은 쓰지 않는다.

## 표준과 다른 점 (대응표)
| 표준 | 이 프로젝트 | 이유 |
|---|---|---|
| SVC 입출력은 SVO 하나 | 기본형·`Map`·API 전용 VO(`api/*Vo`, camelCase)를 그대로 받고 돌려준다. 회원 번호는 별도 인자 | VO를 새로 만드는 비용을 줄임(B안), R-022 |
| SVO(화면과 주고받는 VO) | `api/*Vo`(예: `WikiListItemVo`, `MeVo`) 또는 `Map` 응답 | 같음 |
| DEM용 DVO(테이블 한 행) | `web/common/biz/dao/vo/We*`(예: `WeWiki`, 필드는 컬럼 이름 snake_case. 92 전 `web/domain`) | 같음 |
| DQM용 DVO(조회 결과) | 기능의 `biz/dao/vo` 또는 공통 `web/common/biz/dao/vo`의 `*Vo`, 또는 `LinkedHashMap`(별칭 camelCase) | 같음 |
| 감사 컬럼 기반 클래스(등록자·등록일·수정자·수정일) | 없음. 테이블에 있는 등록·수정 컬럼(`WE_INS_USER`·`WE_INS_DATE`·`WE_UPD_USER`·`WE_UPD_DATE` 등, 테이블마다 다름)을 지금처럼 쿼리에 적는다 | 사용자 결정(2026-12-15) |
| `rowStatus`(C·U·D) 일괄 저장 | 없음. 등록·수정·삭제를 API마다 나눈다 | 사용자 결정 |
| SVCImpl·BIZ 공통 부모 클래스 | 없음 | 넣을 공통 기능이 없음 |
| `BusinessException` | `ApiException`(API), `sendError`(화면) | 지금 오류 응답 규칙(R-044) |
| API 주소 `/api/[서비스]/[오퍼레이션]`, 모두 POST | REST 주소, 조회는 GET(`api-conventions.md`) | 사용자 결정. 화면·보안 설정·검증 도구가 이 규칙을 쓴다 |
| 패키지 `<업무>/svc`·`svc/impl`·`biz`·`biz/dao`·`biz/dao/vo` | 같음(92, R-092). 여러 기능이 쓰는 DEM·엔티티·VO는 공통 `web/common/biz/dao`(`/vo`) | 처음(88~91)에는 기능 패키지 하나에 함께 두었으나 사용자 요구로 옮김(2026-12-16) |
| JUnit 5 + Mockito | JUnit 4.13 + 손으로 만든 가짜 객체(`FakeDQM implements …`), 일부 Mockito 1.8 | 사용자 결정(필요할 때 따로) |
| Lombok `@Getter/@Setter`, `@Slf4j` | 쓰지 않는다(getter·setter 직접, slf4j `LoggerFactory`) | 새 VO를 만들지 않음 |

## 옛 DAO → 매퍼 대응표 (89)
옛 DAO의 조회문은 같은 이름의 DQM으로, 등록·수정·삭제문은 대상 테이블의 DEM으로 갔다. 옛 XML(namespace가 짧은 이름)에서 문장을 찾던 사람은 아래 표로 새 XML을 찾는다. DAO 안에 있던 로직(여러 문장 묶음·Map 만들기·변환)은 부르던 서비스로 옮겼다.

| 옛 XML(namespace) · DAO | 새 매퍼 |
|---|---|
| `Account` · `AccountDao` | `AccountDQM` |
| `AdminContent` · `AdminContentDao` | `AdminContentDQM` |
| `AdminManage` · `AdminSpaceDao`·`AdminWikiDao`·`AdminKeywordDao` | `WeSpaceDEM`, `WeWikiDEM`, `WeWikiTagDEM` |
| `AdminMember` · `AdminMemberDao` | `AdminMemberDQM`, `WeUserDEM`, `WeProfileDEM`, `WeGroupInfoDEM`, `WeGroupUserDEM` |
| `AdminSystem` · `AdminSystemDao`·`MenuDao` | `AdminSystemDQM`, `WeMenuDEM`, `WeAccessDEM` |
| `CommonManage` · `CommonDao` | `WeFavoriteDEM`, `WeAddFriendDEM`, `WeProfileDEM` |
| `MainManage` · `MainDao` | `MainDQM` |
| `MarkdownWiki` · `MarkdownWikiDao` | `MarkdownWikiDQM`, `WeWikiDEM`, `WeWikiFileDEM`, `WeFileDEM`, `WeTemplateDEM` |
| `MemberManage` · `LoginDao`·`UserFavorDao`·`UserProfileDao` | `LoginDQM`, `UserFavorDQM`, `WeUserDEM`, `WeProfileDEM` |
| `MyInfo` · `MyInfoDao` | `MyInfoDQM`, `WeUserDEM`, `WeProfileDEM`, `WeAddFriendDEM` |
| `SpaceBoard` · `SpaceBoardDao` | `SpaceBoardDQM`, `WeBbsDEM`, `WeBbsCommentDEM` |
| `SpaceManage` · `SpaceDao` | `SpaceDQM`, 조각 `viewableSpace` → `CommonSQL.viewableSpace` |
| `SpaceSettings` · `SpaceSettingsDao` | `SpaceSettingsDQM`, `WeSpaceDEM`, `WeSpaceGroupDEM`, `WeSpaceUserDEM`, `WeSpaceImageDEM`, `WeSpaceJoinDEM` |
| `SpaceView` · `SpaceViewDao` | `SpaceViewDQM` |
| `WikiDelete` · `WikiDeleteDao` | `WikiDeleteDQM` |
| `WikiList` · `WikiListDao` | `WikiListDQM` |
| `WikiManage` · `WikiDao`·`WikiFunctionDao` | `WeWikiBakDEM`, `WeWikiTagDEM`, `WeWikiFileDEM`, `WeWikiLinkDEM`, `WeWikiNoteDEM`, `WeWikiSummaryDEM`, `WeWikiLogDEM`, `WeWikiAgreeDEM` |
| `WikiMove` · `WikiMoveDao` | `WikiMoveDQM`, `WeWikiDEM`, `WeFavoriteDEM`, `WeAlarmInfoDEM` |

부르는 곳이 없던 것은 옮기지 않고 지웠다: 태그 서비스 체인(`TagService`·`TagDao`), `UserActionDao`, `MainService.getMyActionList`, `CommonService.getWikiSearchList`, `SpaceDao.getSpaceInfo` 등과 `SpaceInfoVo`·`WikiTagVo`, XML에만 있던 문장(목록은 `02_plan/03_architecture/89-layering-data-mappers.md`).

## 공통 서비스 (표준 구조 밖, 90)
BIZ가 부르는 공통 기능이거나 프레임워크가 부르는 클래스라서 `*Service` 이름을 그대로 둔다. 새 업무 서비스는 이 목록에 넣지 않고 SVC·SVCImpl·BIZ로 만든다(`LayeringRuleTest`가 `@Service` 클래스를 이 목록과 SVCImpl로 제한한다).

| 클래스 | 하는 일 |
|---|---|
| `SpacePermissionService` | 공간 권한 검사(R-043). 컨트롤러와 BIZ가 부른다 |
| `PasswordService` | 비밀번호 만들기·비교, 아이디 정규화(R-018) |
| `EntityService`·`EntityServiceImpl` | 자체 ORM(`[옛 구조]`) |
| `UserIdPasswordAuthenticationService`·`MetanetUserDetailService` | Spring Security 로그인·회원 정보(보안 XML의 빈). `LoginSVC`를 부른다 |
| `RestrictIpService` | IP 차단 목록(보안 XML의 빈, `IPRestrictFilter`) |
| `InitialAdminCreator` | 첫 기동 때 관리자 계정 만들기 |

## 옛 서비스 → 새 이름 대응표 (90)
클래스 이름만 바꿨고 메서드 이름·시그니처는 그대로다. 옛 인터페이스+구현 쌍은 구현을 BIZ로 바꾸고 인터페이스를 지웠다. 테스트도 `XxxServiceTest` → `XxxBIZTest`.

| 옛 서비스 | BIZ | SVC·SVCImpl |
|---|---|---|
| `AdminContentService` | `AdminContentBIZ` | `AdminContentSVC` |
| `AdminMemberService` | `AdminMemberBIZ` | `AdminMemberSVC` |
| `AdminKeywordService`·`Impl` | `AdminKeywordBIZ` | — |
| `AdminSpaceService`·`Impl` | `AdminSpaceBIZ` | — |
| `AdminWikiService`·`Impl` | `AdminWikiBIZ` | — |
| `AccessControlService` | `AccessControlBIZ` | `AccessControlSVC` |
| `MenuManageService` | `MenuManageBIZ` | `MenuManageSVC` |
| `AccountService` | `AccountBIZ` | `AccountSVC` |
| `LoginService`·`Impl` | `LoginBIZ` | `LoginSVC`(보안 클래스용) |
| `MainService` | `MainBIZ` | — |
| `SpaceBoardService` | `SpaceBoardBIZ` | `SpaceBoardSVC` |
| `SpaceSettingsService` | `SpaceSettingsBIZ` | `SpaceSettingsSVC` |
| `SpaceViewService` | `SpaceViewBIZ` | `SpaceViewSVC` |
| `MyGroupService` | `MyGroupBIZ` | `MyGroupSVC` |
| `MyInfoService` | `MyInfoBIZ` | `MyInfoSVC` |
| `UserActionService`·`Impl` | `UserActionBIZ` | `UserActionSVC` |
| `UserFavorService`·`Impl` | `UserFavorBIZ` | `UserFavorSVC` |
| `UserProfileService`·`Impl` | `UserProfileBIZ` | — |
| `CommonService`·`Impl` | `CommonBIZ` | `CommonSVC` |
| `WikiDeleteService` | `WikiDeleteBIZ` | `WikiDeleteSVC` |
| `WikiListService` | `WikiListBIZ` | `WikiListSVC` |
| `MarkdownFileService` | `MarkdownFileBIZ` | `MarkdownFileSVC` |
| `MarkdownTemplateService` | `MarkdownTemplateBIZ` | `MarkdownTemplateSVC` |
| `MarkdownWikiService` | `MarkdownWikiBIZ` | `MarkdownWikiSVC` |
| `WikiCommentService` | `WikiCommentBIZ` | `WikiCommentSVC` |
| `WikiMoveService` | `WikiMoveBIZ` | `WikiMoveSVC` |
| `WikiFunctionService`·`Impl` | `WikiFunctionBIZ` | `WikiFunctionSVC` |
| `WikiService`·`Impl`(빈 `wikiRegistService`) | `WikiBIZ` | `WikiSVC` |

- 빈 이름으로 주입하던 `@Resource(name = "...")`는 모두 `@Autowired`(타입)로 바꿨다(90에서 업무 계층, 93에서 공통 서비스·자체 ORM·렌더러 등을 주입하던 남은 24곳). 보안 XML의 `MetanetUserDetailService`는 `loginSVC` 속성에 빈 `loginSVCImpl`을 넣는다.
- 트랜잭션 범위가 조금 넓어졌다: 옛 서비스에 트랜잭션 표시가 없던 메서드(`AccountService.join`, `WikiDeleteService.delete`, `UserActionService.updateSpaceJoinStatus`, `WikiFunctionService`·`WikiService`의 쓰기 등)는 안쪽 서비스 호출마다 따로 커밋했지만, 이제 SVCImpl에서 요청 하나가 한 트랜잭션이다. 응답은 같다.

## 옛 구조 (옮기기 전)
- **DAO 클래스(89에서 없어짐)**: `*Dao`·`*DaoImpl`이 `AutowiredSqlSessionDaoSupport`를 상속하고 문자열 문장 이름(`"SpaceView.getSpace"`)으로 `getSqlSession()`을 불렀다. `AutowiredSqlSessionDaoSupport`는 자체 ORM(`EntityDaoImpl`)이 아직 상속하므로 남아 있다.
- **서비스(90에서 없어짐)**: `*Service`·`*ServiceImpl`에 트랜잭션과 로직이 함께 있었고 컨트롤러가 바로 불렀다. 빈 이름(`@Resource(name = "loginService")`)으로 주입하는 곳이 많았고, 가입·탈퇴·위키 관리자 삭제는 프로그램 방식 트랜잭션을 스스로 열었다.
- **자체 ORM**: `framework/orm`·`web/common/service/EntityService`(어노테이션으로 테이블 CRUD를 만듦)는 그대로 둔다. 그 기능을 고칠 때 DEM으로 바꾼다. `WeWiki`의 `WE_WIKI_FORMAT`·`WE_DEL_*` 규칙(CLAUDE.md "마크다운 위키")은 이 ORM 때문이다.
