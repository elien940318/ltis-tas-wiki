# 11. 메일 기능 전체 제거, 가입 계정 관리자 승인 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-033 |
| 이후 변경 | `14-approve-default-group`(승인할 때 기본 그룹에 넣음), `45-admin-member-screens`(가입 승인을 React 회원 화면과 `POST /api/admin/users/{회원}/approve`로) |
| 계획 | `02_plan/01_feature/11-remove-mail.md` |
| 검증 | `04_verify/01_feature/11-remove-mail.md` |
| 구현일 | 2026-11-23 |

## 지운 것
| 대상 | 파일 |
|---|---|
| 메일 발송 | `util/SendMailSMTP.java`, `web/domain/WeSendMail.java`, `WEB-INF/spring/properties/config/mail.properties`, `pom.xml`의 `javax.mail` |
| 가입 인증 링크 | `LoginController.authUser`(`/authUser/{code}`), `LoginService(Impl).updateUserAuth`, `LoginDao(Impl).updateUserAuth`, `MemberManage.updateUserAuth`, `views/user/login/userAuth.jsp`, 보안 설정·데코레이터의 `/authUser/*` |
| 비밀번호 찾기 | `LoginController.findIdPassword`(`/findIdPassword`), `LoginService(Impl).findUserPassword`, `jquery-search-user.js`의 비밀번호 찾기 입력란과 처리기 |
| 메일 발송 기록 | `LoginDao(Impl).getCurrentMailIdx`, `MemberManage.getCurrentMailIdx`, `AdminManage.xml`의 `we_send_mail` 하위 조회 4곳, `MailSendUserVo`의 `weInsDate`·`weSendStatus` |
| 관리자 메일 설정 | `SystemController.adminMail`·`adminMailSendTest`(`/admin/mail`, `/admin/mail/sendtest`), `views/admin/system/mailMgr.jsp`, 관리자 메뉴 "전송 메일 계정설정", 보안 설정의 `/admin/mail` |
| 다운로드(원본 배포 사이트용) | `web/download/controller/DownloadController.java`, `web/download/service/DownloadService(Impl).java`, `views/download/download.jsp`, `index.jsp`의 "다운로드" 버튼, `MainController`의 `linkYn`, 보안 설정의 `/download*` |
| 인스톨러의 메일 | `InstallPropertyUtil.CreateMailProperties`, `PropertyUtil.getMailPropertyInfo`, `InstallController`의 메일 저장·발송 |
| 그 밖에 | `SystemConst.JOIN_MAIL_ERROR`, `userMgr.jsp`의 가입메일 재전송 흔적(주석 처리된 버튼, 빈 처리기), `join.jsp`의 메일 오류 분기와 주석 처리된 옛 콜백 |

## 바꾼 것
### 가입
- `LoginService.sendMailAuth(WeUser, HttpServletRequest)` → `registUser(WeUser)`. 사용자·프로필을 저장하고 `WE_USER_AUTH_YN = 'N'`으로 둔다. 인증 코드(`WE_USER_AUTH`)는 만들지 않는다.
- 트랜잭션: 전에는 `DBHandleException`만 롤백했다. 이제 다른 예외(예: 아이디 고유 제약 위반)에서도 끝나지 않은 트랜잭션을 롤백하고 예외를 다시 던진다.
- 아이디·닉네임 중복 확인(`/checkUesrId`, `/checkUesrNick`)이 승인 대기 계정도 센다(`WE_USER_AUTH_YN = 'Y'` 조건 제거).
- `join.jsp`: 안내 문구를 "가입 후 관리자가 승인하면 로그인할 수 있습니다", 완료 안내를 "가입 신청이 접수되었습니다. 관리자가 승인하면 로그인할 수 있습니다."로.

### 로그인
- `message.xml`의 `account.notauthentication`: "관리자 승인을 기다리는 계정입니다. 승인 후 로그인할 수 있습니다."
- `GliderwikiAuthenticationProvider`: 승인 대기 예외(`AuthenticationNotException`, `RuntimeException`)를 그대로 던져서 **500 오류**가 나던 것을 Spring Security의 `DisabledException`으로 바꿨다. 이제 실패 처리기를 거쳐 첫 화면으로 돌아간다.
- `index.jsp`: 로그인 실패 시 항상 "아이디 또는 비밀번호가 틀립니다"를 보여 주던 것을, `DisabledException`이면 승인 대기 안내를 보여 주도록 바꿨다.

