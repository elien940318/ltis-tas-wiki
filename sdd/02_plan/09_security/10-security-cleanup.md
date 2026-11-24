# 10. 보안 정리 (로그의 비밀번호, 매퍼 `${}`, 메일 설정 쓰기) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-024 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계 "Boot 이전 사전 정리"의 첫 작업 (`03_architecture/06-refactoring-roadmap.md`) |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `11-remove-mail`(메일 설정 화면 삭제) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/09_security/10-security-cleanup.md` |
| 검증 기록 | `04_verify/09_security/10-security-cleanup.md` |

## 배경
로드맵 6장 검토에서 세 가지를 찾았다. 비밀번호를 로그에 남기는 코드(5개 파일), `MemberManage.updateUserAuth`의 `${}`, 관리자 메일 설정 화면이 실행 중에 `mail.properties`를 고치는 구조다.
06 문서 7장 "미결 사항"에 3단계 항목은 없다.

## 조사 결과 (2026-11-23)
로드맵에 적은 5개 파일보다 범위가 넓다.

1. **기본 설정(info)에서 실제로 남는 것** (앱을 띄워 로그인해서 확인함)
   - log4jdbc가 모든 SQL을 파라미터 값을 채운 채로(`[###SQL ::::]`, `jdbc.sqlonly`) 남기고, 조회 결과를 표로(`ResultSetCollectorPrinter`, `jdbc.resultsettable`) 남긴다. 로그인할 때마다 `WE_USER_KEY`와 `WE_USER_PWD`가 찍힌다. 지금 비밀번호는 이 키로 **복호화할 수 있어서**(`PBEWithMD5AndDES`) 평문이 노출되는 것과 같다. 비밀번호 변경·가입의 UPDATE·INSERT 문에도 값이 들어간다.
   - 회원 인증 코드(`/authUser/{code}`)를 info로 남긴다(`LoginController.authUser`, `LoginServiceImpl.updateUserAuth`).
   - 웹 인스톨러가 만든 properties의 모든 값을 info로 남긴다(`InstallPropertyUtil`: DB 비밀번호, 메일 비밀번호와 키, `we.active.key`).
2. **debug 레벨** (지금은 꺼져 있지만 레벨을 낮추면 남음): 평문 비밀번호, 암호화된 비밀번호, 비밀번호 키, 메일 키, `activeKey`, 메일 본문(비밀번호 찾기 메일에는 평문 비밀번호가 들어 있음)
   - `SystemController`, `SendMailSMTP`, `InstallController`, `rest/EmployeeController`, `GliderwikiAuthenticationProvider` (로드맵에 적은 5개)
   - `LoginController`, `LoginServiceImpl`, `MyInfoController`, `UserProfileServiceImpl`, `PatchController`, `DownloadController` (추가로 찾음)
3. **매퍼 `${}`**: `src/main/resources`의 매퍼 XML 전체에서 `MemberManage.updateUserAuth` 한 곳뿐이다. 인증 코드(`we_user_auth`, VARCHAR(10))는 가입할 때 4자리 숫자로 만든다. 앞에서 `getCountEntity`로 같은 값을 바인딩해서 확인하므로 실제 악용은 어렵다. 지금은 따옴표 없이 숫자로 비교되어 `0123` 같은 값도 맞는다. `#{}`로 바꾸면 문자열 비교가 되는데, 저장한 값과 링크의 값이 같은 문자열이므로 결과는 같다.
4. **메일 설정 화면**(`/admin/mail`)
   - 저장(`/admin/mail/regist`)이 **GET**이라 메일 비밀번호가 URL 쿼리 문자열로 넘어간다(접근 로그·브라우저 기록에 남음). 그 값을 `getRealPath`로 찾은 webapp 안의 `mail.properties`에 쓴다(컨테이너를 다시 만들면 사라지고, 읽기 전용 이미지에서는 실패함).
   - 조회 화면이 복호화 키(`mail.user.key`)를 hidden 필드로 HTML에 내보낸다.

## 결정
- **메일 설정 화면은 읽기 전용으로 바꾼다.** 저장 기능과 `/admin/mail/regist`를 없앤다. 화면에는 호스트·포트·계정·발신 정보·문자셋만 보여 주고, 비밀번호와 키는 화면으로 보내지 않는다(설정되어 있는지만 표시). 테스트 메일 전송은 유지한다.
  - 메일 설정을 바꾸려면 `WEB-INF/spring/properties/config/mail.properties`를 고치고 앱을 다시 시작한다. 화면에 이 안내를 적는다.
  - 설정을 DB에 저장하는 방식은 하지 않는다. 시크릿은 10단계(R-028)에서 환경변수·secret으로, 설정 파일 경로는 5단계(R-030)에서 이미지 밖으로 옮긴다.
