# 90. 서비스·데이터 계층 표준 구조: 서비스 계층(SVC·SVCImpl·BIZ) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-15) |
| 상태 | 완료 (2026-12-15) |
| 선행 작업 | `88-layering-foundation`(규칙·대시보드 시범), `89-layering-data-mappers`(DAO → DEM·DQM) |
| 작성일 | 2026-12-15 |
| 구현 기록 | `03_build/03_architecture/90-layering-service-svc-biz.md` |
| 검증 기록 | `04_verify/03_architecture/90-layering-service-svc-biz.md` |
| 이후 변경 | 91-layering-cleanup(공통 서비스 목록에서 쓰지 않던 `ApacheFileUtilService`를 지움) |

## 목표
옛 업무 서비스(`*Service`·`*ServiceImpl`, 트랜잭션과 로직이 함께 있음)를 표준 구조로 나눈다. 로직은 이름만 바꾼 `XxxBIZ`(`@Component`)에 그대로 두고, 컨트롤러가 부르는 메서드만 모은 `XxxSVC`(인터페이스)와 트랜잭션 경계 `XxxSVCImpl`(`@Service`, BIZ에 위임만)을 씌운다. 컨트롤러는 SVC만 주입한다. 동작(응답·권한·트랜잭션 범위)은 바꾸지 않는다.

## 조사 결과
- `@Service` 클래스 36개 중 업무 서비스 28개(인터페이스+구현 쌍 10개 포함). 나머지 8개는 공통 서비스·보안·설치 클래스다(아래 "그대로 두는 것").
- 컨트롤러(`api/*ApiController`) 20개와 보안 클래스 2개(`MetanetUserDetailService`·`UserIdPasswordAuthenticationService`)가 업무 서비스 23개를 부른다. 5개(`AdminKeyword`·`AdminSpace`·`AdminWiki`·`Main`·`UserProfile`)는 다른 서비스만 부른다.
- 트랜잭션: 클래스 단위 `@Transactional(rollbackFor = Throwable.class)` 15개, 읽기 전용 클래스 4개(`MainService`·`CommonServiceImpl`·`SpaceViewService`·`WikiListService`), 표시 없음 9개(서비스끼리 부를 때 안쪽 서비스의 트랜잭션이 걸렸다). `MyInfoService.away`만 `NOT_SUPPORTED`.
- 프로그램 방식 트랜잭션(`tx.getTransaction()`, R-040) 3곳: `AdminWikiServiceImpl.entityDeleteWiki`(실패하면 롤백하고 실패 Map을 돌려줌), `LoginServiceImpl.registUser`·`UserProfileServiceImpl.updateAwayUser`(롤백하고 예외). SVCImpl 트랜잭션 안에서 프로그램 방식으로 롤백하면 바깥 트랜잭션이 롤백 전용이 되어 커밋 때 `UnexpectedRollbackException`이 나므로 선언 방식으로 바꿔야 한다.
- 빈 이름 의존: `@Resource(name = "...")` 46곳, 보안 XML `applicationContext-common-security.xml`의 `<property name="loginService" ref="loginService"/>`(`MetanetUserDetailService`).
- 컨트롤러가 쓰는 서비스의 static 멤버: `MarkdownTemplateService.canEdit`·`canDelete`, `MarkdownFileService.cleanSaveNames`·`imageContentType`·`StoredFile`, `MarkdownWikiService.FORMAT_MARKDOWN`, `WikiDeleteService.canDelete`, `SpaceViewService.JoinInfo`.
- 테스트 15개가 서비스를 직접 만들고 필드 이름으로 가짜를 넣는다(`getDeclaredField("commonService")`). 옛 인터페이스를 구현한 가짜 3개(`FakeSpaces`·`FakeWikis`·`FakeLogin`).
- 앱 컨텍스트는 하나다(`TasWikiApplication`의 `@ImportResource`). 서블릿 XML의 스캔이 `@Service`를 빼지만 같은 컨텍스트라 `@Component`(BIZ)가 두 번 생기지 않는다(88 대시보드에서 확인).