### 관리자 승인 (새 기능)
조사해 보니 기존 "인증처리" 버튼은 처리기가 비어 있어서 동작하지 않았다. 새로 만들었다.
- `POST /admin/user/approve`(`GroupController.approveUser`, 파라미터 `weUserIdx`): 승인 대기 회원만 `WE_USER_AUTH_YN = 'Y'`, `WE_USER_AUTH_DATE = now()`(`AdminManage.approveUser`). 응답은 `json_`(`result` SUCCESS/FAIL/FORBIDDEN, `rtnResult` 바뀐 행 수). 처리 결과와 처리자를 info로 남긴다.
- 권한: 보안 설정 `leastLevel(9)`(POST)과 컨트롤러의 로그인 사용자 등급 확인(9 미만이면 403 응답) 두 겹.
- `AdminUserService(Impl)`·`AdminUserDao(Impl).approveUser` 추가.
- `AdminGroupServiceImpl.getUserProfileInfo`(관리자 회원 상세, DWR): `CommonService.getUserInfo`가 승인된 회원만 조회해서 승인 대기 회원의 상세가 비어 보였다(버튼을 누를 수 없음). 승인 여부와 관계없이 `entityService`로 조회하도록 바꿨다. `CommonService.getUserInfo`는 다른 곳에서 많이 써서 그대로 뒀다.
- `userMgr.jsp`: "미인증회원보기" → "승인대기회원보기", 목록 열 "인증" → "승인", 상세의 "인증여부/미인증/인증처리/인증완료" → "가입승인/승인 대기/승인/승인 완료". 승인 버튼은 나중에 그려지므로 `.live("click")`로 연결하고, 승인 후 상세를 다시 불러온다. 메일 상태 열은 빈 칸으로.

### 그 밖에
- `SystemController`: 메일 메서드 제거. 관리자 상단 메뉴 "시스템관리"는 접근 제어(`/admin/filter`)로 간다.
- `InstallController`: 마지막 단계(`/admin/install/mailSend`, URL은 인스톨 화면이 써서 유지)를 `finishInstall`로 바꿨다. `config.properties` 생성과 설치 완료(`init.properties`) 표시만 한다.
- `log4j.xml`: `jdbc.audit`·`jdbc.sqlonly`·`jdbc.sqltiming`을 `off`로. log4jdbc는 SQL 오류가 나면 이 세 로거에 **값이 채워진 SQL**을 ERROR로 남긴다(검증 중 아이디 중복 가입에서 `we_user_key`·`we_user_pwd` 값이 남는 것을 확인). 오류 원인은 MyBatis·Spring 예외로 앱 로그에 남는다.
- `docker/app/run.sh`: `mvn package` → `mvn clean package`. 소스를 지워도 이전 빌드 출력의 `.class`가 남아 기동이 실패했다(`NoClassDefFoundError: javax/mail/MessagingException`, 지운 `DownloadServiceImpl.class`가 남아 있었음).

## 현재 동작
- 메일을 보내는 기능이 없다. 배포본에 `javax.mail` jar가 없다.
- 가입하면 승인 대기 상태가 되고, 승인 전에 로그인하면 승인 대기 안내가 나온다. 관리자가 회원 관리 → 회원 상세에서 "승인"을 누르면 로그인할 수 있다.
- 비밀번호 찾기 탭에는 "관리자에게 비밀번호 초기화를 요청하세요" 안내만 있다. 아이디 찾기는 그대로다.

## 문서
- `runtime-architecture.md`: Gmail SMTP 제거, "회원 가입과 로그인" 절 추가, 로그 규칙에 SQL 오류 로그 추가, `mvn clean package`, 시크릿 항목
- `local-dev-environment.md`: `mvn clean package`
- `README.md`(루트), `CLAUDE.md`(시크릿 목록, 메일 기능 없음), `sdd/README.md`(진행 현황 보는 법, 환경 메모)
- `regression_verification.md`: F7(시스템관리), F9(가입·승인)으로 교체. `04_verify/10_test/README.md`: 시나리오 교체, 한계 갱신

## 회귀 범위
계획의 표와 같다: B1~B4, S1·S2, F1, F5, F7, F8(컴파일·경로), F9, F10, D1, 관리자 회원 관리.
