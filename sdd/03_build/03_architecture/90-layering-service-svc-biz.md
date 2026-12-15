# 90. 서비스·데이터 계층 표준 구조: 서비스 계층(SVC·SVCImpl·BIZ) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `88-layering-foundation`, `89-layering-data-mappers` |
| 계획 | `02_plan/03_architecture/90-layering-service-svc-biz.md` |
| 검증 | `04_verify/03_architecture/90-layering-service-svc-biz.md` |
| 날짜 | 2026-12-15 |
| 이후 변경 | 91-layering-cleanup(공통 서비스 목록에서 쓰지 않던 `ApacheFileUtilService`를 지움) |

## 결과 요약
- 옛 업무 서비스 28개를 `XxxBIZ`(`@Component`)로 이름 바꿨다(`git mv`, 로직·메서드 이름·시그니처 그대로). 옛 인터페이스+구현 쌍 10개는 구현을 BIZ로 바꾸고 인터페이스를 지웠다.
- 컨트롤러·보안 클래스가 부르는 23개에 `XxxSVC`(인터페이스, 컨트롤러가 부르는 메서드 123개) + `XxxSVCImpl`(`@Service`, 트랜잭션 경계, BIZ에 위임만)을 만들었다. 다른 BIZ만 부르는 5개(`AdminKeywordBIZ`·`AdminSpaceBIZ`·`AdminWikiBIZ`·`MainBIZ`·`UserProfileBIZ`)는 SVC가 없다.
- 컨트롤러 19개와 보안 클래스 2개는 SVC만 주입한다. `@Resource(name = ...)` 빈 이름 주입을 모두 `@Autowired`로 바꿨다.
- 프로그램 방식 트랜잭션 3곳을 선언 방식으로 바꿔 `tx.getTransaction()`이 앱에 남지 않는다.
- 남은 `@Service` 클래스는 SVCImpl 24개(대시보드 포함)와 공통 서비스 6개(`SpacePermissionService`·`PasswordService`·`EntityServiceImpl`·`UserIdPasswordAuthenticationService`·`ApacheFileUtilService`·`InitialAdminCreator`)뿐이다(`LayeringRuleTest`가 검사).

