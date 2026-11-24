# 01. Redis 및 실시간 알림 제거 — 구현 요약

| 항목 | 내용 |
|---|---|
| 요구사항 | R-001 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `03-remove-notification`(남은 알림 기능 전체 제거) |
| 계획 | `02_plan/03_architecture/01-remove-redis.md` |
| 커밋 | `6d92ce1` Remove Redis and realtime notification popup |
| 일자 | 2026-11-22 |

> **이후 변경 (2026-11-22)**: `03-remove-notification`으로 알림 기능 전체(DB 저장, 배지, `/user/alarm`, 수신 설정)를 제거했다. 아래 "현재 동작"은 이 작업 직후의 상태이고, 최신 상태는 `03_build/01_feature/03-remove-notification.md`를 본다. 이 작업에서 바꾼 `notification.js`와 `taskbar.jsp`도 03에서 삭제되었다.

## 이 작업 직후 동작 (사용자 관점)
- 알림이 발생하면 DB에만 저장된다. 사용자는 하단 배지(페이지를 불러올 때 갱신)와 `/user/alarm` 목록에서 확인한다.
- 실시간 팝업과 "실시간 팝업" 체크박스는 없다.
- 알림을 발생시키는 요청(공감, 즐겨찾기, 인맥 추가, 공간 가입·초대)에서 Redis 연결을 기다리며 생기던 지연(최대 2초)이 없어졌다.

## 변경 내역

### 백엔드
| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `src/org/gliderwiki/web/system/notification/NotificationComponent.java` | Redis PUBLISH 컴포넌트 |
| 삭제 | `src/org/gliderwiki/framework/util/SimpleAesStringCipherManager.java` | 채널 이름 암호화 |
| 삭제 | `src/org/gliderwiki/framework/util/SimpleAesStringCipherManagerFactory.java` | |
| 수정 | `src/org/gliderwiki/web/wiki/common/service/CommonServiceImpl.java` | 실시간 발행 블록, `realNotiView`, `changeRealTimeView`, 쓰지 않는 import 제거 |
| 수정 | `src/org/gliderwiki/web/wiki/common/service/CommonService.java` | 메서드 선언 2개 제거 |
| 수정 | `src/org/gliderwiki/web/wiki/common/dao/CommonDao.java`, `CommonDaoImpl.java` | 메서드 2개와 쓰지 않는 import 제거 |
| 수정 | `src/org/gliderwiki/sql/CommonManage.xml` | `CommonManage.realNotiView`, `CommonManage.changeRealTimeView` 제거 |
| 수정 | `src/org/gliderwiki/web/system/notification/NotificationController.java` | `/noti/view/update`, `/noti/view/check` 제거 (`/noti/newNotiCount`는 유지) |
| 수정 | `src/org/gliderwiki/web/system/interceptor/GlobalRequestAttributesInterceptor.java` | `loginUserChannel`, `viewAlarm` 속성과 cipher 필드 제거 |
| 수정 | `src/org/gliderwiki/install/InstallPropertyUtil.java` | `alarm.key`를 쓰지 않도록 변경 |

### 설정과 라이브러리
| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `WebContent/WEB-INF/spring/applicationContext/applicationContext-redis.xml` | |
| 삭제 | `WebContent/WEB-INF/spring/properties/jdbc/redis.properties` | |
| 수정 | `applicationContext-global-settings.xml` | redis import와 `notiCipherManager` 빈 제거 |
| 수정 | `applicationContext-servlet.xml` | 인터셉터의 `notiCipherManager` property 제거 |
| 수정 | `applicationContext-jdbc.xml` | `propertyConfigurer`에서 `redis.properties` 제거 |
| 수정 | `WebContent/WEB-INF/spring/properties/config/config.properties` | `alarm.key` 제거 |
| 삭제 | `WebContent/WEB-INF/lib/jedis-2.1.0.jar`, `spring-data-redis-1.0.1.RELEASE.jar` | |

### 프론트엔드
| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `WebContent/resource/glider/common/socket.io.js` | |
| 수정 | `WebContent/resource/glider/common/notification.js` | `Perception`이 인자를 받지 않고 `showNewNotiCount()`만 실행 |
| 수정 | `WebContent/WEB-INF/views/decorators/default.jsp`, `guest.jsp` | `socket.io.js` 로드 제거, `new GliderWiki.Notification.Perception().process()` |
| 수정 | `WebContent/WEB-INF/views/common/include/jsconstants.jspf` | `GliderWiki.LoginUser.alarmChannel` 제거 |
| 수정 | `WebContent/WEB-INF/views/common/notification/taskbar.jsp` | 실시간 팝업 체크박스와 `.layer_alimi` 제거 |
| 수정 | `WebContent/WEB-INF/views/list.jsp` | 개발용 페이지의 redis 테스트 출력 제거 |

## 제거된 설정 키와 엔드포인트
- 설정 키: `redis.server.host`, `redis.server.port`, `redis.server.maxActive`, `alarm.key`
- 엔드포인트: `POST /noti/view/update`, `GET /noti/view/check`

## 의도적으로 남긴 것
- `we_profile.we_noti_checked` 컬럼과 `WeProfile.we_noti_checked` 필드 (스키마 변경 회피)
- 인터셉터의 `commonService` 주입 (지금은 쓰지 않음, XML 변경 최소화)
- `alimi.css`의 `.layer_alimi` 스타일 (영향 없음)
- `build/classes`의 옛 `CommonManage.xml` (Eclipse 빌드 산출물)