- **log4jdbc의 SQL·결과·연결 로그를 기본으로 끈다**(`jdbc.sqlonly`, `jdbc.resultsettable`, `jdbc.connection`을 warn). SQL 로그가 필요하면 로컬에서만 `log4j.xml`의 레벨을 info로 바꾼다(커밋하지 않음). 이렇게 해도 SQL 오류는 warn·error로 남는다.
- 비밀번호·키·인증 코드·메일 본문을 남기는 **로그 문장은 지운다.** 값 대신 "무엇을 했는지"가 필요한 곳은 값 없이 남긴다(예: 인증 코드 대신 사용자 번호).

## 범위
**포함**
- 위 조사 결과 1·2의 로그 문장 제거 (`src/main/java` 전체)
- `log4j.xml`의 log4jdbc 로거 레벨
- `MemberManage.xml` `updateUserAuth`의 `${}` → `#{}`
- `SystemController`의 메일 저장 제거, 조회 화면에서 비밀번호·키 제외, `mailMgr.jsp`를 읽기 전용으로

**제외**
- 웹 인스톨러 자체(properties 쓰기, `dropTables`)는 R-023에서 제거한다. 여기서는 인스톨러의 로그만 고친다.
- `PatchController`의 라이선스 키 저장(`config.properties` 쓰기)은 원본 업체 서버와 연동하는 기능이라 R-023·R-028과 함께 정리한다(로그만 고침).
- 비밀번호 저장 방식(R-018), 비밀번호 찾기 메일(R-027), 시크릿 교체(R-028)
- 주석 처리된 코드(`SecretKeyPBECipher`의 주석 안 `main`)

## 완료 기준
- [x] B3: `src/main/java`에서 비밀번호·키·인증 코드·메일 본문을 출력하는 로그가 0건 (grep 패턴은 검증 기록에)
- [x] B3: 매퍼 XML에 `${`가 0건
- [x] B3: `/admin/mail/regist` 참조 0건(`src`), `SystemController`에 `FileOutputStream`·`prop.store` 없음
- [x] 로그인·가입 인증·비밀번호 변경 후 앱 로그에 `WE_USER_PWD`·`WE_USER_KEY` 값, `[###SQL`, 평문 비밀번호가 없음
- [x] 회원 인증 링크(`/authUser/{idx}-{code}`)가 그대로 동작한다(앞자리가 0인 코드 포함). 틀린 코드는 인증되지 않는다
- [x] `/admin/mail` 화면이 열리고, HTML에 비밀번호·키 값이 없으며, 저장 폼이 없다. `/admin/mail/regist`는 404
- [x] B1 빌드, B2 기동, B4 단위 테스트(16건, 실패 0)
- [x] F1 로그인, F5 내 정보(비밀번호 변경) 회귀
- [x] 줄바꿈이 바뀐 파일 없음
- [x] 배포 환경이 없으므로 배포하지 않는다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2, B3, B4 | Java 코드·매퍼·설정 변경. 시그니처 변경은 없지만 B4를 돌린다 |
| ✅ | F1 | 인증 처리(`GliderwikiAuthenticationProvider`)의 로그를 고침 |
| ✅ | F5 | 비밀번호 변경·탈퇴(`UserProfileServiceImpl`, `MyInfoController`)의 로그를 고침 |
| ✅ | F7 | 관리자 메일 설정 화면을 바꿈 |
| ✅ | D1 | 매퍼 쿼리를 바꿈(`updateUserAuth`) |
| ✅ | 가입 인증 | `/authUser/{code}`. 회귀 목록에 없어서 이 작업에서 시나리오를 만든다 |
| ⛔ | F2~F4, F6 | 로그 문장 외에 바뀌지 않음 |
| ⛔ | F8 | 인스톨러는 로그만 고침. 로컬에서 끝까지 실행할 수 없다(메일 발송 필요) |
| ⛔ | S1~S4 | 공통 레이아웃·JS를 바꾸지 않음 |
| ⛔ | D2 | 스키마 변경 없음 |

## 실행 체크리스트
- [x] 1. 조사, 범위 결정, 계획 작성
- [x] 2. 로그 제거, log4j 설정
- [x] 3. 매퍼 `${}` 수정
- [x] 4. 메일 설정 화면 읽기 전용
- [x] 5. 검증 (B1~B4, 로그 확인, 인증 링크, F1·F5·F7)
- [x] 6. sdd 기록, 요구사항 대장 갱신, 커밋·푸시

## 현재 메모
- 수정할 파일이 대부분 CRLF다. 줄 삭제·삽입은 `sed -b`로 했고, 넣는 줄 끝에는 CR을 붙였다.
- 비밀번호 변경 시나리오는 `isUpload`를 보내야 한다(없으면 기존 코드에서 NPE).
- Git Bash에서 `mvnc`가 경로 변환으로 실패해 `MSYS_NO_PATHCONV=1`을 썼다.

## 검증 방법
`04_verify/09_security/10-security-cleanup.md`에 기록한다.
