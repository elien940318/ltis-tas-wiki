# 91. 서비스·데이터 계층 표준 구조: 남은 정리와 완료 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `88-layering-foundation`, `89-layering-data-mappers`, `90-layering-service-svc-biz` |
| 계획 | `02_plan/03_architecture/91-layering-cleanup.md` |
| 검증 | `04_verify/03_architecture/91-layering-cleanup.md` |
| 날짜 | 2026-12-15 |

## 결과 요약
- 쓰지 않던 클래스 6개를 지웠다. 표준 구조와 어긋나는 `AdminMainService`(빈 클래스), `FileService`·`ApacheFileUtilService`(`@Service`, 공통 서비스 목록에서도 뺌), 89에서 남은 VO `KeywordVo`·`WikiLogVo`·`WikiVo`다. 이제 남은 `@Service`는 SVCImpl과 공통 서비스 5개뿐이다.
- `mybatis-config.xml`에서 어느 매퍼도 쓰지 않는 별칭 9개를 지웠다(89에서 옛 XML과 함께 쓰는 곳이 없어짐).
- 새 단위 테스트 `MybatisConfigTest`가 설정과 매퍼 XML을 DB 없이 읽어, 별칭·타입 오류를 앱 기동 전에 잡는다.
- 옛 문 이름(`WikiManage.*`·`SpaceManage.*`)을 가리키던 SQL·XML·Javadoc 주석을 지금 매퍼 이름으로 바꿨다. SQL 본문은 그대로다.
- 지금 상태 문서(용어집·runtime-architecture·CLAUDE.md·규칙 문서)를 표준 구조에 맞추고 R-091을 완료로 바꿨다.

## 바꾼 것
| 대상 | 내용 |
|---|---|
| 지운 클래스 | `admin/service/AdminMainService`, `web/wiki/common/service/FileService`·`ApacheFileUtilService`, `web/vo/KeywordVo`·`WikiLogVo`·`WikiVo` |
| import | `AdminKeywordBIZ`(`KeywordVo`), `UserActionBIZ`(`WikiLogVo`). 둘 다 쓰지 않는 import였다 |
| `mybatis-config.xml` | 별칭 `wikiLogVo`·`wikiVo`·`weWikiBak`·`weMenu`·`weSpaceJoin`·`keywordVo`·`weGroupInfo`·`weBbs`·`weTemplate` 지움. 엔티티 클래스는 남는다(자체 ORM이 클래스로 쓴다). `WeGroupUser`는 남긴다(아래 "겪은 문제") |
| `MybatisConfigTest`(새) | `XMLConfigBuilder`로 `mybatis-config.xml`을 읽어 등록한 매퍼 XML을 모두 해석한다(DB 없음). 문장 수(100 넘음)와 `CommonSQL.viewableSpace` 조각을 확인한다 |
| SQL 주석 | `WeWikiBakDEM.xml` `/* WeWikiBakDEM.insertSelectedWikiBak … */`, `WeWikiTagDEM.xml` `/* WeWikiTagDEM.delWeWikiTag … */` |
| XML·Javadoc 주석 | `WeWikiDEM.xml`(`WeWikiBakDEM.insertSelectedWikiBak`), `WikiMoveDQM.xml`(`SpaceDQM.checkGroupIntoMe`), `WeWikiLog`(`WeWikiLogDEM.insertWikiLog`) |
| `LayeringRuleTest` | `COMMON_SERVICES`에서 `ApacheFileUtilService` 뺌(검사 9건 그대로) |

## 문서
- `glossary.md`: 표준 구조·SVC·SVCImpl·BIZ·DEM·DQM·공통 서비스 항목을 더하고, "매퍼"를 `@Mapper` 인터페이스 + 같은 이름 XML로, "옛 구조"의 예에서 "인터페이스+Impl"을 뺐다(SVC·SVCImpl과 헷갈림).
- `runtime-architecture.md`: "트랜잭션" 절을 지금 상태로(경계 SVCImpl, `rollbackFor = Throwable.class`, 프로그램 방식 0곳, 실패를 결과로 알리는 메서드의 `setRollbackOnly`). 갱신일에 89~91.
- `application-layering.md`: 진행 줄에 91 결과, 공통 서비스 표에서 `ApacheFileUtilService` 뺌. `code-map.md`·`permission-matrix.md`: 90에서 고친 내용을 갱신일에 적음. `code-index.md` 다시 만듦(클래스 303).
- CLAUDE.md: R-040 규칙에 "경계는 SVCImpl, 앱에 프로그램 방식은 남아 있지 않다", R-091 규칙에 완료.
- 대장: R-091을 완료 표로 옮기고(커밋 88~90과 이 커밋), 상세 제목에 완료, 이력 한 줄. 89·90의 02_plan·03_build 헤더 `이후 변경`. 작업 목록.
- 그대로 둔 것: `TransactionUtil`(앱에서 쓰지 않지만 R-040 규칙의 도구), 자체 ORM(`EntityDao`·`EntityService`, B안 결정), 계층과 상관없는 `[지울 후보]`, 이력인 옛 이름(대장 이력, api-conventions "대체한 DWR" 열, 컨트롤러의 DWR 대체 기록, DQM 머리 주석 "(옛 X.xml)", `testdata`).

## 겪은 문제
- 처음에는 별칭 10개를 지웠는데 앱이 뜨지 않았다(`Could not resolve type alias 'weGroupUser'`, `WeWikiTagDEM.xml`). MyBatis 별칭은 대소문자를 가리지 않는데 쓰는 곳을 대소문자를 구분해 찾아서 `WeWikiTagDEM.updateKeywordWiki`의 `parameterType="weGroupUser"`를 놓쳤다. 단위 테스트에는 MyBatis 설정을 읽는 시험이 없어 B4가 통과했다 → `WeGroupUser` 별칭을 되살리고(SQL은 그대로), 대소문자 없이 다시 찾아 나머지 9개는 쓰는 곳이 없음을 확인했다. 같은 일이 B4에서 드러나도록 `MybatisConfigTest`를 더했다(별칭을 다시 빼면 같은 오류로 실패하는 것을 확인).
- 첫 B4에서 화면 테스트 2건(`WikiPages` 수정, `AdminSystemPages` 메뉴 관리)이 시간 초과로 실패했다. 91은 화면 코드를 바꾸지 않았고 90에서도 PC 부하로 같은 종류가 났다. 다른 작업 없이 다시 돌렸다(결과는 검증 기록).
