# 27. 비밀번호 BCrypt 전환과 자체 계정 정리 (6단계) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-018, R-034 |
| 이후 변경 | `40-my-info-screens`(비밀번호 변경 화면·저장을 React `/app/my/password`·`POST /api/me/password`로, 강제 변경 인터셉터의 허용 목록·이동 주소), `41-login-join-screens`(가입을 `POST /api/account/join`으로: 서버가 길이·중복 검사, 로그인 화면 React), `45-admin-member-screens`(비밀번호 초기화를 React 회원 관리 창과 `POST /api/admin/users/{회원}/password-reset`으로, 엑셀 일괄 등록(초기 비밀번호) 삭제) |
| 선행 작업 | `24-spring-boot`(Flyway V1, 개발 시드 `R__dev_seed.sql`) |
| 계획 | `02_plan/09_security/27-bcrypt-account.md` |
| 검증 | `04_verify/09_security/27-bcrypt-account.md` |
| 구현일 | 2026-11-24 |

## A. 저장 방식 (R-018)
| 파일 | 내용 |
|---|---|
| `applicationContext-common-security.xml` | 빈 `passwordEncoder`(`PasswordEncoderFactories.createDelegatingPasswordEncoder()`, 기본 BCrypt), `rememberMeKey` |
| `web/login/service/PasswordService.java`(새) | `encode`, `matches`(저장 값이 비었거나 `{id}`가 없으면 false), `generateTemporaryPassword`(SecureRandom 12자, 헷갈리는 0·O·1·l·I 제외), 아이디 `normalizeUserId`(trim + 소문자)·`isValidUserId`(`^[a-z0-9._@-]{4,50}$`), `isValidNewPassword`(6자 이상) |
| `LoginService`·`LoginServiceImpl` | `getEncryptPassword`(회원별 키 PBE 암호화) 삭제 → `getLoginPassword(아이디)`, `updatePassword(회원, 저장 값, 플래그)`. 아이디 찾기 `findUserId`는 `PasswordService.matches`, 가리기는 `maskUserId`(`@`가 없어도 동작: `meta_kcg_01` → `meta_kc****`). 가입 때 프로필 이메일은 아이디에 `@`가 있을 때만 |
| `LoginDao`·`LoginDaoImpl`, `MemberManage.xml` | `getLoginPassword`(탈퇴하지 않은 회원의 `we_user_pwd`), `updatePassword`. 세션 조회 `getRowWeUserById`에서 `we_user_key`·`we_user_pwd`를 빼고 `we_user_pwd_reset_yn`. 탈퇴 `updateAwayUser`에서 `WE_USER_KEY` 제거. 엑셀 일괄 등록 `insertUser`: 고정 키·암호문 → `#{we_user_pwd}` + `WE_USER_PWD_RESET_YN='Y'`, `parameterType` `Integer` → `weUser`(검증 중 발견: MyBatis 3.5에서 문자열 아이디를 Integer로 바꾸다 실패해 일괄 등록이 전부 실패하고 있었다) |
| `UserIdPasswordAuthenticationService` | 로그인 비교를 `passwordService.matches(입력, getLoginPassword(아이디))`로 |
| `LoginController.registUser`·`checkUesrId` | 아이디를 소문자로 정규화하고 허용 문자·길이를 서버에서도 검사(아니면 `rtnResult`/`result` -1), 비밀번호 6자 이상, `passwordService.encode`. 회원별 키 생성 제거 |
| `UserProfileServiceImpl` | 프로필 비밀번호 변경: 현재 비밀번호 `matches`, 새 비밀번호 6자 이상(아니면 -4) `encode`. `LoginService` 대신 `PasswordService` |
| `MyInfoController.updateAwayUser` | 탈퇴 비밀번호 확인을 `matches`로 |
| `InitialAdminCreator` | `passwordService.encode`, INSERT에서 `WE_USER_KEY` 제거, 아이디 소문자 |
| `AdminUserServiceImpl.insertUser` | 엑셀 일괄 등록: 아이디 소문자, 초기 비밀번호 `1111`(원본과 같음)을 BCrypt로, 첫 로그인 때 변경(매퍼가 `Y`) |
| `MemberSessionVo` | `weUserKey`·`weUserPwd` 삭제, `weUserPwdResetYn`·`isPasswordChangeRequired()` |
| `WeUser` | `we_user_key` 필드 삭제 |
| `ProfileVo` | 쓰지 않는 `weUserKey` 삭제 |
| `GlobalRequestAttributesInterceptor` | 쓰지 않는 `SecretKeyPBECipher` import 삭제 |
| `framework/util/SecretKeyPBECipher.java`, `SecretKeyPBECipherTest` | 삭제(복호화 코드는 V2에만) |
| `profile.jsp` | 새 비밀번호 최소 길이 4 → 6(서버와 같게) |

