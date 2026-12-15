# 89. 서비스·데이터 계층 표준 구조: 데이터 계층(DAO → DEM·DQM) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-15) |
| 상태 | 완료 (2026-12-15) |
| 선행 작업 | `88-layering-foundation`(규칙·매퍼 스캔·이름 규칙 테스트·응답 비교 도구·대시보드 시범) |
| 작성일 | 2026-12-15 |
| 구현 기록 | `03_build/03_architecture/89-layering-data-mappers.md` |
| 검증 기록 | `04_verify/03_architecture/89-layering-data-mappers.md` |
| 이후 변경 | 90-layering-service-svc-biz(89가 DEM·DQM을 부르게 고친 서비스 28개가 BIZ로 이름이 바뀌고 SVC·SVCImpl이 생김, 서비스 테스트 이름 `XxxBIZTest`), 91-layering-cleanup(89가 남긴 쓰지 않는 MyBatis 별칭 9개·VO 3개를 지우고 옛 문 이름 주석을 고침) |

## 목표
남은 DAO 클래스를 모두 `@Mapper` 인터페이스(테이블 이름 DEM, 업무 이름 DQM)로 바꾸고, SQL XML을 인터페이스마다 하나씩(`sql/<인터페이스 이름>.xml`) 나눈다. 서비스는 그대로 두고 DAO 대신 DEM·DQM을 부른다(서비스를 BIZ·SVC로 나누는 일은 90).

## 조사 결과
- DAO류 26개 클래스(인터페이스 포함 33개 파일), 옛 XML 18개 176문. 쓰는 서비스 30여 개, 테스트 7개(`AccountServiceTest`·`AdminContentServiceTest`·`AdminMemberServiceTest`·`AccessControlServiceTest`·`MenuManageServiceTest`·`MyInfoServiceTest`·`SpacePermissionServiceTest`·`WikiMoveServiceTest`).
- 옛 문장 id는 namespace를 붙인 이름(`SpaceView.spaces`)이다. 새 XML은 namespace가 인터페이스 전체 이름이라 id에 점을 쓸 수 없다(MyBatis 규칙) → id는 메서드 이름.
- 여러 XML이 쓰는 조각 `SpaceManage.viewableSpace`(R-043)를 17곳에서 `refid`로 부른다(대시보드 포함). 다른 조각(`AdminContent`·`AdminMember`·`AdminSystem`의 컬럼 목록, `SpaceView.granted`, `WikiList.itemColumns`)은 같은 파일의 조회문만 쓴다.
- DAO 안의 로직: 여러 문장 묶음(`MarkdownWikiDao.insertWiki` 삽입 후 자기 부모 지정, `AdminMemberDao.addGroupUser` 활성 확인·되살리기·삽입, `SpaceSettingsDao.replaceRows`·`saveImage`, `MyInfoDao.updateProfile`, `WikiMoveDao.moveSpaceRows`), 파라미터 Map 만들기, 생성 키 꺼내기, `COUNT` → `boolean`·null → 0 변환.
- 부르는 곳이 없는 코드: 태그 서비스 체인(`TagController`가 쓰지 않는 `TagService`·`TagServiceImpl`·`TagDao`·`TagDaoImpl`, 문장 4개, 그중 `getSpaceIdxByWikiIdx`는 XML에 문장도 없음), `MenuDao`·`MenuDaoImpl`, 빈 `UserActionDao`·`UserActionDaoImpl`, `MainService.getMyActionList`, `CommonService.getWikiSearchList`, `SpaceDao.getSpaceInfo`·`getGroupParticipant`·`getUserParticipant`와 `SpaceInfoVo`(이미 `[지울 후보]`), `WikiFunctionDao.updateWikiByUser`(문장 없음), XML에만 있는 `MainManage.getCurrentWikiList`·`MemberManage.insertUser`·`getUserMaxIdx`·`insertProfile`.
- `AutowiredSqlSessionDaoSupport`는 자체 ORM(`EntityDaoImpl`)도 상속한다 → 88 계획의 "89에서 삭제"와 달리 **남긴다**(ORM을 바꾸는 작업 때 함께 정리).

