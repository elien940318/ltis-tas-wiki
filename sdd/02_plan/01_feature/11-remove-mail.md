# 11. 메일 기능 전체 제거, 가입 계정 관리자 승인 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-033 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계 "Boot 이전 사전 정리"의 두 번째 작업 |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `14-approve-default-group`(승인할 때 기본 그룹에 넣음), `45-admin-member-screens`(가입 승인을 React 회원 화면과 `POST /api/admin/users/{회원}/approve`로) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/01_feature/11-remove-mail.md` |
| 검증 기록 | `04_verify/01_feature/11-remove-mail.md` |

## 배경
사내 내부망 전용이라 SMTP 메일이 필요 없고, 나중에 다른 프로젝트의 계정을 연동한다(R-035). 그때까지 로그인은 자체 ID/PW로 한다(R-034). 메일 인증을 없앤 뒤 가입한 계정은 **관리자 승인**으로 활성화한다(2026-11-23 사용자 결정).

## 조사 결과 (2026-11-23)
- **지금 회원가입은 동작하지 않는다.** `LoginServiceImpl.sendMailAuth`가 사용자·프로필 저장과 메일 발송을 한 트랜잭션으로 묶어서, 메일 발송에 실패하면 가입 전체가 롤백된다. 메일 설정이 원본 GLiDER의 Gmail 계정이라 발송은 실패한다.
- **관리자 "인증처리" 버튼은 동작하지 않는다.** `userMgr.jsp`의 `#we_user_auth_ok` 클릭 함수가 비어 있고, 버튼은 나중에 그려지는 HTML이라 바인딩도 걸리지 않는다. 같은 화면의 "강제탈퇴" 버튼도 같다(이번 범위 아님). → 승인 기능을 **새로 만든다.**
- 아이디·닉네임 중복 확인(`/checkUesrId`, `/checkUesrNick`)이 인증된 계정(`WE_USER_AUTH_YN='Y'`)만 센다. 승인 대기 계정이 생기면 같은 아이디로 다시 가입하려다 DB 고유 제약(`WE_USER_ID UNIQUE`) 오류가 난다. → 모든 계정을 센다.
- 미인증 계정의 로그인 메시지가 "이메일인증을 거치지 않았습니다"다(`message.xml`).
- 보안 설정에 "나머지 경로는 막는다"는 기본 규칙이 없어서 목록에 없는 경로는 누구나 호출할 수 있다(예: `/admin/filter/create`). 새 승인 경로는 보안 설정과 컨트롤러 양쪽에서 막는다. 기존 경로 전체 정리는 범위 밖이다(남은 위험으로 기록, 4단계 Security 5 전환 때 기본 거부로 바꾸는 것을 제안).
- 메일을 쓰는 곳: 가입 인증, 비밀번호 찾기, 관리자 메일 설정·테스트 메일, 관리자 회원 목록의 메일 발송일·상태(`AdminManage.xml`의 `we_send_mail` 하위 조회 4곳), 인스톨러 마지막 단계, Active Key 다운로드(`/download/{version}`, `/downloadWiki`, 원본 배포 사이트용. 내려받을 zip 파일도 저장소에 없음).

