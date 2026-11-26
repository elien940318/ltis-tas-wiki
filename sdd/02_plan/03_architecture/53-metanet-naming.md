# 53. 원본 이름(GLiDER)을 metanet으로 바꾸기 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-032 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-11-26) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `08-rename-package`(R-012, 패키지만 바꿈), `34-wiki-list-screens`(R-049 원본 홍보 자료 제거) |
| 작성일 | 2026-11-26 |
| 구현 기록 | `03_build/03_architecture/53-metanet-naming.md` |
| 검증 기록 | `04_verify/03_architecture/53-metanet-naming.md` |

## 사용자 요구와 결정 (2026-11-26)
- 요구: 원본 프로젝트의 "GLiDER" 표기를 "metanet"으로 바꾼다. 카멜 표기 등에서는 대소문자를 알맞게 섞는다(`Metanet`).
- 결정 3가지
  - 범위: **현재 코드·설정·문서만** 바꾼다. 끝난 작업 기록(02_plan·03_build·04_verify), 이미 커밋한 Flyway 파일(체크섬), git 이력은 그대로 둔다.
  - **옛 위키 문법을 가리키는 값은 그대로 둔다**: 문서 형식 값 `'GLIDER'`, 변환기 백업 테이블 `WE_GLIDER_BACKUP`, 변환기 `GliderToMarkdown`, 화면의 옛 형식 처리(`GliderSource` 등). DB 이름 `glider`도 그대로 둔다.
  - **원본 출처 표기는 그대로 둔다**: `license.txt`의 원 저작권 고지(GPL-3.0), 원본 저장소·패키지(`org.gliderwiki`) 기록, 원본 참고 ERD(`legacy-db`), R-049 같은 원본 자료 이야기, 옛 하드코딩 키 값 `gliderWikiUser`를 적은 주석.
- R-032(클래스 이름·DB 이름 변경, 새 이름 미정)는 클래스 이름을 metanet으로 정한 것으로 기록한다. DB 이름은 사용자 결정으로 바꾸지 않는다.

## 조사 결과
- 추적 파일 약 190개에 GLiDER 계열 표기가 있다. 위 결정으로 바꿀 것만 남기면 다음과 같다.
  - 자바 클래스 12개
    - `framework/exception`: `GliderwikiException`, `GliderwikiHandlerExceptionResolver`.
    - `web/system/security`: `GliderAuthorityType`, `GliderwikiAccessDeniedHandler`, `GliderwikiAuthenticationProvider`, `GliderwikiLogoutHandler`, `GliderwikiSecurityExpressionRoot`, `GliderwikiUserDetailService`, `GliderwikiUserDetails`, `GliderwikiWebSecurityExpressionHandler`.
    - 테스트: `GliderwikiExceptionTest`, `GliderwikiHandlerExceptionResolverTest`.
  - 이 클래스를 쓰는 코드와 XML 설정: 빈 `gliderwikiLogoutHandler`, 클래스 이름, `AuthenticationUtils.getGliderwikiUser`.
  - 주석 `@Project : GLider Wiki`(1곳).
  - 화면에 보이는 원본 기본 데이터(V1이 넣음): 기본 공간 설명 "GLiDER™ Wiki 기본 공간입니다. 글라이더 위키의 …", 기본 그룹 설명 "글라이더 위키 기본 그룹(삭제불가) ".
  - 지금 상태 문서(`runtime-architecture.md`, `api-conventions.md`, 대장)의 클래스 이름 언급.
- 화면(`frontend/`)과 변환기(`converter/`)에 남은 표기는 모두 옛 형식(`GLIDER`) 처리라 그대로 둔다.

## 범위
- 클래스 12개 파일 이름을 바꾼다(`git mv`): `Gliderwiki*` → `Metanet*`, `GliderAuthorityType` → `MetanetAuthorityType`. `src/main/java`·`src/test/java`·`src/main/resources`(Flyway 제외)의 식별자와 빈 이름을 같이 바꾼다(`Gliderwiki` → `Metanet`, `gliderwiki` → `metanet`). 프로젝트 주석은 `metanet Wiki`로 바꾼다.
- `V13__metanet_default_texts.sql`: 기본 공간·기본 그룹 설명이 원래 문구 그대로인 행만 metanet 문구로 바꾼다(관리자가 고친 값은 그대로).
- 문서: `runtime-architecture.md`·`api-conventions.md`의 클래스 이름, 대장 R-032(진행·결정), `schema-management.md`(V13), 회귀(F38).

## 완료 기준
- 위 범위에 Gliderwiki·GliderAuthorityType·GLider Wiki 표기가 없다. 그대로 두기로 한 값은 그대로다.
- 기본 공간·그룹 설명이 metanet 문구로 보인다.
- 검증 결과: B4 실패 0, 권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0, 운영 확인 `!!` 0, 변환기 빌드 통과.

## 회귀 범위
- B1·B2·B3·B4, S4, F11·F12·F15·F16(보안 클래스 이름 변경: 로그인·로그아웃·접근 거부·권한 식), F13, F20, F36, 새 F38.
- 배포하지 않는다.

## 실행 체크리스트
- [x] 클래스·설정 이름 바꾸기
- [x] V13 기본 문구
- [x] 문서
- [x] 검증
- [x] 기록·커밋·푸시