## 바꾸는 규칙
1. **조회(SELECT)** → 옛 DAO 이름을 딴 업무 DQM(`SpaceViewDao` → `SpaceViewDQM`), 옛 DAO 패키지에 둔다. `FOR UPDATE` 잠금 조회도 DQM.
2. **등록·수정·삭제** → 대상 테이블의 DEM(`WE_SPACE_USER` → `WeSpaceUserDEM`). 여러 기능이 같은 테이블을 쓰므로 도메인 클래스와 같은 패키지 `web/domain`에 둔다(`WeWiki` 옆에 `WeWikiDEM`).
3. 메서드 이름은 옛 DAO 메서드 이름 그대로(호출 코드 변경을 줄임). 한 DEM에서 이름이 겹치면 뒤의 것을 바꾼다(`WikiMove.shiftOrders` → `WeWikiDEM.shiftOrdersBy`). 규칙 문서의 "DEM은 insert·update·delete·select로 시작" 규칙은 새로 만드는 메서드에만 적용한다고 고친다.
4. 파라미터: 서비스가 Map을 넘기던 문장과 생성 키를 받는 insert는 `Map<String, Object>` 하나, DAO가 인자로 Map을 만들던 문장은 같은 키 이름의 `@Param`, 단일 값·도메인 객체는 그대로. `@Param`으로 바꾼 문장은 `parameterType`을 지운다. SQL 본문은 바꾸지 않는다.
5. 공통 조각은 `sql/CommonSQL.xml`(namespace `CommonSQL`, id `viewableSpace`)로 옮기고 `refid="CommonSQL.viewableSpace"`로 부른다. 다른 조각은 쓰는 DQM XML로 옮기고 id를 짧게(`granted`, `itemColumns`).
6. DAO 안의 로직(여러 문장 묶음·Map 만들기·변환)은 부르는 서비스로 옮긴다(90에서 BIZ가 된다).
7. 부르는 곳이 없는 코드와 문장은 지운다(위 목록).
8. 이름 규칙 테스트에 "SQL 폴더의 XML은 매퍼 인터페이스 이름이거나 `CommonSQL.xml`" 검사를 더한다(옛 XML이 남지 않게).

## 범위
- 매퍼 인터페이스: DQM 16개(Account·AdminContent·AdminMember·AdminSystem·Login·Main·MarkdownWiki·MyInfo·SpaceBoard·Space·SpaceSettings·SpaceView·UserFavor·WikiDelete·WikiList·WikiMove), DEM 27개(`WE_SPACE`·`WE_WIKI`·`WE_WIKI_TAG`·`WE_PROFILE`·`WE_USER`·`WE_GROUP_INFO`·`WE_GROUP_USER`·`WE_MENU`·`WE_ACCESS`·`WE_FAVORITE`·`WE_ADD_FRIEND`·`WE_WIKI_FILE`·`WE_FILE`·`WE_TEMPLATE`·`WE_BBS`·`WE_BBS_COMMENT`·`WE_SPACE_GROUP`·`WE_SPACE_USER`·`WE_SPACE_IMAGE`·`WE_SPACE_JOIN`·`WE_WIKI_BAK`·`WE_WIKI_LINK`·`WE_WIKI_SUMMARY`·`WE_WIKI_NOTE`·`WE_WIKI_AGREE`·`WE_WIKI_LOG`·`WE_ALARM_INFO`)와 XML, `mybatis-config.xml` 등록.
- 옛 DAO·XML 삭제, 서비스 수정, 테스트의 가짜 DAO를 매퍼 인터페이스 가짜로.
- 문서: 규칙 문서(메서드 이름·DEM 위치·공통 조각·옛 DAO → 새 매퍼 대응표), CLAUDE.md·runtime-architecture의 `SpaceManage.viewableSpace` 이름, code-map 해당 행, code-index, 대장, 88 헤더 `이후 변경`.

## 범위 밖
- 서비스를 BIZ·SVC·SVCImpl로 나누기(90), 자체 ORM(`EntityService`), SQL 본문, API 주소·응답.

## 완료 기준
- `src/main`·`src/test`에 `AutowiredSqlSessionDaoSupport`를 상속한 DAO가 ORM(`EntityDaoImpl`) 말고 없다. `getSqlSession()` 호출이 ORM 밖에 없다.
- `sql/`의 XML이 매퍼 인터페이스 이름 XML과 `CommonSQL.xml`뿐이다(`LayeringRuleTest`).
- 조회 API 응답 84건이 바꾸기 전과 같다(`snapshot.sh`, `diff -ri` SAME).
- B4 실패 0(자바 건수는 지운·더한 테스트만큼 바뀜, 화면 167건 그대로), B1·B2(기동 중 매퍼 오류 없음), B3(옛 DAO 이름·옛 namespace 참조 없음).
- 쓰기 경로: 브라우저 회귀(위키 작성·수정·하위 글·이동·삭제, 첨부, 서식, 공간 만들기·설정·가입, 게시판, 내 정보·인맥, 관리자 회원·그룹·메뉴·접근 IP·공간·위키) FAIL 0, 권한 행렬(F16) 통과.

## 회귀 범위
- B1·B2·B3·B4, F49(응답 비교), 브라우저 단계 전체(쓰기 경로가 넓게 바뀌므로), F16 권한 행렬. 시드 DB에서 실행하고 개발 DB는 백업·복원한다.
- 배포하지 않는다.

## 실행 체크리스트
- [x] 바꾸기 전 응답 저장(84건, 두 번 저장해 같음)
- [x] XML 나누기(생성 스크립트), 매퍼 인터페이스
- [x] 서비스 수정, 옛 DAO·XML·죽은 코드 삭제
- [x] 테스트 수정, 이름 규칙 테스트 보강
- [x] 검증(B1·B2·B3·B4·응답 비교·브라우저·권한)
- [x] 문서·작업 목록
- [x] 커밋·푸시(`ltis-tas-wiki` 브랜치)
