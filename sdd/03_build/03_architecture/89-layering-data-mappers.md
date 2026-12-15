# 89. 서비스·데이터 계층 표준 구조: 데이터 계층(DAO → DEM·DQM) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `88-layering-foundation` |
| 계획 | `02_plan/03_architecture/89-layering-data-mappers.md` |
| 검증 | `04_verify/03_architecture/89-layering-data-mappers.md` |
| 이후 변경 | 90-layering-service-svc-biz(89가 DEM·DQM을 부르게 고친 서비스 28개가 BIZ로 이름이 바뀌고 SVC·SVCImpl이 생김, 서비스 테스트 이름 `XxxBIZTest`), 91-layering-cleanup(89가 남긴 쓰지 않는 MyBatis 별칭 9개·VO 3개를 지우고 옛 문 이름 주석을 고침) |
| 날짜 | 2026-12-15 |

## 결과 요약
- 옛 DAO 파일 38개(인터페이스·구현 포함)와 옛 SQL XML 18개를 모두 지우고, `@Mapper` 인터페이스 43개와 같은 이름의 XML로 바꿨다.
  - 업무 이름 DQM 16개(조회): `AccountDQM`·`AdminContentDQM`·`AdminMemberDQM`·`AdminSystemDQM`·`LoginDQM`·`MainDQM`·`MarkdownWikiDQM`·`MyInfoDQM`·`SpaceBoardDQM`·`SpaceDQM`·`SpaceSettingsDQM`·`SpaceViewDQM`·`UserFavorDQM`·`WikiDeleteDQM`·`WikiListDQM`·`WikiMoveDQM`. 옛 DAO가 있던 패키지에 둔다.
  - 테이블 이름 DEM 27개(등록·수정·삭제): `WeSpaceDEM`·`WeWikiDEM`·`WeWikiTagDEM` … `WeAlarmInfoDEM`. 도메인 클래스 옆 `web/domain`에 둔다.
  - 공통 SQL 조각 `sql/CommonSQL.xml`(namespace `CommonSQL`, id `viewableSpace`, 인터페이스 없음).
- 문장 172개: 옮긴 문장 163개 + 88의 대시보드 9개. 부르는 곳이 없던 13문은 지웠다. **SQL 본문은 바꾸지 않았다**(id·namespace·`parameterType`·`refid`만).
- 서비스 30개는 DAO 대신 DEM·DQM을 부른다. DAO 안에 있던 로직은 서비스로 옮겼다. 90에서 BIZ가 된다.
- 조회 응답 84건(88의 16건 + 89에서 더한 68건)이 바꾸기 전과 같다(검증 기록).