## 결정
- **가입**: 사용자·프로필을 저장하고 `WE_USER_AUTH_YN='N'`(승인 대기)으로 둔다. 인증 코드(`WE_USER_AUTH`)는 만들지 않는다. 완료 안내는 "관리자 승인 후 로그인할 수 있습니다".
- **승인**: `POST /admin/user/approve`(`weUserIdx`)를 새로 만든다. 승인 대기 계정만 `WE_USER_AUTH_YN='Y'`, `WE_USER_AUTH_DATE=now()`로 바꾼다. 보안 설정(레벨 9)과 컨트롤러(로그인 사용자 등급 9 확인)에서 모두 막는다. DWR이 아닌 일반 Spring MVC + JSON으로 만든다(R-022 방향).
- **비밀번호 찾기**: 기능을 지우고, 팝업의 "비밀번호 찾기" 탭에는 "관리자에게 문의하세요" 안내만 둔다. **아이디 찾기는 유지한다**(메일과 관계없음, 화면에 가려서 보여 줌). DWR(`findUserIdDWR`)이라 R-022에서 REST로 바꾼다.
- **인스톨러**: R-023에서 통째로 지운다. 여기서는 마지막 단계(`/admin/install/mailSend`)에서 `mail.properties` 생성과 메일 발송만 빼고, `config.properties`·설치 완료(`init.properties`) 처리는 남긴다. 인스톨러 화면의 메일 입력란은 R-023에서 화면과 함께 지운다.
- **다운로드 기능**(`/download/{version}`, `/downloadWiki`)은 원본 배포 사이트 기능이므로 화면·컨트롤러·서비스를 모두 지운다. 첫 화면(`index.jsp`)의 "다운로드" 버튼도 지운다.
- `MailSendUserVo`는 관리자 회원 목록 전체에 쓰는 VO라 이름은 그대로 두고, 메일 필드(`weInsDate`, `weSendStatus`)만 지운다. 이름 변경은 R-032(이름 정리)와 함께 한다.
- `javax.mail` 의존성을 지운다. `javax.activation`은 다른 라이브러리가 쓸 수 있고 JDK 8에도 있어서 그대로 둔다.

## 범위
**포함**
- 삭제: `util/SendMailSMTP`, `web/domain/WeSendMail`, `web/download/*`, `views/download/download.jsp`, `views/user/login/userAuth.jsp`, `views/admin/system/mailMgr.jsp`, `WEB-INF/spring/properties/config/mail.properties`
- `LoginController`·`LoginService(Impl)`·`LoginDao(Impl)`·`MemberManage.xml`: 인증 링크(`/authUser/{code}`, `updateUserAuth`), 비밀번호 찾기(`/findIdPassword`, `findUserPassword`), 메일 발송 기록(`getCurrentMailIdx`) 제거, 가입(`sendMailAuth` → `registUser`)에서 메일 제거, 중복 확인 조건 수정
- `SystemController`: 메일 설정·테스트 메일 제거. 관리자 메뉴 "시스템관리"의 첫 화면을 접근 제어(`/admin/filter`)로
- `GroupController`·`AdminUserService(Impl)`·`AdminUserDao(Impl)`·`AdminManage.xml`: 승인 기능 추가, 메일 하위 조회 제거. `userMgr.jsp`: 승인 버튼 연결, 메일 상태 표시와 재전송 흔적 제거
- `InstallController`·`InstallPropertyUtil`·`PropertyUtil`: 메일 관련 메서드 제거
- `message.xml`(미인증 로그인 메시지), `join.jsp`(안내 문구), `jquery-search-user.js`(비밀번호 찾기 탭), `index.jsp`(다운로드 버튼), `MainController`(`linkYn`)
- 보안 설정·데코레이터: `/authUser/*`, `/download*`, `/admin/mail` 규칙 제거, `/admin/user/approve` 추가
- `pom.xml`: `javax.mail` 제거. `SystemConst.JOIN_MAIL_ERROR` 제거
- 문서: `runtime-architecture.md`(Gmail SMTP 제거), `README.md`, `CLAUDE.md`(시크릿 목록), 회귀 기준·검증 시나리오(F7·F9 교체)

**제외**
- `we_send_mail` 테이블 삭제(R-029), `WE_USER_AUTH` 컬럼(R-034 이후 판단), DDL·ERD 파일
- 아이디 이메일 형식 강제 해제, 관리자 비밀번호 초기화(R-034, 6단계)
- 인스톨러 화면의 메일 입력란(R-023)
- "강제탈퇴" 버튼(동작하지 않는 기존 기능, 메일과 무관)
- 관리자 경로 전체의 접근 제어 정리(남은 위험으로 기록)