## B. 스키마 (R-018)
| 파일 | 내용 |
|---|---|
| `install/migration/V2__bcrypt_passwords.java`(새) | Flyway 자바 마이그레이션(`BaseJavaMigration`, `@Component` → Boot가 Flyway에 넘김, `canExecuteInTransaction=false`). ① `WE_USER_PWD` VARCHAR(50) → VARCHAR(100) ② `WE_USER_PWD_RESET_YN CHAR(1) NOT NULL DEFAULT 'N'` 추가 ③ 회원마다 `WE_USER_KEY`로 옛 암호문(PBEWithMD5AndDES, 고정 salt, 반복 16, Base64, euc-kr)을 복호화해 BCrypt로 다시 저장(비었거나 복호화 실패면 빈 값, 회원 번호 로그) ④ `WE_USER_KEY` 삭제. 로그 `V2 비밀번호 BCrypt 변환: 회원 N명 변환, M명은 비밀번호를 비움` |
| `docker/flyway-dev/R__dev_seed.sql` | 개발 계정 비밀번호를 BCrypt 값(`taswiki1234` 그대로), `WE_USER_KEY` 컬럼 제거. 이미 있는 행은 그대로(체크섬이 바뀌어 다시 실행되지만 `WHERE NOT EXISTS`) |
| `99_toolchain/permission/setup.sql` | 시험 회원 복제에서 `WE_USER_KEY` 제거 |

## C. 자동 로그인 (R-018)
| 파일 | 내용 |
|---|---|
| `web/system/security/RememberMeKey.java`(새) | 키: 설정 `taswiki.security.remember-me-key`(32자 이상), 없거나 짧으면 기동할 때 SecureRandom 48바이트 + WARN. 키 값은 로그하지 않음 |
| `applicationContext-web-security.xml` | `<remember-me key="#{rememberMeKey.value}">`(전에는 `gliderWikiUser`) |
| `GliderwikiUserDetailService` | `UserDetails` 비밀번호 칸에 상수 `"PASSWORD"`(삭제) 대신 회원의 저장 값 → 쿠키 서명에 들어가 비밀번호를 바꾸면 쿠키 무효. 회원이 없으면 `null` 대신 `UsernameNotFoundException`(remember-me NPE 방지) |
| `application.yml`, `docker-compose.yml` | `taswiki.security.remember-me-key: ${TASWIKI_REMEMBER_ME_KEY:}`, compose app 환경 변수 `TASWIKI_REMEMBER_ME_KEY` |