## 범위
1. 업무 서비스 28개 → `XxxBIZ`(`git mv`로 이름 바꿈, `@Component`, `@Transactional` 지움). 인터페이스+구현 쌍은 구현을 BIZ로 바꾸고 옛 인터페이스 10개를 지운다. 로직·메서드 이름·시그니처는 그대로.
2. 컨트롤러·보안 클래스가 부르는 23개에 `XxxSVC`(컨트롤러가 부르는 메서드만, 같은 시그니처·Javadoc) + `XxxSVCImpl`(위임만). 같은 패키지에 둔다.

   | 옛 서비스 | BIZ | SVC |
   |---|---|---|
   | `AdminContentService` | `AdminContentBIZ` | `AdminContentSVC` |
   | `AdminMemberService` | `AdminMemberBIZ` | `AdminMemberSVC` |
   | `AdminKeywordService(Impl)` | `AdminKeywordBIZ` | — |
   | `AdminSpaceService(Impl)` | `AdminSpaceBIZ` | — |
   | `AdminWikiService(Impl)` | `AdminWikiBIZ` | — |
   | `AccessControlService` | `AccessControlBIZ` | `AccessControlSVC` |
   | `MenuManageService` | `MenuManageBIZ` | `MenuManageSVC` |
   | `AccountService` | `AccountBIZ` | `AccountSVC` |
   | `LoginService(Impl)` | `LoginBIZ` | `LoginSVC`(보안 클래스용) |
   | `MainService` | `MainBIZ` | — |
   | `SpaceBoardService` | `SpaceBoardBIZ` | `SpaceBoardSVC` |
   | `SpaceSettingsService` | `SpaceSettingsBIZ` | `SpaceSettingsSVC` |
   | `SpaceViewService` | `SpaceViewBIZ` | `SpaceViewSVC` |
   | `MyGroupService` | `MyGroupBIZ` | `MyGroupSVC` |
   | `MyInfoService` | `MyInfoBIZ` | `MyInfoSVC` |
   | `UserActionService(Impl)` | `UserActionBIZ` | `UserActionSVC` |
   | `UserFavorService(Impl)` | `UserFavorBIZ` | `UserFavorSVC` |
   | `UserProfileService(Impl)` | `UserProfileBIZ` | — |
   | `CommonService(Impl)` | `CommonBIZ` | `CommonSVC` |
   | `WikiDeleteService` | `WikiDeleteBIZ` | `WikiDeleteSVC` |
   | `WikiListService` | `WikiListBIZ` | `WikiListSVC` |
   | `MarkdownFileService` | `MarkdownFileBIZ` | `MarkdownFileSVC` |
   | `MarkdownTemplateService` | `MarkdownTemplateBIZ` | `MarkdownTemplateSVC` |
   | `MarkdownWikiService` | `MarkdownWikiBIZ` | `MarkdownWikiSVC` |
   | `WikiCommentService` | `WikiCommentBIZ` | `WikiCommentSVC` |
   | `WikiMoveService` | `WikiMoveBIZ` | `WikiMoveSVC` |
   | `WikiFunctionService(Impl)` | `WikiFunctionBIZ` | `WikiFunctionSVC` |
   | `WikiService(Impl)`(빈 `wikiRegistService`) | `WikiBIZ` | `WikiSVC` |
