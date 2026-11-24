# 03. 알림 기능 전체 제거 — 구현 요약

| 항목 | 내용 |
|---|---|
| 요구사항 | R-004 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/03-remove-notification.md` |
| 이후 변경 | `24-spring-boot`(변경 SQL `migration/20261122_hide_alarm_menu.sql`을 Flyway 기준선 V1에 포함하고 파일은 지움) |
| 커밋 | `5b29ab4` |
| 일자 | 2026-11-22 |

## 현재 동작 (사용자 관점)
- 알림 기능이 없다. 위키 등록·수정, 공감, 즐겨찾기, 인맥 추가, 공간 가입·초대를 해도 알림이 생기지 않는다. 각 기능의 원래 동작(저장, 포인트 적립)은 그대로다.
- 하단 알림 바(배지)와 '내 정보 > 알람관리' 메뉴, `/user/alarm` 화면이 없다.
- 제거된 주소: `GET /user/alarm`, `GET /noti/newNotiCount`(404), `GET /nodeTest`(404), DWR `UserAlarmService`(501)

## 변경 내역

### 알림을 호출하던 곳 (원래 기능은 유지, 알림 호출만 제거)
| 파일 | 위치 |
|---|---|
| `web/wiki/parser/controller/WikiController.java` | 위키 등록(`SPACE_NEW_POST`), 위키 수정(`WIKI_EDIT`), 주석 처리돼 있던 알림 코드 |
| `web/wiki/parser/service/WikiFunctionServiceImpl.java` | 공감(`updateAgreeUserInsert`), 인맥 추가(`addUserFriend`), 즐겨찾기(`addWikiFavorite`). 알림에만 쓰던 `getWikiInfo`·`getUserInfo` 조회도 제거 |
| `web/wiki/common/service/CommonServiceImpl.java` | 즐겨찾기(`addFavorite`)의 알림 블록 |
| `web/space/service/SpaceService.java` | 가입 신청(`joinRequest`), 초대(`inviteRequest`). 알림에만 쓰던 `getWeSpaceInfo`·`getUserInfo` 조회도 제거 |
| `web/user/service/UserConnectionServiceImpl.java` | 인맥 추가(`addWeFriends`) |

### 제거한 메서드·쿼리·설정
| 파일 | 내용 |
|---|---|
| `CommonService` / `CommonServiceImpl` | `requestAlarmInfo`, `getAlarmText`, `updateAllRead` |
| `CommonDao` / `CommonDaoImpl` | `notiAllRead` |
| `sql/CommonManage.xml` | `CommonManage.updateAllRead`. `updateFavorite`의 잘못 복사된 주석도 바로잡음 |
| `sql/MemberManage.xml` | `MemberManage.getUserMetaInfoList`, `MemberManage.getUserAlarmList` |
| `user/controller/MyInfoController.java` | `/user/alarm` 핸들러, `userAlarmService` 필드 |
| `main/controller/MainController.java` | `/nodeTest` (알림 채널 테스트 페이지) |
| `system/SystemConst.java` | 알림 종류 상수 8개(`WIKI_EDIT` ~ `SPACE_INVITE`) |
| `spring/mybatis/mybatis-config.xml` | 별칭 `metaInfoVo`, `alarmInfoVo` |
| `spring/applicationContext/applicationContext-servlet.xml` | DWR 빈 `UserAlarmService` |
| `spring/security/applicationContext-web-security.xml` | `/user/alarm` 접근 규칙 |

### 삭제한 파일
- Java (13개): `system/notification/Notification`, `NotificationController`, `service/NotifiationService`, `user/service/UserAlarmService`, `UserAlarmServiceImpl`, `user/dao/UserAlarmDao`, `UserAlarmDaoImpl`, `domain/WeAlarmInfo`, `WeUserAlarm`, `WeMetaInfo`, `vo/AlarmInfoVo`, `MetaInfoVo`, `UserAlarmVo`
- 화면·리소스: `views/user/myinfo/userAlarm.jsp`, `views/common/notification/taskbar.jsp`, `views/main/nodeTest.jsp`, `resource/glider/common/notification.js`, `resource/glider/front/css/alimi.css`

### 화면 공통
| 파일 | 내용 |
|---|---|
| `views/common/include/default_footer.jsp` | 로그인 사용자용 알림 바 include 제거 |
| `views/decorators/default.jsp` | `alimi.css`, `notification.js`, `Perception` 호출 제거 |
| `views/decorators/guest.jsp` | `alimi.css`, `notification.js`와 알림 전용 스크립트 블록 제거 |
| `resource/glider/front/css/my.css` | `.check-alarm` 스타일 제거 |
| `views/list.jsp` | 개발용 링크 목록의 '알람관리' 제거 |

### 데이터
| 파일 | 내용 |
|---|---|
| `databases/mysql/data_insert.sql`, `2.insert_data.sql` | '알람관리'(`/user/alarm`) 메뉴 행 삭제. 새로 설치하면 메뉴가 생기지 않음 |
| `databases/mysql/migration/20261122_hide_alarm_menu.sql` (신규) | 기존 DB에서 해당 메뉴를 `we_use_yn='N'`으로 숨김 |
| `docker/mysql/initdb/04-dev-extras.sql` | 개발 계정의 알림 수신 설정 insert 제거 |

## 의도적으로 남긴 것 (사용자 결정: 테이블 유지)
- 테이블 `WE_ALARM_INFO`, `WE_USER_ALARM`, `WE_META_INFO`와 DDL 네 개, `table_list.sql`
- `data_insert.sql`의 `we_meta_info` 기본 데이터 8행
- `WE_PROFILE.WE_NOTI_CHECKED` 컬럼, `WeProfile.we_noti_checked` 필드, 회원가입(`LoginServiceImpl`)과 인스톨러(`SingleDatasourceDao`)가 이 컬럼에 'Y'를 넣는 코드
