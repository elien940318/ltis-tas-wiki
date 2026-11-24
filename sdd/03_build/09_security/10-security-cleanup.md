# 10. 보안 정리 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-024 |
| 이후 변경 | `11-remove-mail`(메일 설정 화면 삭제) |
| 계획 | `02_plan/09_security/10-security-cleanup.md` |
| 검증 | `04_verify/09_security/10-security-cleanup.md` |
| 구현일 | 2026-11-23 |

## 바뀐 것

### 1. 로그에서 비밀번호 정보 제거 (`src/main/java`, 11개 파일)
| 파일 | 지운 것 (→ 바꾼 것) |
|---|---|
| `admin/SystemController` | 메일 비밀번호(암호문)·키 로그 (메일 저장 메서드와 함께 제거) |
| `util/SendMailSMTP` | 메일 비밀번호(암호문·복호화한 평문)·키, `hostPassword`, 메일 본문(`content`) |
| `install/InstallController` | 관리자 비밀번호, `activeKey`, 암호화한 메일 비밀번호 |
| `install/InstallPropertyUtil` | properties 값 전체 출력(info) → 키 이름만 출력 |
| `rest/EmployeeController` | `password` 파라미터 |
| `web/system/security/GliderwikiAuthenticationProvider` | `id/password` → 아이디만 |
| `web/login/controller/LoginController` | 가입 비밀번호, 비밀번호 키, 암호문, 인증 코드(info) |
| `web/login/service/LoginServiceImpl` | 아이디 찾기의 입력 비밀번호, 인증 코드(info) → 값 없는 debug 문장 |
| `web/user/controller/MyInfoController` | 탈퇴 확인의 암호문, DB 암호문 |
| `web/user/service/UserProfileServiceImpl` | 현재·새 비밀번호와 암호문 |
| `admin/PatchController`, `web/download/controller/DownloadController` | `activeKey` |

남은 것: `framework/util/SecretKeyPBECipher`의 `System.out.println` 2건은 주석 블록(`/* ... */`) 안의 `main`이라 실행되지 않는다(제외).

### 2. log4jdbc 로그 끄기 (`WEB-INF/log4j.xml`)
- `jdbc.resultsettable`: info → warn
- `jdbc.sqlonly`, `jdbc.connection`: 새로 정의, warn (전에는 root의 info를 물려받았음)
- 결과: 기본 설정에서 SQL 문(파라미터 값 포함), 조회 결과 표, 연결 열기·닫기 로그가 남지 않는다. SQL 오류는 warn·error로 남는다. SQL을 봐야 하면 로컬에서만 info로 바꾼다(파일에 주석으로 안내).

### 3. 매퍼 `${}` → `#{}` (`MemberManage.xml`)
- `MemberManage.updateUserAuth`의 `we_user_idx`, `we_user_auth`. 매퍼 XML에 남은 `${`는 없다.

### 4. 관리자 메일 설정 화면 읽기 전용
- `SystemController`: `/admin/mail/regist`(GET으로 비밀번호를 받아 webapp 안의 `mail.properties`에 쓰던 메서드) 제거. `/admin/mail`은 비밀번호·키 대신 `mailPasswordSet`(설정 여부)만 화면으로 보낸다. 쓰지 않게 된 import(`File`, `FileOutputStream`, `SecretKeyPBECipher`) 제거.
- `mailMgr.jsp`: 입력 폼과 키 hidden 필드를 없애고 설정값을 `<c:out>`으로 보여 주는 표로 바꿨다. 비밀번호 칸은 "설정됨/설정되지 않음". 설정을 바꾸는 방법(`mail.properties` 수정 후 재시작)을 화면에 적었다. 테스트 메일 전송은 그대로다.

## 현재 동작
- 메일 설정은 화면에서 바꿀 수 없다. `WEB-INF/spring/properties/config/mail.properties`를 고치고 앱을 다시 시작한다.
- 로그인·가입 인증·비밀번호 변경을 해도 앱 로그에 비밀번호·키·암호문·인증 코드가 남지 않는다.

## 문서
- `01_planning/03_architecture/runtime-architecture.md`: "로그 규칙" 절 추가, 메일 설정 화면이 읽기 전용임을 적음
- `02_plan/10_test/regression_verification.md`: F7 진입점을 바로잡음(`/admin/system` → `/admin/mail`), F9(가입 인증 링크)·F10(로그) 추가
- `04_verify/10_test/README.md`: F7·F9·F10과 비밀번호 변경 시나리오 추가, Git Bash 경로 변환 대처(`MSYS_NO_PATHCONV=1`) 추가

## 회귀 범위
계획의 표와 같다: B1~B4, F1, F5, F7, F9(가입 인증), F10(로그), D1.
