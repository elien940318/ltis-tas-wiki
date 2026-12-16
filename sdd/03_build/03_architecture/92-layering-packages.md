# 92. 기능 패키지마다 계층 폴더(svc·impl·biz·dao·vo) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-092 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `88`~`91`(R-091) |
| 계획 | `02_plan/03_architecture/92-layering-packages.md` |
| 검증 | `04_verify/03_architecture/92-layering-packages.md` |
| 날짜 | 2026-12-16 |

## 결과 요약
- 기능 패키지 20곳(공통 `web/common` 빼고)마다 `svc`·`svc/impl`·`biz`·`biz/dao`(필요하면 `biz/dao/vo`)를 두고 SVC 24·SVCImpl 24·BIZ 29·DQM 17을 옮겼다. 옛 `service`·`dao` 하위 폴더를 쓰던 기능(`web/login`·`web/main`·`web/user`·`web/space`·`admin`·`web/wiki/common`·`web/wiki/parser`)은 부모 기능 패키지로 합쳤다.
- 공통 패키지: `web/common/biz/dao`에 테이블 매퍼(DEM) 27개, `web/common/biz/dao/vo`에 옛 `web/domain`의 엔티티·열거형·값과 옛 `web/vo`의 공통 VO(46개). 한 기능만 쓰는 `ProfileVo`는 `web/user/biz/dao/vo`, 방문 수 집계 `VisitCounter`는 `web/main/biz`.
- 매퍼 XML 45개를 인터페이스 옆(resources 같은 경로)으로 옮겼다. `CommonSQL.xml`은 `web/common/biz/dao`.
- 클래스 이름·메서드·SQL 본문·API는 그대로다. 조회 응답 84건이 옮기기 전과 같다(검증 기록).

## 바꾼 것
| 대상 | 내용 |
|---|---|
| 옮기기(`git mv`, 이력 유지) | 스크립트가 만든 대응표대로 자바 173·XML 45·테스트 19. `package` 줄, 모든 자바·XML·설정의 완전한 클래스 이름(import, namespace, `resultType`·`parameterType`, `mybatis-config.xml` 별칭), `mybatis-config.xml`의 매퍼 경로를 새 이름으로. 같은 패키지라 import 없이 쓰던 클래스가 갈리면 import를 더했다(자바 255·설정 45 파일) |
| 패키지 전용 접근 | `SpaceForm.clean`(옮긴 뒤 `SpaceSettingsBIZ`가 다른 패키지) → `public`. BIZ의 패키지 전용 메서드를 시험하는 `SpaceBoardTest`·`SpaceSettingsTest`는 `…/biz`로 옮기고, `PasswordServiceTest`의 `LoginBIZ.maskUserId` 시험 1건은 새 `LoginBIZTest`(`web/login/biz`)로 옮겼다 |
| `package-info.java` | 새 패키지 77개에 "기능: 계층" 한 줄 설명(R-072). 비게 된 옛 패키지 10개(`web/domain`·`web/vo`·`admin/service`·`web/login/dao`·`web/main/dao`·`web/main/service`·`web/space/dao`·`web/user/dao`·`web/user/service`·`web/wiki/parser/service`)는 지웠다. 공통 서비스만 남은 `web/login/service`·`web/wiki/common/service`의 설명을 고쳤다 |
| 주석 | 매퍼 인터페이스 43개의 "SQL은 `sql/X.xml`"을 "`X.xml`(resources 같은 경로)"로, `CommonSQL.xml` 경로, `applicationContext-jdbc.xml`의 매퍼 스캔 주석 |
| `LayeringRuleTest` | 매퍼 XML을 인터페이스 옆에서 찾는다. `SQL_폴더의_XML은…` → `앱_패키지의_XML은_인터페이스_옆_매퍼이거나_공통_조각이다`(`biz/dao`·DEM·DQM 이름의 XML만, 메시지·보안 설정 XML은 제외). SVC의 구현을 `svc.impl`에서 찾게 고침. 새 검사 `계층마다_정한_폴더에_있다`(SVC `.svc`, SVCImpl `.svc.impl`, BIZ `.biz`, 매퍼 `.biz.dao`, SVC·SVCImpl의 짝 BIZ가 같은 기능의 `biz`) |
| 코드 목록 도구 | `build_codemap.py`가 매퍼 XML을 `sql/` 대신 앱 패키지 아래 `…/biz/dao/*.xml`에서 모은다(이름은 경로) |

## 그대로 둔 것
- 컨트롤러(`api`·`api/admin` 등), API 응답 VO(`api/*Vo`, 컨트롤러 계층의 응답 객체), 공통 서비스(`PasswordService`·`SpacePermissionService`·`RestrictIpService` 등), 자체 ORM(`web/common/dao`·`web/common/service`).
- 옛 문서 변환기(`converter/pom.xml`)가 경로로 컴파일하는 `web/wiki/markdown`의 `MarkdownRenderer`·`MarkdownHtmlPolicy`·`RenderedMarkdown`·`MarkdownTooLongException`.
- 매퍼 스캔(`basePackage=com.ltis.taswiki` + `@Mapper`)과 컴포넌트 스캔(`com.ltis.taswiki`)은 패키지가 바뀌어도 그대로 찾는다.

## 문서
- `application-layering.md`: 새 절 "패키지 배치(R-092)", 호출 흐름·구성 요소의 XML 위치, 표준과 다른 점(패키지 행은 이제 같음, DVO 위치).
- CLAUDE.md(R-091 규칙에 폴더·XML 위치, B4 기준선 190), README(숫자, 계층 행), 용어집(계층 폴더, 매퍼·`viewableSpace` 위치), 기능 지도(XML 위치), runtime-architecture 갱신일, `04_verify/10_test/README.md`(B4 기준선, 테스트 클래스 43개), `code-index.md` 다시 만듦(클래스 303, 매퍼 45).
- 대장 R-092 등록·완료와 이력.

## 겪은 문제
- 스크립트가 클래스 이름이 Javadoc에만 나오는 `package-info.java` 18개에도 import를 더했다(컴파일은 되지만 불필요) → 지웠다.
- 첫 B4에서 `LayeringRuleTest.SVC는_인터페이스이고_SVCImpl은_그것을_구현한_Service다`가 실패했다(SVC와 같은 패키지에서 구현을 찾음) → `svc.impl`에서 찾게 고쳤다.
- 코드 목록 도구가 없어진 `sql/` 폴더를 읽다가 멈췄다 → 도구를 고쳤다.
