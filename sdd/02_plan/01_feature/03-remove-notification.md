# 03. 알림 기능 전체 제거 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-004 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 |
| 이후 변경 | `24-spring-boot`(변경 SQL `migration/20261122_hide_alarm_menu.sql`을 Flyway 기준선 V1에 포함하고 파일은 지움) |
| 작성일 | 2026-11-22 |
| 선행 작업 | `02_plan/03_architecture/01-remove-redis.md` (실시간 팝업만 제거, DB 알림은 유지했음) |
| 기획 문서 | `01_planning/03_architecture/runtime-architecture.md` (알림 항목 갱신) |
| 구현 기록 | `03_build/01_feature/03-remove-notification.md` |
| 검증 기록 | `04_verify/01_feature/03-remove-notification.md` |
| 커밋 | `5b29ab4` (코드·데이터) |

## 배경
01-remove-redis에서는 실시간 팝업만 지우고 알림 저장, 배지, 목록은 남겼다. 사용자가 알림 기능 전체를 지우기로 결정해서(2026-11-22) 나머지도 모두 제거한다.
남겨 둔 알림 저장 경로에는 기존 버그도 있었다. 위키나 공간 정보가 없는 알림은 NOT NULL 제약 때문에 저장되지 않는다. 이 작업으로 해당 코드도 함께 사라진다.

## 범위
**제거**
- 알림 생성: `CommonService.requestAlarmInfo`, `getAlarmText`과 이를 호출하는 8곳(위키 등록·수정, 즐겨찾기 2곳, 공감, 인맥 추가 2곳, 공간 가입·초대)
- 알림 조회와 읽음: `/noti/newNotiCount`(`NotificationController`, `NotifiationService`), `CommonService.updateAllRead`, `CommonDao.notiAllRead`, `CommonManage.updateAllRead`
- 알림 목록·설정 화면: `/user/alarm`(`MyInfoController.userAlarm`), `userAlarm.jsp`, `UserAlarmService`/`Impl`(DWR `addCheckUserAlarmDWR` 포함), `UserAlarmDao`/`Impl`, `MemberManage.getUserMetaInfoList`, `getUserAlarmList`
- 하단 알림 바: `taskbar.jsp`, `notification.js`, `alimi.css`, 데코레이터와 footer의 참조
- 도메인과 VO: `WeAlarmInfo`, `WeUserAlarm`, `WeMetaInfo`, `AlarmInfoVo`, `MetaInfoVo`, `UserAlarmVo`, `Notification`
- 설정: MyBatis 별칭(`alarmInfoVo`, `metaInfoVo`), DWR 빈(`UserAlarmService`), 보안 규칙(`/user/alarm`), `SystemConst`의 알림 종류 상수 8개
- 메뉴: 기본 데이터의 '알람관리'(`/user/alarm`) 메뉴 행(`data_insert.sql`, `2.insert_data.sql`)
- 개발 시드의 알림 수신 설정(`04-dev-extras.sql`)
- 알림을 쓰는 테스트 페이지(`main/nodeTest.jsp`), `my.css`의 `.check-alarm` 스타일

**유지 (사용자 결정: 테이블 유지)**
- 테이블 `WE_ALARM_INFO`, `WE_USER_ALARM`, `WE_META_INFO`와 컬럼 `WE_PROFILE.WE_NOTI_CHECKED`: DDL은 바꾸지 않는다. 쓰지 않는 객체로 남긴다.
- `data_insert.sql`의 `we_meta_info` 기본 데이터 8행: 테이블을 남기므로 함께 유지한다.
- `WeProfile.we_noti_checked` 필드와 회원가입·인스톨러에서 이 컬럼에 'Y'를 넣는 코드: 컬럼이 남아 있어 그대로 둔다(동작 영향 없음).

**기존 DB용**
- 이미 설치된 DB에는 '알람관리' 메뉴 행이 남아 있다. 메뉴를 숨기는 SQL을 `WebContent/WEB-INF/databases/mysql/migration/`에 추가한다.

## 가정
- 배포 환경(DEV/PROD)이 없다. DEV/PROD 스키마 비교는 범위 밖이다. 스키마(DDL)도 바꾸지 않는다.
- 바뀌는 데이터는 메뉴 기본 데이터 1행이다. 로컬 환경에서 initdb와 마이그레이션 SQL로 확인한다.

