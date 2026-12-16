# 92. 기능 패키지마다 계층 폴더(svc·impl·biz·dao·vo) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-092 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-16) |
| 상태 | 완료 (2026-12-16) |
| 선행 작업 | `88`~`91`(R-091 표준 계층 구조) |
| 작성일 | 2026-12-16 |
| 구현 기록 | `03_build/03_architecture/92-layering-packages.md` |
| 검증 기록 | `04_verify/03_architecture/92-layering-packages.md` |

## 목표
기능 패키지마다 계층 폴더를 두고 파일을 옮긴다: `svc`(SVC) 아래 `impl`(SVCImpl), `biz`(BIZ) 아래 `dao`(DEM·DQM 매퍼) 아래 `vo`(VO). 표준 구조에 익숙한 사람이 폴더만 보고 계층을 찾게 한다. 클래스 이름·로직·SQL 본문·API는 바꾸지 않는다. `ltis-tas-wiki` 브랜치에서만 한다.

## 결정 (2026-12-16, 사용자)
- 폴더 이름은 소문자(`svc`, `svc/impl`, `biz`, `biz/dao`, `biz/dao/vo`). Windows는 폴더 대소문자를 가리지 않아 대문자 패키지는 git·빌드에서 문제가 나기 쉽다.
- 여러 기능이 함께 쓰는 테이블 매퍼(DEM)·엔티티·열거형·공통 VO는 공통 패키지 `web/common/biz/dao`·`web/common/biz/dao/vo`. 한 기능만 쓰는 VO는 그 기능의 `biz/dao/vo`.
- 매퍼 XML은 인터페이스 옆(resources의 같은 패키지 경로).

## 조사 결과
- SVC·SVCImpl·BIZ·DQM이 기능 폴더 하나에 섞여 있고(`web/space/view` 등), 일부 기능은 옛 `service`·`dao` 하위 폴더를 쓴다(`web/login/service`·`web/login/dao`, `web/user/service`·`web/user/dao`, `web/main/service`·`web/main/dao`, `web/space/dao`, `admin/service`, `web/wiki/common/service`, `web/wiki/parser/service`).
- 테이블 매퍼 27개와 엔티티·열거형 41개가 `web/domain`, 공통 VO가 `web/vo`, 매퍼 XML 45개가 `resources/com/ltis/taswiki/sql`.
- 패키지에 기대는 곳: 매퍼 스캔(`applicationContext-jdbc.xml`, `basePackage=com.ltis.taswiki` + `@Mapper`: 그대로 됨), 컴포넌트 스캔(`com.ltis.taswiki`: 그대로 됨), `mybatis-config.xml`(별칭의 클래스 이름, 매퍼 XML 경로), 매퍼 XML(namespace, `resultType`·`parameterType`의 클래스 이름), `LayeringRuleTest`(SQL 폴더 경로), 모든 자바 import. 자체 ORM은 패키지를 찾지 않고 클래스로 쓴다. 문장 이름을 문자열로 부르는 코드는 없다.
- 변환기(`converter/pom.xml`)가 `web/wiki/markdown`의 렌더러 파일 4개를 경로로 컴파일한다 → 옮기지 않는다.

## 범위 (대응표는 스크립트로 만듦: 자바 173, XML 45, 테스트 19)
1. 기능 폴더(옛 `service`·`dao` 하위 폴더는 부모 기능으로 합침)마다 `svc`·`svc/impl`·`biz`·`biz/dao`로 SVC·SVCImpl·BIZ·DQM을 옮긴다. 기능의 VO 성격 파일(`PostForm`·`SpaceForm`·`WikiTree`·`WikiDraft`)은 `biz/dao/vo`.
2. `web/domain`: DEM → `web/common/biz/dao`, 엔티티·열거형·값 → `web/common/biz/dao/vo`. `VisitCounter`(방문 수 집계 업무)는 `web/main/biz`.
3. `web/vo`: 한 기능만 쓰는 `ProfileVo` → `web/user/biz/dao/vo`, 나머지 → `web/common/biz/dao/vo`.
4. 매퍼 XML → 인터페이스와 같은 resources 경로(`CommonSQL.xml`은 `web/common/biz/dao`). `mybatis-config.xml`의 경로·별칭 클래스 이름.
5. 옮긴 클래스의 `XxxTest`(19개)는 그 클래스의 새 패키지로.
6. 새 패키지마다 `package-info.java`(R-072), 비게 된 옛 패키지(`web/domain`·`web/vo`·`web/*/dao`·`web/*/service` 일부·`admin/service`)는 지운다.
7. `LayeringRuleTest`: 매퍼 XML을 인터페이스 옆에서 찾고, 새 검사 "계층마다 정한 폴더에 있다"(SVC는 `.svc`, SVCImpl은 `.svc.impl`, BIZ는 `.biz`, 매퍼는 `.biz.dao`).
8. 그대로: 컨트롤러(`api`·`api/admin` 등), API 응답 VO(`api/*Vo`, 컨트롤러 계층의 응답 객체), 공통 서비스(`PasswordService`·`SpacePermissionService`·`RestrictIpService` 등), 자체 ORM(`web/common/dao`·`web/common/service`), 렌더러 4개.
9. 문서: 규칙 문서(패키지 배치 절), CLAUDE.md, 용어집, runtime-architecture, 기능 지도, 코드 목록, 대장.

## 방법
- 스크립트로 `git mv`(이력 유지)하고 `package` 줄·import·완전한 클래스 이름(자바·XML·설정)을 새 이름으로 바꾼다. 같은 패키지라 import 없이 쓰던 클래스가 다른 패키지로 갈리면 import를 더한다. 줄바꿈은 파일마다 그대로.
- 패키지 전용(package-private) 접근이 갈리면 컴파일 오류로 찾아 고친다.

## 검증 계획
- B4(단위 테스트, `LayeringRuleTest`·`MybatisConfigTest`), B1·B2(기동, 매퍼·빈 오류 없음), B3(옛 패키지 이름 참조 0).
- F49: 조회 응답 84건을 옮기기 전(두 번 저장해 서로 같음)과 비교.
- 쓰기 경로: 매퍼 namespace가 바뀌므로 시드 DB에서 권한 행렬(F16)과 쓰기가 있는 브라우저 단계를 돌린다.
- 배포하지 않음.

## 체크리스트
- [x] 대응표·옮기기·참조 고치기
- [x] 컴파일·패키지 전용 접근
- [x] package-info·LayeringRuleTest
- [x] 문서·코드 목록·작업 목록
- [x] B4·B1·B2·B3·F49·F16·브라우저
