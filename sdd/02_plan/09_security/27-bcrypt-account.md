# 27. 비밀번호 BCrypt 전환과 자체 계정 정리 (6단계) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-018, R-034 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `40-my-info-screens`(비밀번호 변경 화면·저장을 React `/app/my/password`·`POST /api/me/password`로, 강제 변경 인터셉터의 허용 목록·이동 주소), `41-login-join-screens`(가입을 `POST /api/account/join`으로: 서버가 길이·중복 검사, 로그인 화면 React), `45-admin-member-screens`(비밀번호 초기화를 React 회원 관리 창과 `POST /api/admin/users/{회원}/password-reset`으로, 엑셀 일괄 등록(초기 비밀번호) 삭제) |
| 로드맵 | 6단계. 5단계(Spring Boot 2.7.18, Flyway) 다음 |
| 상태 | 완료 (2026-11-24) |
| 작성일 | 2026-11-24 |
| 선행 작업 | `24-spring-boot`(Flyway 기준선 V1, 개발 계정 `R__dev_seed.sql`) |
| 구현 기록 | `03_build/09_security/27-bcrypt-account.md` |
| 검증 기록 | `04_verify/09_security/27-bcrypt-account.md` |

## 배경
비밀번호는 회원마다 만든 키(`WE_USER_KEY`, 128자)로 `PBEWithMD5AndDES`(고정 salt) 암호화해 저장한다. 키가 같은 행에 있어서 DB를 읽을 수 있으면 모든 비밀번호를 평문으로 되돌릴 수 있다. 메일 기능이 없어서(R-033) 비밀번호를 잊은 회원을 도울 방법도 없다. 로드맵 7장의 6단계 미결 사항은 2026-11-24 사용자가 정했다(아래 "결정"의 아이디 형식·변경 강제·다른 환경 계정).

## 조사 결과 (2026-11-24)
- 비밀번호를 다루는 곳(모두 `LoginService.getEncryptPassword(키, 평문)`로 암호화해 문자열 비교)
  - 가입 `LoginController.registUser`(키 생성), 로그인 `UserIdPasswordAuthenticationService.login`, 프로필 변경 `UserProfileServiceImpl.updateUserProfile`, 탈퇴 `MyInfoController.updateAwayUser`, 아이디 찾기 `LoginServiceImpl.findUserId`(닉네임 + 비밀번호), 초기 관리자 `InitialAdminCreator`(`SecretKeyPBECipher.setUserPassword`)
  - 관리자 회원 일괄 등록(엑셀) `MemberManage.insertUser`: 키와 암호문(`'1111'`)이 SQL에 고정
  - 탈퇴 `MemberManage.updateAwayUser`: 키·비밀번호를 `''`로
- 세션 객체 `MemberSessionVo`(`MemberManage.getRowWeUserById`)에 **비밀번호 암호문과 키가 담겨** 로그인 동안 세션에 남는다.
- **자동 로그인(remember-me) 쿠키를 위조할 수 있다**: 보안 XML `<remember-me key="gliderWikiUser">`(키 하드코딩), 쿠키 서명에 들어가는 `UserDetails.getPassword()`가 모든 회원 같은 상수(`GliderwikiUserDetailService.BLANK_PASSWORD = "PASSWORD"`). 서명이 `md5(아이디:만료:PASSWORD:gliderWikiUser)`라서 아이디만 알면 관리자 쿠키도 만들 수 있다. 비밀번호를 바꿔도 쿠키가 무효가 되지 않는다.
- 스키마: `WE_USER_PWD VARCHAR(50) NOT NULL`(BCrypt `{bcrypt}` 접두사 포함 68자가 들어가지 않음), `WE_USER_KEY VARCHAR(300) NOT NULL`, `WE_PROFILE.WE_USER_EMAIL VARCHAR(50)`(가입할 때 아이디를 넣음, "아이디가 이메일").
- 아이디: 가입 화면 `join.jsp`의 `emailCheck`(이메일 형식만), 서버 검사 없음. 로그인은 아이디를 소문자로 바꿔 조회한다(가입은 그대로 저장 → 대문자 아이디는 로그인할 수 없음). 아이디 찾기의 가리기(`split("@")`)는 `@`가 없으면 예외.
- `SecretKeyPBECipher` 사용처: `LoginServiceImpl`, `InitialAdminCreator`, `GlobalRequestAttributesInterceptor`(import만), 테스트 `SecretKeyPBECipherTest`(개발 계정 값 복호화). `we.active.key`(`config.properties`)는 비밀번호에 쓰이지 않는다(R-028).
- 개발·시험 데이터의 암호문: `docker/flyway-dev/R__dev_seed.sql`(키 `taswiki-local-dev-key`), `99_toolchain/permission/setup.sql`(회원 2의 키·암호문 복제).