## 완료 기준
- [x] B3: `src`(main·test)와 `pom.xml`에서 `SendMailSMTP|WeSendMail|javax\.mail|mail\.properties|getMailPropertyInfo|sendMailAuth|findUserPassword|updateUserAuth|authUser|downloadWiki|sendActiveKey|admin/mail|weSendStatus|we_send_mail` 0건(인스톨러 화면 `install.jsp`의 메일 입력란은 R-023 범위로 예외)
- [x] 가입 → 승인 대기(N) → 승인 전 로그인 거부(안내 메시지) → 관리자 승인 → 로그인 성공
- [x] 승인 대기 계정과 같은 아이디·닉네임은 중복으로 판정
- [x] 승인 경로: 비로그인·일반 사용자는 거부, 이미 승인된 계정은 바뀌지 않음
- [x] `/authUser/1-1234`, `/findIdPassword`, `/admin/mail`, `/admin/mail/sendtest`, `/download/v1.0.0`, `/downloadWiki`가 404(또는 동작 안 함)
- [x] 관리자 회원 목록·미인증 회원 보기·회원 상세가 열린다
- [x] 아이디 찾기(DWR)가 그대로 동작한다
- [x] B1, B2, B4(16건 실패 0), F1, F5, F10(로그), D1
- [x] 줄바꿈이 바뀐 파일 없음
- [x] 배포 환경이 없으므로 배포하지 않는다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1~B4 | 클래스·메서드 삭제와 시그니처 변경, `pom.xml` 변경 |
| ✅ | S1, S2 | `index.jsp`(게스트 첫 화면)와 공통 헤더의 가입 링크 |
| ✅ | F1 | 로그인(미인증 계정 처리, 메시지) |
| ✅ | F5 | 내 정보(로그인 서비스를 공유) |
| ✅ | F7 | 관리자 메일 설정 → 제거 확인으로 바뀜. 관리자 시스템관리 메뉴 |
| ✅ | F8 | 인스톨러 컨트롤러 변경. 로컬에서 끝까지 실행할 수 없으므로 컴파일과 경로 접근만 확인 |
| ✅ | F9 | 가입 인증 링크 → 가입·승인 흐름으로 바뀜 |
| ✅ | F10 | 로그에 비밀번호 정보가 남지 않음 |
| ✅ | D1 | 매퍼 쿼리 삭제·추가 |
| ✅ | 관리자 회원 관리 | `/admin/user` 목록·미인증 보기·상세(DWR) |
| ⛔ | F2~F4, F6 | 바뀌지 않음 |
| ⛔ | D2 | 스키마 변경 없음 |

## 실행 체크리스트
- [x] 1. 조사, 결정, 계획 작성
- [x] 2. 메일 코드·화면 삭제
- [x] 3. 가입·로그인 흐름 수정
- [x] 4. 관리자 승인 기능
- [x] 5. 설정·의존성·문서
- [x] 6. 검증
- [x] 7. sdd 기록, 요구사항 대장, 커밋·푸시

## 현재 메모
- CRLF 파일은 `sed -b`, 넣는 줄 끝에 CR.

## 검증 방법
`04_verify/01_feature/11-remove-mail.md`에 기록한다.

## 검증 중 추가로 한 것 (2026-11-23)
계획에 없던 수정이다. 자세한 내용은 구현·검증 기록에 있다.
- `docker/app/run.sh`를 `mvn clean package`로 (지운 클래스가 남아 기동 실패)
- 승인 대기 로그인 500 → `DisabledException`, 첫 화면에 승인 대기 안내
- 관리자 회원 상세(`AdminGroupServiceImpl.getUserProfileInfo`)가 승인 대기 회원도 조회
- log4jdbc의 SQL 오류 로거(`jdbc.audit`·`jdbc.sqlonly`·`jdbc.sqltiming`) off (가입 실패 시 비밀번호 키가 남음)
- 기본 거부 규칙이 없는 보안 설정은 R-036으로 등록