## D. 계정 (R-034)
| 파일 | 내용 |
|---|---|
| `join.jsp` | 이메일 형식 검사(`emailCheck`) → 허용 문자·길이(`userIdCheck`, 서버와 같은 정규식, 소문자로 바꿔 검사). 안내 문구 "아이디(영문·숫자·`. _ - @`, 4~50자, 예: meta_kcg_01)". 잘못된 아이디로 바꾸면 중복 확인 상태도 되돌림 |
| `GroupController.resetUserPassword`, `AdminUserService(Impl).resetPassword` | `POST /admin/user/resetPassword`: 등급 9 확인(아니면 403 `FORBIDDEN`), 승인된 회원만(승인 대기·탈퇴·없음은 `FAIL`), 임시 비밀번호를 BCrypt로 저장 + 플래그 `Y`, 응답 `tempPassword`. 로그 `비밀번호 초기화 : weUserIdx=…, 결과=…, 처리자=…`(값 없음) |
| `admin/group/userMgr.jsp` | 회원 상세(승인 완료)에 "비밀번호 초기화" 버튼 → confirm → AJAX → 임시 비밀번호를 `prompt`로(복사용, 한 번만) |
| `web/system/interceptor/PasswordChangeRequiredInterceptor.java`(새), `applicationContext-servlet.xml` | 세션 객체 플래그가 `Y`면 `/user/password`·`/menu/**` 외 차단: GET 화면 → `/user/password`로 이동, `/api/**` → 403 `PASSWORD_CHANGE_REQUIRED`, 그 밖 → 403 |
| `MyInfoController.passwordForm`·`changePassword`, `views/user/profile/password.jsp`(새) | `GET /user/password`(초기화 안내 `#resetNotice`), `POST /user/password`(현재 비밀번호 확인, 6자 이상, 현재와 다름 → `updatePassword(…, "N")`, 세션 객체 플래그 `N`, json_ `result`/`msg`). 화면 AJAX(CSRF 헤더는 `wiki.js`) |
| `api-conventions.md` | 오류 코드 `PASSWORD_CHANGE_REQUIRED` |

## 단위 테스트 (B4 38 → 51)
| 클래스 | 건수 | 내용 |
|---|---|---|
| `install/migration/V2__bcrypt_passwordsTest`(새) | 4 | 개발 계정 옛 값 복호화, 변환 값이 `{bcrypt}`·100자 이하·원래 비밀번호와 일치, 빈 값·Base64 아님 → null, 다른 키로는 원래 값 아님 |
| `web/login/service/PasswordServiceTest`(새) | 5 | 저장·비교, 빈 값·옛 형식 불일치, 아이디 허용·거부(`meta_kcg_01`·이메일·대문자 / 3자·한글·공백·따옴표·`<>`·51자), 임시 비밀번호, 아이디 가리기 |
| `web/system/interceptor/PasswordChangeRequiredInterceptorTest`(새) | 6 | 변경 불필요·비로그인 통과, 화면 이동, API 403 JSON, 그 밖 403, 변경 화면·레이아웃 조각 허용 |
| `web/system/security/RememberMeKeyTest`(새) | 2 | 설정 키 사용, 없거나 짧으면 무작위(하드코딩 키 아님, 같은 실행에서 같음) |
| `framework/util/SecretKeyPBECipherTest` | −4 | 삭제(대상 클래스 삭제) |

## 도구
| 파일 | 내용 |
|---|---|
| `99_toolchain/browser/csrf-check.js`, README | 단계 `account`(rest 다음): 관리자 회원 상세의 초기화 버튼 → 임시 비밀번호 로그인 → `/user/password`로만 이동 → 변경 → 새 비밀번호 로그인 |
| `99_toolchain/permission/README.md` | 시드 SQL 구성에 V2의 스키마 변경 3줄 |

## 문서 (현재 기준)
`runtime-architecture.md`("비밀번호와 계정" 절, 로그 규칙), `schema-management.md`(V2, 자바 마이그레이션 규칙, 초기 관리자), `local-dev-environment.md`(개발 계정, 자동 로그인 키), `04_verify/10_test/README.md`(B4 51, "계정·비밀번호 확인"), `regression_verification.md`(F17), `api-conventions.md`, CLAUDE.md("꼭 지킬 것" 비밀번호 규칙, 기준선), README, `sdd/README.md`. 앞 작업 13·23·24의 02_plan·03_build 헤더에 `이후 변경`.