## 결정
- **저장 방식**: Spring Security `DelegatingPasswordEncoder`(`PasswordEncoderFactories.createDelegatingPasswordEncoder()`, 기본 BCrypt, 값 `{bcrypt}$2a$10$…`). 보안 XML에 빈 `passwordEncoder`. 비밀번호를 만들고 비교하는 코드는 모두 이 빈을 쓴다. 저장 값이 비어 있으면(탈퇴 회원 등) 비교하지 않고 불일치.
- **기존 비밀번호 변환 — Flyway 자바 마이그레이션 `V2__bcrypt_passwords`**(스프링 빈, Boot가 Flyway에 넘김): `WE_USER_PWD`를 `VARCHAR(100)`으로 늘리고, 회원마다 키로 복호화해 BCrypt로 다시 저장한 뒤, `WE_USER_KEY`를 지우고 `WE_USER_PWD_RESET_YN CHAR(1) NOT NULL DEFAULT 'N'`(초기화 뒤 변경 필요)을 더한다. 복호화 코드는 이 마이그레이션 안에만 두고 `SecretKeyPBECipher`는 지운다. 비밀번호가 비었거나 복호화에 실패한 회원은 비밀번호를 비우고(로그인 불가, 관리자 초기화로 복구) 회원 번호만 로그에 남긴다. 사용자에게 재설정을 요구하지 않는다.
- **다른 환경의 계정**: 옮기지 않는다(사용자 결정, 나중에 사용자가 처리).
- **세션에서 비밀번호 빼기**: `MemberSessionVo`에서 `weUserPwd`·`weUserKey`를 지우고, 비밀번호 비교용 조회 `MemberManage.getLoginPassword`(탈퇴하지 않은 회원의 저장 값)를 따로 둔다. 대신 `weUserPwdResetYn`을 넣는다.
- **remember-me**: 키를 설정 `taswiki.security.remember-me-key`(환경 변수 `TASWIKI_REMEMBER_ME_KEY`)로. 없으면 기동할 때 무작위 키를 만들고 WARN(재시작하면 자동 로그인이 풀림). `UserDetails`의 비밀번호에 저장된 BCrypt 값을 넣어 비밀번호를 바꾸면 쿠키가 무효가 되게 한다(로그인 뒤 세션의 인증 객체에서는 Spring Security가 지운다).
- **아이디 형식**(사용자 결정: 정한 규칙 없음, 예상 형식 `meta_kcg_01`): 형식을 강제하지 않고 **허용 문자·길이만** 검사한다. 영문·숫자·`.`·`_`·`-`·`@`, 4~50자(`@`는 기존 이메일 아이디와 같은 모양을 허용하려고). 가입·중복 확인에서 서버도 검사하고 소문자로 저장한다. 프로필 이메일(`WE_USER_EMAIL`)은 아이디에 `@`가 있을 때만 채운다. 아이디 찾기의 가리기는 `@`가 없어도 동작하게.
- **관리자 비밀번호 초기화**(R-034): 회원 관리의 회원 상세에 "비밀번호 초기화" 버튼 → `POST /admin/user/resetPassword`(보안 설정 등급 9 + 컨트롤러 등급 확인, 승인 대기와 같은 방식). 12자 무작위 임시 비밀번호를 만들어 BCrypt로 저장하고 `WE_USER_PWD_RESET_YN='Y'`. 임시 비밀번호는 응답으로 한 번만 관리자 화면에 보이고 저장·로그하지 않는다. 로그는 대상·처리자 번호만.
- **첫 로그인 때 변경 강제**(사용자 결정): `WE_USER_PWD_RESET_YN='Y'`인 회원은 로그인 뒤 `PasswordChangeRequiredInterceptor`가 막는다. 허용: 비밀번호 변경 화면·저장(`/user/password`), 레이아웃 조각(`/menu/**`). 그 밖의 GET 화면은 `/user/password`로 이동, `/api/**`는 403 `PASSWORD_CHANGE_REQUIRED`, 그 밖의 요청은 403. 변경 화면은 현재(임시) 비밀번호·새 비밀번호·확인을 받고, 새 비밀번호가 현재와 같으면 거부. 저장하면 플래그를 `N`으로, 세션 객체도 바꾼다. 프로필 화면에서 비밀번호를 바꿔도 플래그를 `N`으로.
- **엑셀 일괄 등록**: 지금처럼 초기 비밀번호 `1111`로 만들되 BCrypt로 저장하고 `WE_USER_PWD_RESET_YN='Y'`(첫 로그인 때 바꾸게 함). 고정 키·암호문은 지운다.
- **개발·시험 데이터**: `R__dev_seed.sql`을 BCrypt 값(비밀번호 `taswiki1234` 그대로)으로 바꾸고 키 컬럼을 뺀다(이미 있는 행은 건드리지 않으므로 기존 개발 DB는 V2가 변환). `permission/setup.sql`도 키 컬럼을 뺀다.
- 계정 승인 정책: 지금(R-033 관리자 승인, R-038 기본 그룹)을 그대로 둔다.
- 비밀번호 규칙(길이 등)은 이번에 바꾸지 않는다(가입 화면의 6자 권장 그대로). 변경 화면도 6자 이상만 확인.