## 바꾼 것
| 대상 | 내용 |
|---|---|
| SQL XML | 옛 XML 18개(`Account`·`AdminContent`·`AdminManage`·`AdminMember`·`AdminSystem`·`CommonManage`·`MainManage`·`MarkdownWiki`·`MemberManage`·`MyInfo`·`SpaceBoard`·`SpaceManage`·`SpaceSettings`·`SpaceView`·`WikiDelete`·`WikiList`·`WikiManage`·`WikiMove`)를 저장소 밖 스크립트로 문장 단위로 나눠 새 XML 44개를 만들고 옛 파일을 지웠다. 조회문은 옛 DAO 이름의 DQM, 등록·수정·삭제문은 대상 테이블의 DEM으로 보냈다. 대응표는 `application-layering.md` "옛 DAO → 매퍼 대응표" |
| 문장 id | 옛 메서드 이름 그대로(부르는 코드를 덜 바꾸려고). 한 DEM에서 겹친 `WikiMove.shiftOrders`만 `WeWikiDEM.shiftOrdersBy`로 |
| 파라미터 | 서비스가 Map을 넘기던 문장과 생성 키를 받는 insert는 `Map<String, Object>` 하나, DAO가 인자로 Map을 만들던 문장은 같은 키의 `@Param`(`parameterType` 지움), 단일 값·도메인 객체는 그대로 |
| SQL 조각 | `SpaceManage.viewableSpace` → `CommonSQL.viewableSpace`(대시보드 포함 17곳의 `refid`). 한 파일만 쓰던 조각은 그 DQM XML로 옮기고 id를 짧게(`granted`, `itemColumns`, `spaceColumns` 등) |
| `mybatis-config.xml` | `<mappers>`를 `CommonSQL.xml` → DQM → DEM(이름 순)으로. 지운 VO의 별칭 `spaceInfoVo`·`wikiTagVo` 삭제. CRLF 유지 |
| 매퍼 인터페이스 43개(새) | `@Mapper`, Javadoc 첫 문장에 설명과 "SQL은 `sql/X.xml`(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다." 반환형은 옛 DAO 반환형 또는 `int`(영향 행 수)·`Integer`(null일 수 있는 잠금 조회) |
| DAO 로직 → 서비스 | `MarkdownWikiDao.insertWiki`(맨 위 글은 삽입 뒤 자기 부모 지정) → `MarkdownWikiService`. `AdminMemberDao.addGroupUser`(사용 중 확인 → 되살리기 → 없으면 삽입) → `AdminMemberService.addGroupUser`. `SpaceSettingsDao.replaceRows`·`saveImage`·`existingGroups`·`existingUsers`(빈 목록 처리) → `SpaceSettingsService`. `MyInfoDao.updateProfile` → `MyInfoService`(`WeUserDEM.updateUser` + `WeProfileDEM.updateSite`). `WikiMoveDao.moveSpaceRows` → `WikiMoveService`(`moveFavorites` + `moveAlarms`). 생성 키(`groupIdx`·`menuIdx`·`postIdx`·`spaceIdx`·`templateIdx`)는 insert 뒤 Map에서 꺼낸다. `COUNT` → `boolean`은 `> 0`·`== 0` 비교로 |
| 서비스 | 필드를 `@Autowired` DQM·DEM으로(`SpacePermissionService`는 `@Resource(name = "spaceDQM")`). 옛 서비스 구현(`AdminKeywordServiceImpl`·`AdminSpaceServiceImpl`·`AdminWikiServiceImpl`·`LoginServiceImpl`·`CommonServiceImpl`·`RestrictIpService` 등)은 CRLF라 Edit 도구로 고쳤다 |
| 지운 코드 | 폴더째: `admin/dao`, `web/wiki/common/dao`, `web/wiki/keyword/dao`·`keyword/service`(부르는 곳이 없던 태그 서비스 체인), `web/wiki/parser/dao`. 파일: 나머지 DAO, `UserActionDao`(빈 클래스), `MainService.getMyActionList`(주석 처리돼 있던 것), `CommonService.getWikiSearchList`, `SpaceInfoVo`·`WikiTagVo`(`[지울 후보]`), 쓰지 않는 필드(`AdminWikiServiceImpl.adminSpaceDao`, `WikiFunctionServiceImpl.commonDao`) |
| 남긴 것 | `AutowiredSqlSessionDaoSupport`: 자체 ORM(`EntityDaoImpl`)이 상속한다. 88 계획의 "89에서 삭제"와 다르다(ORM을 바꿀 때 정리) |
| 설명 | `package-info.java` 17개와 클래스 설명(`Dashboard*`, `MeApiController`, VO, `WeWiki` 등)의 옛 DAO·XML 이름을 새 매퍼 이름으로 |
| 테스트 | 새 `MapperFakes`(인터페이스 프록시: 가짜 객체에 같은 이름·같은 파라미터 형의 메서드가 있으면 부르고, 없으면 `UnsupportedOperationException`). 가짜 DAO를 매퍼 가짜로: `AccountServiceTest`·`AdminContentServiceTest`·`AdminMemberServiceTest`·`AccessControlServiceTest`·`MenuManageServiceTest`·`MyInfoServiceTest`·`SpacePermissionServiceTest`·`WikiMoveServiceTest`. 확인 내용은 그대로이고 메서드 이름·생성 키 넣기만 바꿨다 |
| `LayeringRuleTest` | 새 검사 `SQL_폴더의_XML은_매퍼_이름이거나_공통_조각이다`(옛 XML이 남지 않게). 7건 |
| `snapshot.sh`·`urls.txt` | 89가 옮긴 기능의 조회 주소 68건을 더했다(로그인·계정·내 정보·즐겨찾기·공간·게시판·위키·리비전·첨부·템플릿·목록·이동·관리자). 로그인할 때마다 바뀌는 방문 수·마지막 방문 시각을 가리고 비교는 `diff -ri`(태그 대소문자) |
| `permission/write.sh` | "위키 상태 API(없는 위키)"가 보내는 상태 값을 `"2"` → `"1"`(아래 "겪은 문제") |
| `browser/csrf-check.js` | 89 전부터 지금 화면·시드와 맞지 않던 기대값 다섯 곳(아래 "겪은 문제"): 아이디 찾기·가입 승인·고른 회원·게시판 댓글의 회원 닉네임 `사용자` → 시드 닉네임 `tester`(`docker/flyway-dev/R__dev_seed.sql`), 관리자 위키 상태 `'2'` → `'1'`(준보호), 템플릿 링크 찾기 `exact: true`, 공간 트리의 하위 문서 앞에서 부모의 펼치기 단추 누르기 |