3. 트랜잭션은 SVCImpl에만 둔다.
   - SVCImpl 클래스에 `@Transactional(rollbackFor = Throwable.class)`, 옛 메서드가 읽기 전용이었으면 그 메서드에 `@Transactional(readOnly = true)`(모두 읽기 전용이면 클래스에 `readOnly = true`).
   - 옛 서비스에 표시가 없던 메서드도 SVCImpl에서 트랜잭션 하나로 묶인다. 전에는 안쪽 서비스 호출마다 따로 커밋했다. 한 요청의 쓰기가 함께 커밋·롤백되도록 바뀌며, 응답은 같다.
   - 프로그램 방식 3곳을 선언 방식으로: `registUser`·`updateAwayUser`는 `tx` 호출을 지우고 예외를 그대로 던진다(SVCImpl이 롤백). `entityDeleteWiki`는 실패 Map을 돌려주는 동작을 지키려고 잡은 예외에서 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`를 부른다. `MyInfoService.away`의 `NOT_SUPPORTED`는 지운다.
   - BIZ에서 다른 BIZ를 부르는 것은 같은 트랜잭션 안이다(BIZ에는 `@Transactional`이 없다).
4. 주입: `@Resource(name = ...)`를 모두 `@Autowired`(타입)로, 필드 이름은 클래스 이름의 첫 글자만 소문자(`adminMemberSVC`, `commonBIZ`). 컨트롤러의 `service`·`menuService`·`accessService` 같은 필드도 바꾼다. 보안 XML은 `MetanetUserDetailService.setLoginSVC`·빈 `loginSVCImpl`.
5. 컨트롤러가 쓰는 static 상수·판단 함수·결과 타입(위 조사 결과)은 BIZ에 그대로 두고 컨트롤러가 `XxxBIZ.이름`으로 쓴다(필드로 주입하지 않으므로 의존 방향 규칙과 맞음, 규칙 문서에 적음). SVC 시그니처의 결과 타입도 BIZ의 중첩 클래스를 그대로 쓴다(`WikiListBIZ.SearchResult`).
6. 테스트: `XxxServiceTest` → `XxxBIZTest`(`UserActionServiceImplTest` → `UserActionBIZTest`, `CommonServiceTest` → `CommonBIZTest`), 가짜 3개는 `extends XxxBIZ`. 건수는 그대로.
7. `LayeringRuleTest`에 규칙 더함: `@Service` 클래스는 SVCImpl이거나 공통 서비스 목록(아래)뿐, SVCImpl의 필드는 BIZ뿐, BIZ는 SVC를 갖지 않음.
8. 문서: `application-layering.md`(진행·공통 서비스·static 예외·옛 서비스 → 새 이름 대응표), `code-map.md`, `code-index.md`, `runtime-architecture.md`, CLAUDE.md(서비스 이름이 나오는 규칙: `LoginService.getLoginPassword` 등), 01_planning의 다른 현재 기준 문서에 나오는 옛 서비스 이름, 대장 이력, 88·89 02_plan·03_build 헤더 `이후 변경`.

## 그대로 두는 것 (공통 서비스, 표준 구조 밖)
BIZ가 부르는 공통 기능이거나 프레임워크가 부르는 클래스라서 이름을 바꾸지 않는다: `SpacePermissionService`(R-043), `PasswordService`(R-018), `EntityService(Impl)`(자체 ORM), `UserIdPasswordAuthenticationService`·`MetanetUserDetailService`(Spring Security), `RestrictIpService`(IP 차단 필터), `ApacheFileUtilService`(파일), `InitialAdminCreator`(설치).

## 범위 밖
- 메서드 이름을 표준 동사(`get…`·`process…`)로 바꾸기(부르는 코드가 많이 바뀜. 새 메서드부터 적용), SVO 도입, 패키지 이동, API 주소, 공통 서비스, 쓰는 곳이 없는 메서드 정리(`WikiFunctionService.addWikiFavorite` 등, 따로).

## 완료 기준
- 컨트롤러·보안 클래스에 옛 업무 서비스 필드가 없고 모두 SVC를 주입한다. `src/main`·`src/test`·설정 XML에 옛 이름(위 표의 28개, `Impl` 포함)이 코드로 남지 않는다(옛 이력을 설명하는 주석은 예외).
- 프로그램 방식 트랜잭션(`getTransaction`)이 남지 않는다.
- 조회 응답 84건이 바꾸기 전과 같다(`snapshot.sh`, `SAME`).
- B4: 자바·화면 테스트 실패 0. 자바 실행 수 = 186 + 새 규칙 테스트 건수, 화면 167.
- B1·B2(기동, 빈 주입 오류 없음), 권한 행렬(F16) `!!` 0, 브라우저 회귀 모든 단계 FAIL 0, 앱 로그에 `트랜잭션 누수`·`UnexpectedRollbackException` 없음.

## 회귀 범위
- B1·B2·B3·B4, F49(응답 비교), F16(권한 행렬: 쓰기 경로가 모두 SVCImpl을 지나므로), 브라우저 회귀 전 단계(89와 같은 방식: 단계마다 새 시드, `wikimove`는 개발 DB 백업). 시험 뒤 개발 DB를 `backup-90.sql`로 되돌린다.
- 배포하지 않는다.

## 실행 체크리스트
- [x] 바꾸기 전 응답 저장(두 번 저장해 `SAME`)·개발 DB 백업
- [x] BIZ 이름 바꾸기·SVC·SVCImpl 만들기(스크립트) → 프로그램 방식 트랜잭션·보안 XML·가짜 테스트 손질
- [x] `LayeringRuleTest` 규칙 더하기
- [x] 리뷰(`sdd-reviewer`)
- [x] 검증(B1·B2·B3·B4·응답 비교·권한 행렬·브라우저·로그)
- [x] 문서·작업 목록·코드 목록
- [x] 커밋·푸시(`ltis-tas-wiki` 브랜치)
