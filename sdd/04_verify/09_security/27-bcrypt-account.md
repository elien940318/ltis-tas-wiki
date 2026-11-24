# 27. 비밀번호 BCrypt 전환과 자체 계정 정리 (6단계) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-018, R-034 |
| 계획 | `02_plan/09_security/27-bcrypt-account.md` |
| 검증일 | 2026-11-24 |
| 환경 | 로컬 Docker(앱: JDK 11, Spring Boot 2.7.18 실행형 WAR, MySQL 5.7, Flyway 7.15). **배포하지 않음** |

회귀 범위는 계획의 "회귀 범위"(B1~B4, S1~S4, F1~F17, D1·D2) 그대로. 시험 전 개발 DB 백업: scratchpad `r018/before-v2.sql`(V2 전, 회원 3·공간 2·위키 21), `r018/after-v2.sql`(원래 데이터에 V2 적용 직후).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B1·B4 | `mvn test` | ✅ `Tests run: 51, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (38 − `SecretKeyPBECipherTest` 4 + 새 17) |
| B2·헬스 | `docker compose restart app` | ✅ `Started TasWikiApplication in 20.818 seconds`, `{"status":"UP"}`. 키 설정이 없을 때 WARN `자동 로그인 키(TASWIKI_REMEMBER_ME_KEY)가 없어 무작위 키를 만들었습니다` |
| B3 | `SecretKeyPBECipher`, `getEncryptPassword`, `we_user_key`/`WE_USER_KEY`, `getWe_user_key`, `weUserKey`, `gliderWikiUser`, `BLANK_PASSWORD`, `emailCheck` (`src` main·test, `docker`, `pom.xml`, `99_toolchain`) | ✅ 실행 참조는 `V2__bcrypt_passwords`(변환에 필요한 옛 컬럼)뿐. 나머지는 이전 방식을 설명하는 주석, `RememberMeKeyTest`의 "옛 키가 아님" 확인, `V1__baseline.sql`(기준선, 고치지 않음). 참조 없는 원본 파일 `resource/data/user.data.sql`, ERD(`databases/erd/*.erm`), 참고 쿼리 `databases/reference/mysql_info.sql`에 옛 컬럼 이름이 남음(아래 남은 위험) |
| D2 기존 DB | V2 전 개발 DB로 기동 | ✅ `Migrating schema \`glider\` to version "2 - bcrypt passwords" [non-transactional]`, `V2 비밀번호 BCrypt 변환: 회원 3명 변환, 0명은 비밀번호를 비움`, `Successfully applied 2 migrations … now at version v2`(V2 + 바뀐 개발 시드 R). 회원 3명 모두 `{bcrypt}$2a$10…`(68자), `WE_USER_PWD_RESET_YN` N, `we_user_key` 컬럼 0. 같은 백업으로 되돌려 한 번 더 기동해도 같은 결과 |
| D2 빈 DB + 개발 시드 | 빈 DB `fresh_seed`(`docker compose --profile app run -d --rm --no-deps -e DB_NAME=fresh_seed app`) | ✅ `1 - baseline` → `2 - bcrypt passwords`(회원 0명 변환) → `dev seed`, `Successfully applied 3 migrations … v2`. 회원 1·2 `{bcrypt}`, 컨테이너 안 curl로 admin·user 로그인 `302 /dashboard`, `/dashboard` 200 |
| D2 빈 DB + 초기 관리자 | 빈 DB `fresh_admin`, `SPRING_FLYWAY_LOCATIONS=classpath:db/migration`, `TASWIKI_ADMIN_ID=Owner@Fresh.local` | ✅ V1 → V2 → `초기 관리자: 관리자 계정 owner@fresh.local을(를) 만들었습니다`(소문자로 저장) → `Started`. `{bcrypt}`, 로그인 `302 /dashboard`, `/dashboard` 200 |
| D2 스키마 일치 | `mysqldump --no-data --skip-comments`(이력 제외, `AUTO_INCREMENT=` 제거) glider ↔ fresh_seed | ✅ `diff` 차이 없음(각 686줄). `we_user`: `WE_USER_PWD varchar(100) NOT NULL`, `WE_USER_PWD_RESET_YN char(1) NOT NULL DEFAULT 'N'`, `WE_USER_KEY` 없음. 시험 DB 2개는 지움 |
| D1 | 바꾼 매퍼(`getRowWeUserById`, `getLoginPassword`, `updatePassword`, `updateAwayUser`, `insertUser`) | ✅ 아래 시나리오로 모두 실행. `insertUser`는 검증 중 실패를 발견해 고침(아래) |
| F17 계정·비밀번호 | scratchpad `r018/account.sh`(`04_verify/10_test/README.md` "계정·비밀번호 확인"의 확장) | ✅ 아래 표 |
| F1~F16 curl | 5-4 때와 같은 시나리오 스크립트(scratchpad `r044/scenario.sh`) | ✅ 모든 줄이 5-4 실행(`04_verify/03_architecture/24-spring-boot.md`)과 같음(`diff` 차이 없음). F5 비밀번호 변경·원복 `"result":"1"`, F9 가입·승인·로그인, F13 열린 트랜잭션 0, F10 0 |
| 엑셀 일괄 등록 | 관리자로 `POST /excelUpload`(`user_sample.xlsx`, `dataType=member`) | ❌ → ✅ 처음에는 `{"result":"-1"}`, 로그 `TypeException … ClassCastException: String cannot be cast to Integer`(매퍼 `parameterType="Integer"`, 이번 변경 전부터 깨져 있던 것) → `parameterType="weUser"`로 고친 뒤 `{"result":"1"}`, 회원 4명 `{bcrypt}`·플래그 Y·승인 Y, `1111`로 로그인 → `/dashboard`가 `302 /user/password` |
| 브라우저 | 시드 상태 DB(아래 메모)에서 `run.sh join` → `main` → `rest WIKI=1 NEWUSER=3` → `account NEWUSER=3` | ✅ join 3건, main 14건, rest 10건, account 6건 모두 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. account: `resetPassword: 200 SUCCESS, 임시 비밀번호 12자`, `/dashboard → /user/password, 안내 1`, `password: {"result":"SUCCESS"}`, 새 비밀번호로 다시 로그인 OK |
| F16 권한 | `all.sh <시드 SQL>` | ✅ `OK` 38, `!!` 0, `DB를 백업으로 되돌림: 회원 2명, 공간 1개` |
| 되돌리기 | `r018/after-v2.sql`로 복원 후 재기동 | ✅ 회원 3·공간 2·위키 21, 이력 4행(V1·R·V2·R), `Schema glider is up to date`, health UP, 열린 트랜잭션 0, `트랜잭션 누수` 0 |

### F17 계정·비밀번호 (`r018/account.sh`)
| 확인 | 결과 |
|---|---|
| 기존 계정(V2 변환) `admin@`·`user@` + `taswiki1234` | ✅ `302 /dashboard`. 틀린 비밀번호 `/user/null`(Referer 없는 curl의 기존 실패 동작). 대문자 아이디 `USER@TASWIKI.LOCAL`도 로그인 |
| 화면에 저장 값·키 | ✅ 프로필 HTML에 `bcrypt`·`we_user_key`·`weUserKey` 0 |
| 중복 확인 `/checkUesrId` | ✅ `meta_kcg_03` `SUCCESS,0`, 있는 아이디 `FAIL,1`, `abc`·`한글id`·`x<y>z1` `FAIL,-1` |
| 가입 | ✅ `meta_kcg_01`·`META_KCG_02` `rtnResult 1`(소문자 `meta_kcg_02`로 저장), `abc`·비밀번호 5자 `rtnResult -1`. 저장 `{bcrypt}`, 승인 대기 N, 프로필 이메일 NULL(아이디에 `@` 없음) |
| 승인 뒤 로그인, 아이디 찾기 | ✅ `meta_kcg_01`·`meta_kcg_02` 로그인 `/dashboard`. 아이디 찾기(닉네임 + 비밀번호) `meta_kc****` |
| 관리자 초기화 | ✅ 일반 회원 403, 비로그인 302, 관리자 `SUCCESS` 임시 비밀번호 12자, DB 플래그 Y. 승인 대기 회원·없는 회원 `FAIL "승인된 회원이 아닙니다."` |
| 첫 로그인 변경 강제 | ✅ 옛 비밀번호 로그인 실패, 임시 비밀번호 로그인 → `/dashboard` `302 /user/password`, `/user/password` 200(안내·레이아웃 있음), API `PASSWORD_CHANGE_REQUIRED`, `POST /wiki/new` 403 |
| 변경 | ✅ 현재 비밀번호 틀림·5자·현재와 같음 `FAIL`, 정상 `SUCCESS` → 같은 세션 `/dashboard` 200, DB 플래그 N, 새 비밀번호 로그인 OK, 임시 비밀번호 로그인 실패 |
| 프로필 변경·탈퇴 | ✅ 프로필 변경·원복 `"1"`, 현재 비밀번호 틀림 `"-3"`. 탈퇴 비밀번호 틀림 `"-1"`, 정상 `"1"` → 저장 값 `[]`, 탈퇴 회원 로그인 실패 |
| 자동 로그인 | ✅ 쿠키 발급, 쿠키만으로 `/dashboard` 200. **옛 키 `gliderWikiUser`·상수 `PASSWORD`로 위조한 관리자 쿠키 → `/admin/index` 302(로그인 화면)**. 비밀번호를 바꾼 뒤 옛 쿠키 302 |
| 로그 | ✅ 평문(`taswiki1234`·`kcgpass`·`newpass`)·임시 비밀번호·저장 값(`$2a$10`) 0. `비밀번호 초기화 : weUserIdx=5, 결과=true`만. `트랜잭션 누수` 0 |

### 시험 메모
- 시드 SQL(권한 행렬·브라우저): we_ 테이블 `DROP` + `V1__baseline.sql` + V2의 스키마 변경 3줄 + `R__dev_seed.sql`(이력 테이블 유지). V2가 자바라 SQL 파일이 없어서 DDL을 직접 넣었다(`99_toolchain/permission/README.md`에 적음). V1만 넣으면 `WE_USER_PWD VARCHAR(50)`에 68자 BCrypt 값이 잘린다.
- 빈 DB 시험은 두 번째 앱 컨테이너(`run -d --rm --no-deps -e DB_NAME=…`)로 했다. 데이터 볼륨을 함께 쓰지만 업로드는 하지 않았다.

## 남은 위험
- **V2는 되돌릴 수 없다**(복호화 키 컬럼을 지움). MySQL DDL이라 트랜잭션 밖에서 실행되므로 중간에 실패하면 반쯤 바뀐 상태가 된다. 운영 DB에 처음 적용할 때는 백업 후 기동하고, 실패하면 `flyway_schema_history`의 실패 행을 지우고 백업으로 되돌린 뒤 다시 기동한다(`schema-management.md`).
- 다른 키로 "복호화에 성공"한 것처럼 보이는 값(패딩 우연 일치)은 엉뚱한 비밀번호로 변환된다. 개발 DB에서는 3명 모두 정상 로그인으로 확인했다. 운영 이전 때는 변환 뒤 로그인 확인이 필요하고, 안 되면 관리자 초기화로 복구한다.
- 자동 로그인 키를 주지 않으면 재시작할 때마다 자동 로그인이 풀린다. 운영에서는 `TASWIKI_REMEMBER_ME_KEY`를 준다(시크릿 관리는 R-028, 10단계).
- 엑셀 일괄 등록의 초기 비밀번호는 원본처럼 `1111`(첫 로그인 때 변경 강제). 바꾸기 전에는 누구나 짐작할 수 있다.
- 비밀번호 규칙은 6자 이상뿐이다(계획의 제외).
- 옛 컬럼 이름이 남은 참조 없는 파일: `resource/data/user.data.sql`(원본 예제 INSERT, 실행하면 실패), ERD 3개, 참고 쿼리 1개. 기능에는 영향이 없다.
- 관리자 회원 상세에는 "변경 대기"(플래그 Y) 표시가 없다.
- 배포하지 않음.