## 문서
- `application-layering.md`: 진행, 옮긴 메서드는 옛 이름 그대로, Map 파라미터·생성 키, `CommonSQL`, DEM 위치(`web/domain`), 이름 규칙 테스트의 XML 검사, 옛 DAO → 매퍼 대응표, 옛 구조.
- `code-map.md`: 표 머리 "DAO·매퍼" → "매퍼(DEM·DQM)"와 모든 행.
- `CLAUDE.md`·`runtime-architecture.md`·`glossary.md`·`schema-management.md`·`.claude/agents/sdd-reviewer.md`: `SpaceManage.viewableSpace` → `CommonSQL.viewableSpace`, `MarkdownWiki.xml` → `WeWikiDEM`·`MarkdownWikiDQM`.
- `99_toolchain/layering/README.md`, `regression_verification.md` F49: 84건, `diff -ri`.
- 대장 R-091 진행 이력, 88의 02_plan·03_build 헤더 `이후 변경`, `code-index.md` 다시 만듦.

## 겪은 문제
- **응답 비교가 처음에 달랐다.** 관리자 회원 목록의 방문 수와 마지막 방문 시각은 `snapshot.sh`가 로그인할 때마다 바뀐다. 태그 목록은 대소문자만 다른 태그(`XSS`·`xss`) 중 하나를 MySQL이 임의로 고른다(`GROUP BY`, 콜레이션이 대소문자 무시). 두 번 저장한 "바꾸기 전"끼리도 달라서 코드 탓이 아니다. 방문 값을 가리고 `diff -ri`로 비교한다.
- `/api/wikis/{idx}/move/parents`는 `spaceIdx`가 없으면 400이라 주소에 붙였다.
- `mybatis-config.xml`은 CRLF인데 Git Bash `grep`이 CR을 보여 주지 않아 `sed` 삽입 위치를 못 찾았다. 줄 끝 `\r$`로 맞추고 CRLF로 넣었다. `SpacePermissionServiceTest`는 `sed -i`로 LF가 되어 `sed -b`로 되돌렸다.
- 권한 행렬(F16)의 "위키 상태 API(없는 위키)"가 기대 404·실제 400이었다. R-077(76, `bbd4a10`)이 보호 코드에서 `2`(잠금)를 빼서 상태 값 검사가 위키 존재 확인보다 먼저 400을 낸다. 89와 관계없는 예전 결과라 시험이 유효한 상태 값 `"1"`을 보내게 고쳤다.
- **브라우저 단계를 시드 DB 하나에서 잇달아 돌리니 FAIL 17건**이 나왔다. 실패한 단계를 하나씩 새 시드에서 다시 돌려 89와 관계없는 원인 두 가지로 나눴다.
  - 단계끼리 데이터가 겹침: `dashboard`가 회원과 관리자를 인맥으로 만들어 `myinfo`의 "나도 추가" 단추가 없음, `markdown`이 공간 1에 만든 위키 때문에 `spaces` 트리 첫 페이지가 밀림. 단독으로는 통과한다.
  - 스크립트가 그 뒤 화면·데이터 변경을 따라가지 못함: 회원 닉네임을 `사용자`로 가정(시드는 `tester`, 85 검증에도 아이디 찾기 404로 남아 있음), R-077이 없앤 상태 `2`, R-082가 더한 "`… 수정`" 링크(이름 부분 일치로 두 개가 잡힘), R-081이 처음에 접어 둔 하위 문서. 스크립트를 고쳐 다시 돌렸다.
  - `wikimove`는 회원이 고칠 수 있는 다른 공간이 있어야 해서 예전 검증(65~67)처럼 개발 DB에서 돌렸다.
- 시드 DB를 만들 때 앱 로그의 예전 `Started TasWikiApplication`을 보고 너무 일찍 덤프했다. 테이블이 생기고 `/actuator/health`가 UP일 때까지 기다린 뒤 다시 덤프했다.