**제외**: 다른 환경 계정 이전, 외부 계정 연동(R-035), `we.active.key`·DB 비밀번호 분리(R-028), 비밀번호 규칙 강화

## 범위
| 묶음 | 내용 |
|---|---|
| A. 저장 방식 | `passwordEncoder` 빈, 가입·로그인·프로필·탈퇴·아이디 찾기·초기 관리자·엑셀 일괄 등록, `SecretKeyPBECipher` 삭제, 세션 객체에서 비밀번호·키 제거 |
| B. 스키마 | `V2__bcrypt_passwords`(자바 마이그레이션), `WeUser`의 키 필드 제거, 개발 시드·권한 행렬 시드 |
| C. remember-me | 키 외부화, 서명에 저장된 비밀번호 값 |
| D. 계정(R-034) | 아이디 허용 문자·길이(화면·서버), 관리자 비밀번호 초기화, 첫 로그인 변경 강제 |
| E. 문서·검증 | runtime-architecture(회원 가입과 로그인, 비밀번호 저장), schema-management(V2), local-dev-environment, permission README, CLAUDE.md, 회귀 |

## 완료 기준
- [x] 가입·로그인·프로필 변경·탈퇴·아이디 찾기·초기 관리자가 BCrypt. DB의 `WE_USER_PWD`가 모두 `{bcrypt}`로 시작(또는 빈 값), `WE_USER_KEY` 컬럼 없음
- [x] 기존 개발 DB: V2 적용 뒤 기존 계정(`admin@`, `user@`)이 같은 비밀번호로 로그인. 빈 DB: V1·V2·개발 시드로 로그인, 초기 관리자(`TASWIKI_ADMIN_*`)로 로그인
- [x] `SecretKeyPBECipher`·`getEncryptPassword`·`we_user_key` 참조 0(B3)
- [x] 세션 객체에 비밀번호·키 없음
- [x] remember-me: 하드코딩 키 없음, 위조 쿠키(옛 키·상수 비밀번호로 서명)로 로그인 안 됨, 정상 자동 로그인 동작, 비밀번호를 바꾸면 기존 쿠키 무효
- [x] 아이디 `meta_kcg_01`로 가입·승인·로그인, 이메일 아이디도 가입·로그인, 허용하지 않는 문자·길이는 화면·서버 모두 거부
- [x] 관리자 비밀번호 초기화 → 임시 비밀번호로 로그인 → 다른 화면·API 막힘 → 변경 → 정상 사용. 일반 회원은 초기화 403. 로그에 비밀번호 값 없음
- [x] B1·B2·B3·B4, F1·F5·F8·F9·F10, 브라우저 join·main·rest, 권한 행렬, 줄바꿈, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1~B4 | 클래스 삭제·시그니처 변경, 마이그레이션 추가 |
| ✅ | F1, F5, F8, F9, F10, F12, F15 | 로그인·프로필·초기 관리자·가입 승인·로그·접근 제어·CSRF가 바뀐 코드를 지남 |
| ✅ | F2~F4, F6, F7, F11, F13, F14, F16 | 시나리오 전체를 한 번에 돌린다(로그인 세션을 쓰는 모든 경로, 권한 행렬은 시드 비밀번호 사용) |
| ✅ | S1~S4 | 새 화면(비밀번호 변경)·관리자 화면 버튼, 브라우저 시나리오 |
| ✅ | D1·D2 | 매퍼 변경, V2 마이그레이션(기존 DB·빈 DB) |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-018·R-034 진행)
- [x] 2. A·B 저장 방식과 V2
- [x] 3. C remember-me
- [x] 4. D 아이디·초기화·변경 강제
- [x] 5. 단위 테스트, 회귀, 문서, sdd 기록, 커밋·푸시

## 현재 메모
- 2026-11-24: 조사 중 remember-me 쿠키 위조 가능(하드코딩 키 + 상수 비밀번호)을 확인해 C로 넣었다(로드맵의 "remember-me 키 하드코딩 제거"와 같은 항목).
- 2026-11-24: 구현·검증 완료. 엑셀 일괄 등록을 시험하다 매퍼 `insertUser`의 `parameterType="Integer"`로 일괄 등록이 이미 깨져 있던 것을 발견해 `weUser`로 고쳤다(같은 쿼리를 이번에 바꿈). 새 화면 JS 확인용으로 브라우저 도구에 `account` 단계를 더했다. 시드 SQL에 V2의 스키마 변경을 넣어야 한다(V2가 자바라서).

## 검증 방법
`04_verify/09_security/27-bcrypt-account.md`에 기록한다.