## 바꾼 것
| 대상 | 내용 |
|---|---|
| BIZ 28개 | 클래스 이름·`@Service("…")` → `@Component`, `@Transactional`·`Propagation` import 지움, 옛 인터페이스 쌍은 `implements`·`@Override` 지움. 클래스 설명에 "R-091 90에서 옛 `XxxService`의 이름을 바꿨다. 트랜잭션은 `XxxSVCImpl`" 한 줄. 쌍의 구현 설명 "[옛 구조] XxxService 구현."은 옛 인터페이스 설명을 옮겨 "[옛 구조] … 업무 로직."으로 |
| SVC·SVCImpl 46개(새) | 스크립트로 만들었다: SVC 메서드는 BIZ 메서드와 같은 시그니처(BIZ의 중첩 타입은 `XxxBIZ.Name`으로), 설명은 BIZ 메서드 Javadoc(없으면 옛 인터페이스의 것). SVCImpl은 `@Autowired XxxBIZ` 하나와 위임 메서드 |
| 트랜잭션 | SVCImpl 클래스에 `@Transactional(rollbackFor = Throwable.class)`, 옛 메서드의 실제 속성이 읽기 전용이면 그 메서드에 `@Transactional(readOnly = true)`. 모두 읽기 전용인 `WikiListSVCImpl`만 클래스에 `readOnly = true`. 옛 서비스에 표시가 없던 메서드(`AccountService`·`LoginService`·`UserActionService`·`UserFavorService`·`WikiDeleteService`·`WikiFunctionService`·`WikiService`)도 이제 요청 하나가 한 트랜잭션이다. 옛 `SpaceSettingsService`(기본 `@Transactional`, 런타임 예외만 롤백)도 `rollbackFor = Throwable.class`가 되어 로고 저장의 `IOException`에도 롤백한다 |
| 프로그램 방식 → 선언 방식 | `LoginBIZ.registUser`·`UserProfileBIZ.updateAwayUser`: `tx` 호출과 필드를 지우고 예외를 그대로 던진다(SVCImpl이 롤백). `AdminWikiBIZ.entityDeleteWiki`: 실패하면 예외 대신 실패 Map을 돌려주는 동작을 지키려고 잡은 예외에서 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`. `MyInfoService.away`의 `@Transactional(NOT_SUPPORTED)` 지움 |
| 주입 | 컨트롤러 필드 `service`·`menuService`·`accessService` 등을 `adminMemberSVC`·`menuManageSVC`·`accessControlSVC`처럼 클래스 이름으로. BIZ 안 필드도 `commonBIZ`·`loginBIZ` 등 |
| 보안 | `UserIdPasswordAuthenticationService`는 `@Autowired LoginSVC loginSVC`. `MetanetUserDetailService`는 `setLoginSVC(LoginSVC)`, 보안 XML `applicationContext-common-security.xml`의 `<property name="loginSVC" ref="loginSVCImpl"/>`(CRLF 유지) |
| 컨트롤러의 static 참조 | `MarkdownTemplateBIZ.canEdit`·`canDelete`, `MarkdownFileBIZ.cleanSaveNames`·`imageContentType`·`StoredFile`, `MarkdownWikiBIZ.FORMAT_MARKDOWN`, `WikiDeleteBIZ.canDelete`, `SpaceViewBIZ.JoinInfo`(주입하지 않으므로 규칙 위반이 아님, 규칙 문서에 적음) |
| 설명·설정 | 현재 구조를 가리키는 주석의 옛 이름을 새 이름으로(`WikiListDQM.xml`의 `WikiListBIZ.likePattern`, `config.properties`의 `MarkdownFileBIZ`, `AdminContentBIZ`·`AccountBIZ`·`WikiDeleteBIZ`·`MarkdownWikiBIZ`의 트랜잭션 설명 등). 옛 이력을 적은 주석(`DWR CommonService…` 등)은 그대로 둔다 |
| 테스트 | `XxxServiceTest` 16개 → `XxxBIZTest`(`UserActionServiceImplTest` → `UserActionBIZTest`, `CommonServiceTest` → `CommonBIZTest`). 옛 인터페이스를 구현하던 가짜 3개(`FakeSpaces`·`FakeWikis`·`FakeLogin`)는 `extends XxxBIZ`. `AdminMemberBIZTest`의 `LoginBIZ` 가짜는 `Proxy`(인터페이스만 됨) 대신 익명 하위 클래스 |
| 화면 주석 | `frontend/src/api/`의 `account.ts`·`admin.ts`·`adminMembers.ts`·`adminSystem.ts`·`comments.ts`·`myinfo.ts`에서 "서버 `XxxService`와 같다"를 BIZ 이름으로(리뷰 지적, 코드 변경 없음) |
| `LayeringRuleTest` | 새 검사 2건: `Service는_SVCImpl이거나_공통_서비스다`, `SVCImpl은_BIZ만_갖고_BIZ는_SVC를_갖지_않는다` |

## 문서
- `application-layering.md`: 진행, 호출 흐름 예(BIZ → BIZ), SVC 없는 BIZ·보안 클래스, static 참조 예외, 트랜잭션 규칙, "공통 서비스" 표, "옛 서비스 → 새 이름 대응표", 옛 구조.
- `code-map.md`: 서비스 칸을 `XxxSVC` → `XxxBIZ`로(표기 설명 포함). `code-index.md` 다시 만듦(클래스 309).
- `runtime-architecture.md`: 기능별 호출 경로(관리자·목록·공간·게시판·내 정보·삭제·이동·저장·첨부·템플릿)의 서비스·XML 이름(89 전 XML 이름이 남아 있던 것 포함), 비밀번호 저장 값 읽기(`LoginBIZ`·`LoginDQM`), 관리자 회원 상세(없어진 `CommonService.getUserInfo` 설명을 고침).
- `permission-matrix.md`(`WikiDeleteBIZ.canDelete`·`WikiMoveBIZ.canMove`), CLAUDE.md(`LoginBIZ.getLoginPassword`, R-091 규칙에 90 결과·`@Autowired`, B4 기준선).
- `04_verify/10_test/README.md`: B4 기준선(자바 188)과 테스트 클래스 목록(41개, 로그에서 다시 만듦. 낡은 `WikiServiceTest` 등이 남아 있었다).
- 대장 R-091 이력, 88·89의 02_plan·03_build 헤더 `이후 변경`, 작업 목록.
- 그대로 둔 것: `api-conventions.md`의 "대체한 옛 기능" 열과 대장의 이력 행, `testdata/devwiki`(옛 이름이 나오는 시험용 위키 본문)는 이력이라 옛 이름을 둔다.

## 겪은 문제
- 변환 스크립트가 컨트롤러 주석의 이력 설명(`DWR CommonService·UserActionService…`)과 `MyInfoBIZ`의 "옛 WikiFunctionService.addUserFriend"까지 새 이름으로 바꿨다 → 되돌렸다. 옛 이름을 찾는 검사(`grep`)로 남은 곳을 하나씩 보고 현재 구조를 가리키는 것만 바꿨다.
- `AdminMemberBIZTest` 5건이 `IllegalArgumentException: LoginBIZ is not an interface`로 실패했다. 가짜를 `java.lang.reflect.Proxy`로 만들었는데 `LoginBIZ`가 클래스가 되었다 → 익명 하위 클래스로 바꿨다.
