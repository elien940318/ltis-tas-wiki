# 10. 보안 정리 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-024 |
| 계획 | `02_plan/09_security/10-security-cleanup.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker (`docker compose --profile app`, MySQL 5.7). **배포하지 않음** (DEV/PROD 환경 없음) |

## 변경 전 상태 (재현)
앱을 띄우고 관리자로 로그인한 뒤 로그를 확인했다. 기본 설정(info)에서 `Log4JdbcCustomFormatter.sqlOccured`가 `[###SQL ::::]`로 `MemberManage.getRowWeUserById`를 남기고, `ResultSetCollectorPrinter`가 `WE_USER_KEY`, `WE_USER_PWD` 컬럼이 있는 결과 표를 남겼다.

## 결과
| ID | 항목 | 명령·방법 | 결과 |
|---|---|---|---|
| B1 | 빌드 | `mvnc -q -DskipTests package` | ✅ exit 0 |
| B4 | 단위 테스트 | `mvnc test` | ✅ `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` |
| B2 | 기동 | `docker compose restart app` 후 로그 | ✅ `initialization completed` 3줄, 새 기동에 `SEVERE` 없음, `/` 200 (재시작 중 이전 인스턴스 종료 때의 JDBC 드라이버 해제 경고 3건은 기존 동작) |
| B3 | 비밀번호 로그 | 아래 패턴 1 | ✅ 주석 블록 안의 2건만 (제외 대상) |
| B3 | 매퍼 `${` | `grep -rn '\${' src/main/resources --include=*.xml` | ✅ 0건 |
| B3 | 메일 저장 | `grep -rn admin/mail/regist src docker pom.xml`, `SystemController`에서 `FileOutputStream\|prop.store\|SecretKeyPBECipher` | ✅ 0건 |
| F1 | 로그인 | 관리자·사용자 로그인, 틀린 비밀번호 | ✅ 302, 302 / 틀린 비밀번호 뒤 `/user/profile`은 게스트(`weUserIdx = "0"`), 맞는 비밀번호 뒤에는 `weUserIdx = "2"` |
| F5 | 비밀번호 변경 | `/user/updateUserProfile`로 `taswiki1234` → `newpass5678` → 원복 | ✅ 둘 다 `result "1"`, 새 비밀번호로 로그인 302, 원복 후 DB 값이 처음과 같고 원래 비밀번호로 로그인 302, `/user/profile` 200 |
| F7 | 메일 설정 화면 | `/admin/mail` HTML | ✅ "읽기 전용" 표시, 값 7개 표시(비밀번호 칸은 "설정됨"), `mailUserKey`·`mailUserPassword`·`mail/regist`·`<form>` 0건, `mail.properties`의 키·암호문 문자열 0건 |
| F7 | 저장 경로 | `GET /admin/mail/regist?mailUserId=x` | ✅ 404 |
| F9 | 가입 인증 링크 | 사용자 2의 인증 코드를 `0123`, 인증 여부를 N으로 바꾼 뒤 호출 | ✅ `/authUser/2-9999` → N 유지, `/authUser/2-0123%20OR%201=1` → N 유지, `/authUser/2-0123` → Y (앞자리 0 코드가 `#{}` 문자열 비교로도 맞음). 끝나고 인증 코드를 NULL로 되돌림 |
| F10 | 로그 | 위 시나리오 동안 쌓인 앱 로그(163줄, 대부분 F9 틀린 코드의 예외 스택) | ✅ `[###SQL`, `ResultSetCollectorPrinter`, `WE_USER_KEY`, `WE_USER_PWD`, `taswiki1234`, `newpass5678`, `wrongpw999`, `0123` 0건, 사용자 2의 키 앞 20자·암호문 0건. F5 재시험 구간의 로그는 0줄 |
| D1 | 매퍼 | `updateUserAuth` 쿼리 ID와 `LoginDaoImpl` 호출 | ✅ F9로 실제 실행 확인 |
| — | 줄바꿈 | 바뀐 파일마다 CR 수 = LF 수 | ✅ 모두 CRLF 유지, diff는 바꾼 줄만 |

패턴 1 (B3, `src/main/java`·`src/test/java`):
```bash
grep -rnE '(logger\.\w+|System\.out\.print\w*)\(.*(assword|asswd|[Pp]wd|passKey|activeKey|[Uu]serKey|mailUserKey|hostPassword|content\b|" *\+ *code\b|, *code\))' src/main/java src/test/java
```

## 검증 중 확인한 것
- 처음 F5를 시험할 때 `isUpload` 파라미터를 빼서 `UserProfileServiceImpl`에서 NPE가 났다(`getIsUpload().equals`). 화면은 항상 `isUpload`를 보내므로 기존 동작이고 이번 변경과 관계없다. 시나리오에 `isUpload=0`을 넣었다.
- Git Bash에서 `mvnc`를 실행하면 `/src/pom.xml`이 Windows 경로로 바뀌어 실패했다. `MSYS_NO_PATHCONV=1`로 해결했고 `04_verify/10_test/README.md`에 적었다.

## 남은 위험
- **이미 남은 로그와 git 이력**: 이 변경 전에 만든 로그 파일(`WEB-INF/logs/NightHawk.log`, 컨테이너 콘솔 로그)에는 비밀번호 키·암호문이 남아 있을 수 있다. 운영 환경이 아직 없어서 로컬 개발 계정만 해당한다. git 이력의 시크릿은 R-028에서 교체한다.
- **비밀번호 저장 방식**: 암호문과 키가 DB에 함께 있어서 DB를 읽을 수 있으면 복호화할 수 있다. R-018(BCrypt)에서 해결한다.
- **웹 인스톨러·라이선스 키 화면**은 여전히 실행 중에 properties를 쓴다(R-023, R-028).
- 테스트 메일 전송(`/admin/mail/sendtest`)은 외부 SMTP가 필요해서 로컬에서 끝까지 확인하지 않았다. 이 메서드의 코드는 바꾸지 않았다.
- 화면 자동화 테스트가 없어서 F7은 HTML 응답 내용으로만 확인했다(브라우저 렌더링은 보지 않음).
