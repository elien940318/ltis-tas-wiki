# 11. 메일 기능 전체 제거, 가입 계정 관리자 승인 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-033 |
| 계획 | `02_plan/01_feature/11-remove-mail.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker (`docker compose --profile app`, MySQL 5.7). **배포하지 않음** (DEV/PROD 환경 없음) |

## 결과
| ID | 항목 | 명령·방법 | 결과 |
|---|---|---|---|
| B1 | 빌드 | `mvnc -q -DskipTests package` | ✅ exit 0 |
| B4 | 단위 테스트 | `mvnc test` (마지막 코드 변경 뒤 다시 실행) | ✅ `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` |
| B2 | 기동 | `docker compose restart app` (run.sh가 `mvn clean package`) | ✅ `initialization completed` 3줄, `SEVERE` 0, `/` 200. 배포본에 `mail` jar 없음(`activation-1.1.1.jar`만), 지운 클래스 없음 |
| B3 | 메일 참조 | 아래 패턴 1 (`src`, `pom.xml`, DDL·ERD 제외) | ✅ 1건: `pom.xml`의 log4j `javax.mail` 제외 설정(메일 jar를 끌어오지 않게 하는 것이라 유지) |
| F9 | 가입 | `POST /registUser` | ✅ `"rtnResult":1`, `WE_USER_AUTH_YN = 'N'`, `WE_USER_AUTH` NULL, 프로필 1행, `we_send_mail` 0행 |
| F9 | 중복 확인 | 승인 대기 계정의 아이디·닉네임으로 `/checkUesrId`, `/checkUesrNick` | ✅ 둘 다 `"status":"FAIL"`(중복), 새 아이디는 SUCCESS |
| F9 | 중복 가입 | 같은 아이디로 다시 가입 → 다른 아이디로 가입 | ✅ 첫 번째 `"result":"FAIL"`(행 수 그대로), 두 번째 SUCCESS (실패 뒤 트랜잭션이 남지 않음) |
| F9 | 승인 전 로그인 | 화면과 같은 요청(`spring-security-fail-redirect=/index?login_error=true`) | ✅ 302 → `/index?login_error=true`, 첫 화면에 "관리자 승인을 기다리는 계정입니다. 승인 후 로그인할 수 있습니다." 비밀번호 오류·없는 아이디는 "아이디 또는 비밀번호가 틀립니다." (수정 전에는 승인 대기 로그인이 **500**이었음) |
| F9 | 관리자 회원 상세 | DWR `AdminGroupService.getUserProfileInfo(승인 대기 회원)` | ✅ `we_user_auth_yn:"N"`, 아이디가 들어 있음 (수정 전에는 사용자 정보가 `null`이라 상세·승인 버튼이 그려지지 않았음) |
| F9 | 승인 권한 | `POST /admin/user/approve` | ✅ 비로그인 302(로그인으로), 일반 사용자(등급 1) 거부(아래 남은 위험 참고), 두 경우 모두 DB 그대로 `N` |
| F9 | 승인 | 관리자로 같은 요청 | ✅ `"result":"SUCCESS"`, `WE_USER_AUTH_YN = 'Y'`, 승인일 기록. 다시 요청하면 `FAIL`(0행), 이미 승인된 관리자 계정도 `FAIL` |
| F9 | 승인 후 로그인 | 로그인 후 `/user/profile` | ✅ 302, `weUserIdx`가 새 회원 번호 |
| F7 | 제거한 경로 | 관리자 쿠키로 요청 | ✅ `/authUser/1-1234`, `POST /findIdPassword`, `/admin/mail`, `/admin/mail/sendtest`, `POST /downloadWiki` 모두 404. `/download/v1.0.0`은 아래 남은 위험 |
| F7 | 관리자 화면 | `/admin/user`, `/admin/filter`, 승인대기회원보기(`authYn=N`) | ✅ 모두 200, "승인대기회원보기" 버튼, 상단 "시스템관리" 링크가 `/admin/filter`, 메일 메뉴 없음, 목록에 승인 대기·승인 회원 모두 표시 |
| — | 아이디 찾기 | DWR `LoginService.findUserIdDWR(비밀번호, 닉네임)` | ✅ `rtnResult:1`, `new***@taswiki.local` |
| S1·S2 | 첫 화면·가입 화면 | `/index`, `/join` | ✅ 200, "다운로드" 0건, 가입 안내에 "관리자가 승인하면" |
| F1 | 로그인 | 관리자·사용자 | ✅ 302, 302 |
| F5 | 내 정보 | `/user/profile` | ✅ 200 |
| F10 | 로그 | 시나리오 동안의 로그(아이디 중복 가입 실패 포함) | ✅ `[###SQL`, `ResultSetCollectorPrinter`, `we_user_pwd`, `INSERT INTO WE_USER`, `taswiki1234`, 사용자 키 앞 20자, 암호문 0건. 중복 실패는 `Duplicate entry '...' for key 'WE_USER_ID'` 원인만 남음 (log4j 수정 전에는 값이 채워진 INSERT가 ERROR로 남았음) |
| D1 | 매퍼 | 지운 쿼리 ID(`updateUserAuth`, `getCurrentMailIdx`)를 부르는 코드 0건, 새 쿼리(`approveUser`)는 F9에서 실행 | ✅ |
| F8 | 인스톨러 | 컴파일과 B2 기동 | ✅ (설치를 처음부터 실행하지는 않음, 아래 남은 위험) |
| — | 줄바꿈 | 바뀐 파일마다 CR 수 = LF 수 | ✅ (`local-dev-environment.md`가 `sed -i`로 LF가 됐던 것을 되돌림) |
| — | 정리 | 시험 계정 `newbie*` 삭제 | ✅ `we_user`에 개발 계정 2개만 남음 |

패턴 1 (B3):
```bash
grep -rnE "SendMailSMTP|WeSendMail|javax\.mail|mail\.properties|getMailPropertyInfo|CreateMailProperties|sendMailAuth|findUserPassword|updateUserAuth|authUser|downloadWiki|sendActiveKey|admin/mail|weSendStatus|we_send_mail|getCurrentMailIdx|findIdPassword|JOIN_MAIL_ERROR|linkYn|DownloadService" src pom.xml | grep -v "databases/"
```

## 검증 중 발견해서 고친 것
1. 지운 클래스의 `.class`가 앱 컨테이너의 빌드 출력에 남아 기동 실패 → `run.sh`를 `mvn clean package`로.
2. 승인 대기 로그인이 500 → `DisabledException`으로 변환.
3. 첫 화면이 승인 대기도 "비밀번호가 틀립니다"로 안내 → 승인 대기 안내 분기.
4. 관리자 회원 상세가 승인 대기 회원을 조회하지 못함 → 승인 여부와 관계없이 조회.
5. SQL 오류 로그에 비밀번호 키·암호문 → log4jdbc 오류 로거 off.

## 남은 위험
- **보안 설정에 기본 거부 규칙이 없다.** 목록에 없는 경로는 누구나 호출할 수 있다(예: `/admin/filter/create`, 관리자용 DWR 메서드). 새 승인 경로는 보안 설정과 컨트롤러 양쪽에서 막았지만 기존 경로는 그대로다. → 새 요구사항 R-036으로 등록(4단계 Security 5 전환 때 기본 거부로).
- 일반 사용자가 관리자 POST 경로를 호출하면 접근 거부 처리기가 GET 전용 오류 화면으로 포워드하면서 500이 난다(기존 동작, 요청은 거부됨). R-036에서 함께 본다.
- `/download/...` 경로는 지운 다운로드 컨트롤러 대신 위키 첨부 다운로드 핸들러(`WikiController`의 `@RequestMapping("/download")`)로 가서 리다이렉트가 반복된다. 화면에서 이 경로로 가는 링크는 모두 지웠다. 주소를 직접 치면 브라우저가 "리다이렉트가 너무 많음"을 보여 준다.
- 비밀번호 찾기가 없다. 관리자 비밀번호 초기화(R-034)는 6단계다.
- ~~승인 버튼 클릭(JS)은 브라우저로 확인하지 않았다.~~ → 2026-11-23 사용자가 브라우저로 확인함(R-038 검증 기록 `04_verify/01_feature/14-approve-default-group.md` "브라우저 확인").
- 인스톨러 화면에는 메일 입력란이 남아 있다(값은 쓰지 않음). 인스톨러는 R-023에서 제거한다.
- git 이력에 원본 GLiDER의 Gmail 계정 비밀번호가 남아 있다(R-028에서 그 계정을 쓰지 않는다는 것만 확인).
