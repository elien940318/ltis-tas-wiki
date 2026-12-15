# 91. 서비스·데이터 계층 표준 구조: 남은 정리와 완료 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-15) |
| 상태 | 완료 (2026-12-15) |
| 선행 작업 | `88-layering-foundation`, `89-layering-data-mappers`, `90-layering-service-svc-biz` |
| 작성일 | 2026-12-15 |
| 구현 기록 | `03_build/03_architecture/91-layering-cleanup.md` |
| 검증 기록 | `04_verify/03_architecture/91-layering-cleanup.md` |

## 목표
R-091의 마지막 작업이다. 88~90에서 남은 찌꺼기(쓰지 않는 클래스·별칭, 옛 이름을 가리키는 주석)를 지우고, 지금 상태 문서(용어집·runtime-architecture·CLAUDE.md)를 표준 구조에 맞춘 뒤 R-091을 완료로 바꾼다. 동작은 바꾸지 않는다.

## 조사 결과
- 기능 지도(`code-map.md`)·코드 목록·규칙 문서(`application-layering.md`)·CLAUDE.md는 89·90에서 이미 고쳤다.
- 남은 옛 이름은 대부분 이력이다. 그대로 둔다: 대장 변경 이력, api-conventions의 "대체한 DWR" 열, 컨트롤러 Javadoc의 DWR 대체 기록, DQM 머리 주석의 "(옛 X.xml)", 시험 데이터(`99_toolchain/testdata`)의 위키 본문.
- 표준 구조와 어긋나는 클래스:
  - `AdminMainService`: 내용도 쓰는 곳도 없는 빈 클래스(`[지울 후보]`). 규칙 문서의 "남은 `*Service`는 공통 서비스뿐"과 맞지 않는다.
  - `FileService`·`ApacheFileUtilService`(`@Service`): 쓰는 곳이 없다(`[지울 후보]`). 공통 서비스 목록(`LayeringRuleTest.COMMON_SERVICES`, 규칙 문서 표)에 들어 있다.
- 89에서 옛 XML을 지우며 남은 것:
  - `mybatis-config.xml` 별칭 9개를 어느 매퍼도 쓰지 않는다(`wikiLogVo`·`wikiVo`·`weWikiBak`·`weMenu`·`weSpaceJoin`·`keywordVo`·`weGroupInfo`·`weBbs`·`weTemplate`). 자체 ORM은 별칭을 찾지 않는다(자바에 별칭 문자열 없음). (처음에는 `WeGroupUser`도 넣었으나 별칭은 대소문자를 가리지 않아 `WeWikiTagDEM.updateKeywordWiki`의 `parameterType="weGroupUser"`가 쓰고 있었다. 기동 실패로 알고 남겼다, 구현 기록 "겪은 문제".)
  - VO 3개(`KeywordVo`·`WikiLogVo`·`WikiVo`)는 그 별칭과 쓰지 않는 import(`AdminKeywordBIZ`·`UserActionBIZ`)에만 나온다.
- 옛 문 이름을 가리키는 주석: SQL 주석 `WeWikiBakDEM.xml`(`WikiManage.insertWeWikiBak`)·`WeWikiTagDEM.xml`(`WikiManage.delWeWikiweTag`), XML 주석 `WeWikiDEM.xml`(`WikiManage.insertSelectedWikiBak`)·`WikiMoveDQM.xml`(`SpaceManage.checkGroupIntoMe`), Javadoc `WeWikiLog`(`WikiManage.insertWikiLog`)·`KeywordVo`(지움).
- 지금 상태 문서:
  - runtime-architecture "트랜잭션": 아직 "위키 저장·가입 등은 프로그램 방식"이라고 적혀 있다. 90 뒤 앱 코드에 `getTransaction()`은 없고(`InitialAdminCreator`의 `TransactionTemplate`뿐), 경계는 SVCImpl이다. `TransactionUtil`은 앱에서 쓰지 않지만 R-040 규칙의 도구라 남긴다.
  - 용어집: SVC·SVCImpl·BIZ·DEM·DQM 항목이 없고 "매퍼"가 89 전 뜻(XML 파일)이다. "옛 구조"의 예가 "인터페이스+Impl"이라 SVC·SVCImpl과 헷갈린다.

## 범위
1. 지움: `AdminMainService`, `FileService`, `ApacheFileUtilService`, `KeywordVo`, `WikiLogVo`, `WikiVo`와 import 2줄, 별칭 9개. `COMMON_SERVICES`와 규칙 문서 공통 서비스 표에서 `ApacheFileUtilService`를 뺀다.
2. 주석: 위 SQL·XML·Javadoc 주석을 지금 매퍼·문 이름으로(SQL 본문은 그대로).
3. 문서: 용어집(표준 구조 용어 5개, 매퍼·옛 구조 뜻), runtime-architecture(트랜잭션 절, 갱신일), CLAUDE.md(R-040 줄에 지금 상태, R-091 줄에 완료), 규칙 문서 진행 줄, 기능 지도·코드 목록 다시 만들기, 대장 R-091 완료 + 이력, 88·89·90 헤더 `이후 변경`.
4. 단위 테스트 `MybatisConfigTest`(새): `mybatis-config.xml`과 매퍼 XML을 DB 없이 읽는다. 별칭·타입 오류가 기동 전에 B4에서 드러나게 한다(이 작업에서 겪음).
5. 지우지 않는 것: `TransactionUtil`(R-040 도구), 자체 ORM(`EntityDao`·`EntityService` 등, B안에서 그대로 두기로 함), 그 밖의 `[지울 후보]`(계층과 상관없음).

## 검증 계획
- B4(단위 테스트, `LayeringRuleTest` 포함), B1·B2(빌드·기동, 매퍼·빈 오류 없음), B3(지운 이름 참조 0).
- F49: 조회 응답 스냅숏을 90 뒤 스냅숏과 비교(주석만 바뀐 SQL 포함).
- 배포하지 않음.

## 체크리스트
- [x] 클래스·import·별칭 지움, 공통 서비스 목록 고침
- [x] 주석 고침
- [x] 문서 고침, 코드 목록·작업 목록 다시 만들기
- [x] B4·B1·B2·B3·F49
- [x] 대장 R-091 완료
