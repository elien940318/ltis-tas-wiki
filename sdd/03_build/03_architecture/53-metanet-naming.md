# 53. 원본 이름(GLiDER)을 metanet으로 바꾸기 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-032 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `08-rename-package`, `34-wiki-list-screens` |
| 계획 | `02_plan/03_architecture/53-metanet-naming.md` |
| 검증 | `04_verify/03_architecture/53-metanet-naming.md` |
| 날짜 | 2026-11-26 |

## 결과 요약
사용자 결정 범위(현재 코드·설정·문서)에서 원본 이름을 metanet으로 바꿨다.
- 원본 이름이 붙은 자바 클래스 12개를 `Metanet*`으로 바꿨다.
- 화면에 보이는 원본 기본 문구 2개를 V13으로 바꿨다.
- 옛 위키 문법을 가리키는 값, DB 이름, 원본 출처 표기는 사용자 결정대로 그대로다.

## 바꾼 것
| 대상 | 내용 |
|---|---|
| 클래스(파일 이름 `git mv`) | `framework/exception`: `MetanetException`, `MetanetHandlerExceptionResolver`. `web/system/security`: `MetanetAuthorityType`, `MetanetAccessDeniedHandler`, `MetanetAuthenticationProvider`, `MetanetLogoutHandler`, `MetanetSecurityExpressionRoot`, `MetanetUserDetailService`, `MetanetUserDetails`, `MetanetWebSecurityExpressionHandler`. 테스트: `MetanetExceptionTest`, `MetanetHandlerExceptionResolverTest` |
| 식별자·설정(28개 파일) | `src/main/java`·`src/test/java`·`src/main/resources`(Flyway 제외)에서 `Gliderwiki` → `Metanet`, `gliderwiki` → `metanet`, `GliderAuthorityType` → `MetanetAuthorityType`. 빈 `metanetLogoutHandler`(보안 XML 두 곳), `AuthenticationUtils.getMetanetUser`, 지역 변수 `metanetException`. 주석 `@Project : GLider Wiki` → `metanet Wiki` |
| `db/migration/V13__metanet_default_texts.sql`(새) | 기본 공간 설명 → "metanet 위키 기본 공간입니다. metanet 위키의 …", 기본 그룹 설명 → "metanet 위키 기본 그룹(삭제불가)". 원래 문구 그대로인 행만 바꾼다(관리자가 고친 값은 그대로) |
| 문서 | `runtime-architecture.md`(패키지·클래스 이름 줄, 승인 대기 로그인, 화면 예외 처리 등의 클래스 이름), `api-conventions.md`, `04_verify/10_test/README.md`(테스트 클래스 목록), `schema-management.md`(V13), 대장 R-032(결정·진행), 회귀 F38 |

## 그대로 둔 것 (사용자 결정)
- 옛 위키 문법을 가리키는 값
  - 문서 형식 `'GLIDER'`(DB·API·화면의 `GliderSource` 등), `WE_GLIDER_BACKUP`.
  - 변환기 `GliderToMarkdown`·`converter/` 전체, 화면 문구 "옛 형식(GLIDER)".
- DB 이름 `glider`(`application.yml`, compose, `.env.example`, README).
- 원본 출처 표기
  - `license.txt`의 원 저작권 고지(GPL-3.0), README의 `org.gliderwiki` 변경 기록.
  - `sdd/01_planning/04_data/legacy-db`(원본 ERD).
  - 대장의 R-049·R-032 설명.
  - 옛 하드코딩 키 값 `gliderWikiUser`를 적은 주석(그 값 자체가 사실 기록).
- 끝난 작업 기록(02_plan·03_build·04_verify), 커밋한 Flyway(V1·V3·V5·V6·V12 등), git 이력.
- 시험 도구 `wikilist/api.sh`가 원본 홍보 문구(GLiDER 등)가 없는지 찾는 줄(시험 값).

## 메모
- 단위 테스트 수는 그대로다(153). 이름만 바뀌었다.