## 완료 기준
- [x] 알림 관련 식별자 grep 0건 (유지하기로 한 `we_noti_checked`, DDL, `we_meta_info` 기본 데이터 제외)
- [x] 전체 컴파일 성공, Spring 컨텍스트 3개 초기화 (DB 연결 상태)
- [x] 알림을 발생시키던 기능이 정상 동작: 공감(DWR), 즐겨찾기(`/wiki/addFavorite`), 인맥 추가(`/user/addfriend`), 위키 등록(`/wiki/new`)은 가능한 범위에서 확인. 응답 성공, `WE_ALARM_INFO`에 행이 생기지 않음, 예외 로그 없음
- [x] `/user/alarm`, `/noti/newNotiCount` 404
- [x] 로그인 후 공통 레이아웃에 알림 바(`notificationCount`, `notification.js`, `alimi.css`)가 없고 페이지 200
- [x] '내 정보' 메뉴에 '알람관리'가 없음 (새 initdb, 그리고 기존 DB에 마이그레이션 SQL 적용 후)
- [x] `docker compose down -v` 후 초기화 성공

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2, B3 | 필수 |
| ✅ | S1, S2, S3 | 데코레이터 두 개와 footer를 수정함 |
| ✅ | S4 | 공통 JS(`notification.js`) 삭제 |
| ✅ | F1 | 로그인 후 레이아웃 확인 |
| ✅ | F2 | 위키 등록·수정 코드(`WikiController`) 수정 |
| ✅ | F3 | 공감·즐겨찾기·인맥 추가 서비스 수정 |
| ✅ | F4 | 공간 가입·초대(`SpaceService`) 수정. 가능한 범위에서 확인 |
| ✅ | F5 | 알림 목록 제거 확인(404) |
| ✅ | D1 | 매퍼 쿼리와 별칭 제거 |
| ✅ | D2 | 기본 데이터(메뉴) 변경. DDL은 변경 없음 |
| ⛔ | F6, F7 | 업로드와 메일 설정은 수정한 코드와 관련 없음 |
| ⛔ | F8 | 인스톨러 코드는 바꾸지 않았고(기본 데이터 SQL만 바뀜), 메일 의존으로 로컬에서 완료 불가 |

## 실행 체크리스트
- [x] 1. 백엔드: 호출하는 8곳과 `CommonService`·`CommonDao`·매퍼 정리
- [x] 2. 백엔드: 알림 컨트롤러·서비스·DAO·도메인·VO 삭제, 설정(MyBatis, DWR, 보안), `SystemConst`
- [x] 3. 프론트: 알림 바, JS, CSS, 화면, 데코레이터, footer, 테스트 페이지
- [x] 4. 데이터: 기본 메뉴 행, 개발 시드, 기존 DB용 마이그레이션 SQL
- [x] 5. 검증 (grep, 컴파일, compose 기동, 시나리오)
- [x] 6. sdd 기록 (기획 갱신, 03_build, 04_verify, 하네스·회귀 기준·로컬 환경 문서 갱신)
- [x] 7. 커밋(한글 메시지)·푸시

## 현재 메모
- 사용자 결정: 알림 테이블과 컬럼은 유지한다(AskUserQuestion, 2026-11-22).
- 작업 중 사고: Git Bash의 `sed -i`는 CRLF 파일을 LF로 바꿔 버린다. `data_insert.sql`, `2.insert_data.sql`, `CommonServiceImpl.java`에서 diff가 파일 전체로 잡혔다. 앞의 두 파일은 되돌린 뒤 `sed -b`로 다시 수정했고, `CommonServiceImpl.java`는 CRLF로 복원했다. 커밋 전에 바뀐 파일 중 CRLF→LF로 바뀐 것이 없는지 확인했다. **CRLF 파일을 sed로 고칠 때는 반드시 `sed -b`를 쓴다.**
- 하위 메뉴는 페이지 HTML이 아니라 `/menu/headerMenu` AJAX로 그려진다. 그래서 메뉴 검증은 이 API로 했다.
- `/nodeTest`(알림 채널 테스트 페이지)도 알림 전용이라 컨트롤러 매핑과 JSP를 함께 제거했다.
- 회귀 기준(`regression_verification.md`)의 S3(알림 바)와 F5(알림 목록)는 대상이 없어져서, 같은 ID를 각각 '공통 footer·헤더 메뉴'와 '내 정보 화면'으로 바꿨다.

## 검증 방법
`04_verify/01_feature/03-remove-notification.md`에 기록한다.
