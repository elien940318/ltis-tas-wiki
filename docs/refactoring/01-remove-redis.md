# 01. Redis 및 실시간 알림 제거

| 항목 | 내용 |
|---|---|
| 상태 | **구현 완료** (2026-11-22). 수동 시나리오 검증은 남아 있음 (5장 참고) |
| 작성일 | 2026-11-22 |
| 대상 | Redis Pub/Sub 기반 실시간 알림 팝업 |
| 관련 커밋 | `6d92ce1` (코드 변경) |

이 문서는 Redis를 제거한 이유와 범위, 그리고 제거 이후 운영 중 문제가 생겼을 때 참고할 내용을 정리한 것이다.

---

## 1. 배경

### 제거 전 구조
Redis는 **실시간 알림을 중계하는 용도로만** 쓰였다. 캐시나 세션 저장소로는 쓰이지 않았다.

```
[사용자 행동]  위키 추천, 즐겨찾기, 친구 추가, 스페이스 가입·초대 등
     │
     ▼
CommonServiceImpl.requestAlarmInfo()
  ├─ ① DB(WE_ALARM_INFO)에 알림 저장          ← 알림 목록의 원본 (유지)
  └─ ② NotificationComponent.sendNotification()  ← 제거 대상
          │  redisTemplate.convertAndSend(채널, 메시지)
          │  채널 = AES(alarm.key)로 암호화한 "A_{userIdx}"
          ▼
     [Redis]  PUBLISH
          ▼
     [Node.js socket.io 서버]  gliderwiki.org:3000   ← 이 저장소에 코드 없음
          ▼
[브라우저] notification.js → socket.on(채널) → 실시간 팝업 표시
```

### 제거 이유
1. **실시간 알림이 필요 없다.** 알림 목록과 배지로 충분하다.
2. **동작하지 않는 기능이다.** 구독하는 쪽인 socket.io 서버가 저장소에 없고, 외부 도메인(`gliderwiki.org:3000`)이 하드코딩되어 있다.
3. **성능 문제가 있다.** `@Async`가 붙어 있지만 `<task:annotation-driven/>` 설정이 없어서 동기로 실행된다. 그래서 Redis에 연결하지 못하면 알림이 발생할 때마다 요청이 **최대 2초**(`timeout=2000`)씩 지연된다.
4. **운영 구성이 단순해진다.** `redis.properties`에 외부 IP(`14.63.225.165`)가 하드코딩되어 있다. Redis를 빼면 Docker 운영에 필요한 구성 요소가 MySQL과 앱 두 개로 줄어든다.

---

## 2. 범위

### 유지하는 것
- 알림의 DB 저장 (`WE_ALARM_INFO`, `requestAlarmInfo()`의 insert)
- 알림 목록 화면 (`/user/alarm`)
- 하단 알림 배지 (`/noti/newNotiCount`)

### 제거하는 것 (사용자에게 보이는 변화)
- 하단 알림 바의 **"실시간 팝업" 체크박스**와 실시간 팝업 레이어

### 의도적으로 남기는 것
- DB 컬럼 `we_profile.we_noti_checked`와 `WeProfile.we_noti_checked` 필드
  - 이유: 스키마 마이그레이션과 인스톨러 DDL 변경을 피하기 위해서다. 사용하지 않는 컬럼으로 남겨 두고, 나중에 스키마를 정리할 때 함께 제거한다.
- `SecretKeyPBECipher`, `Base64Coder`: 로그인, 메일, 인스톨러에서 사용한다.
- `commons-pool-1.5.4.jar`: DBCP 커넥션 풀이 사용한다.

---

## 3. 변경 내역

### 3.1 백엔드: Redis 발행 제거
| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `src/org/gliderwiki/web/system/notification/NotificationComponent.java` | Redis PUBLISH 컴포넌트 |
| 수정 | `src/org/gliderwiki/web/wiki/common/service/CommonServiceImpl.java` | `notificationComponent` 필드와 import, "실시간 알림추가" 블록 제거. DB insert는 유지 |

### 3.2 채널 암호화(`alarm.key`) 제거
`SimpleAesStringCipherManager`는 알림 채널 이름을 만들 때만 쓰였다.

| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `src/org/gliderwiki/framework/util/SimpleAesStringCipherManager.java` | |
| 삭제 | `src/org/gliderwiki/framework/util/SimpleAesStringCipherManagerFactory.java` | |
| 수정 | `src/org/gliderwiki/web/system/interceptor/GlobalRequestAttributesInterceptor.java` | `loginUserChannel`, `viewAlarm` 속성과 cipher 필드, setter 제거 |
| 수정 | `WebContent/WEB-INF/spring/applicationContext/applicationContext-global-settings.xml` | `notiCipherManager` 빈 제거 |
| 수정 | `WebContent/WEB-INF/spring/applicationContext/applicationContext-servlet.xml` | 인터셉터의 `notiCipherManager` property 제거 |
| 수정 | `WebContent/WEB-INF/spring/properties/config/config.properties` | `alarm.key` 제거 |
| 수정 | `src/org/gliderwiki/install/InstallPropertyUtil.java` | 인스톨러가 `alarm.key`를 쓰지 않도록 변경 |

### 3.3 "실시간 팝업 on/off" 설정 제거
| 구분 | 파일 | 내용 |
|---|---|---|
| 수정 | `src/org/gliderwiki/web/system/notification/NotificationController.java` | `/noti/view/update`, `/noti/view/check` 제거 (`/noti/newNotiCount`는 유지) |
| 수정 | `CommonService.java`, `CommonServiceImpl.java`, `CommonDao.java`, `CommonDaoImpl.java` | `realNotiView`, `changeRealTimeView` 제거 |
| 수정 | `src/org/gliderwiki/sql/CommonManage.xml` | `CommonManage.realNotiView`, `CommonManage.changeRealTimeView` 쿼리 제거 |

### 3.4 프론트엔드
| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `WebContent/resource/glider/common/socket.io.js` | |
| 수정 | `WebContent/resource/glider/common/notification.js` | socket 연결, 실시간 팝업, 토글 이벤트 제거. `showNewNotiCount`만 유지 |
| 수정 | `WebContent/WEB-INF/views/decorators/default.jsp`, `guest.jsp` | `socket.io.js` 로드 제거, `Perception()`을 인자 없이 호출 |
| 수정 | `WebContent/WEB-INF/views/common/include/jsconstants.jspf` | `GliderWiki.LoginUser.alarmChannel` 제거 |
| 수정 | `WebContent/WEB-INF/views/common/notification/taskbar.jsp` | "실시간 팝업" 체크박스와 `.layer_alimi` 제거 |
| 수정 | `WebContent/WEB-INF/views/list.jsp` | 개발용 테스트 페이지의 `redisValue` 출력 제거 |

### 3.5 설정과 라이브러리
| 구분 | 파일 | 내용 |
|---|---|---|
| 삭제 | `WebContent/WEB-INF/spring/applicationContext/applicationContext-redis.xml` | |
| 삭제 | `WebContent/WEB-INF/spring/properties/jdbc/redis.properties` | |
| 수정 | `applicationContext-global-settings.xml` | redis xml import 제거 |
| 수정 | `applicationContext-jdbc.xml` | `propertyConfigurer`에서 `redis.properties` 제거 |
| 삭제 | `WebContent/WEB-INF/lib/jedis-2.1.0.jar` | |
| 삭제 | `WebContent/WEB-INF/lib/spring-data-redis-1.0.1.RELEASE.jar` | |

### 제거되는 설정 키와 엔드포인트
- 설정 키: `redis.server.host`, `redis.server.port`, `redis.server.maxActive`, `alarm.key`
- 엔드포인트: `POST /noti/view/update`, `GET /noti/view/check`

---

## 4. 비용 추정
- 수정 약 14개 파일, 삭제 6개 파일과 jar 2개
- 예상 소요: 2.5~3.5시간 (작업 1시간, 기동과 수동 검증 1~2시간, 문서 정리 30분)
- 위험도: **낮음**. Redis 호출은 원래 예외를 삼키는 구조라 다른 기능이 그 결과에 의존하지 않는다. DB 스키마도 바꾸지 않는다.

### 커밋 단위
1. 백엔드 Redis 발행과 설정, jar 제거 (3.1, 3.5) → 기동 확인
2. 실시간 팝업 설정, 채널 암호화, 프론트 정리 (3.2, 3.3, 3.4) → 수동 시나리오 확인
3. 이 문서 갱신 (상태, 커밋 해시)

---

## 5. 검증 절차
1. **참조 0건 확인**: `src`, `test`, `WebContent`(lib 제외)에 대해 아래 명령을 실행한다. `WikiController.java`의 주석 한 줄("jedis.txt")만 남아야 한다.
   ```
   grep -rniE 'redis|jedis|socket\.io|alarmChannel|notiCipherManager|SimpleAesStringCipher|alarm\.key|realNotiView|changeRealTimeView|loginUserChannel|viewAlarm'
   ```
2. **컴파일**: Eclipse에서 Clean → Build 후 Problems 뷰에 에러가 0건이어야 한다.
3. **기동**: Tomcat 7로 실행한다. `BeanCreationException`과 `Could not resolve placeholder`가 없어야 한다.
4. **수동 시나리오** (사용자 2명)
   - A가 B의 위키를 추천하거나 즐겨찾기 → 응답이 지연 없이 와야 한다.
   - B로 로그인 → 알림 배지 숫자가 늘어나 있고 `/user/alarm` 목록에 알림이 보여야 한다.
   - 브라우저 콘솔에 `io is not defined`나 `:3000` 연결 시도가 없어야 한다.
   - 알림 바에 "실시간 팝업" 체크박스가 없어야 한다.
5. **인스톨러**: 새로 설치했을 때 `config.properties`에 `alarm.key`가 없고 앱이 정상 기동해야 한다.

### 검증 결과 (2026-11-22)
| 항목 | 결과 | 비고 |
|---|---|---|
| 1. 참조 0건 | ✅ | 남은 것은 `WikiController.java`의 옛 주석과 `notification.js`의 안내 주석뿐 |
| 2. 컴파일 | ✅ | 로컬에 JDK가 없어 `tomcat:7-jdk8` 컨테이너에서 `javac -source 1.6 -target 1.6`로 확인. Java 파일 293개, 에러 0건 |
| 3. 기동 | ✅ | 같은 컨테이너에 ROOT로 배포. Root WebApplicationContext, `applicationContext`, `rest` 서블릿 모두 초기화 완료, `BeanCreationException`과 placeholder 오류 없음. `notification.js`는 200, `socket.io.js`는 404 |
| 4. 수동 시나리오 | ⏳ 미실시 | MySQL이 연결된 환경에서 진행해야 함 |
| 5. 인스톨러 | ⏳ 미실시 | |

참고: MySQL 없이 기동하면 `/`가 404를 반환한다. 변경 전 코드(HEAD)로 기동해도 똑같이 404였으므로 이번 변경과는 관계없다.

### 구현 중 계획과 달라진 점
- `GlobalRequestAttributesInterceptor`의 `commonService` 주입은 그대로 두었다. 지금은 쓰지 않지만 XML 변경을 최소화하려고 남겼으며, 나중에 정리할 때 함께 제거한다.
- 저장소에 커밋되어 있는 `build/classes/org/gliderwiki/sql/CommonManage.xml`(Eclipse 빌드 산출물)에는 제거한 쿼리가 아직 남아 있다. Eclipse에서 빌드하면 `src/`의 파일로 덮어쓰이고, 호출하는 코드가 없어서 영향도 없다.
- 커밋은 계획의 3단계 대신 2개로 나눴다(코드 변경 1개, 문서 1개). `CommonServiceImpl` 같은 파일에 3.1과 3.3의 변경이 함께 들어 있어서 나누기 어려웠다.

---

## 6. 장애 대응 가이드

제거 이후 운영 중에 아래 증상이 보이면 참고한다.

| 증상 | 원인 | 조치 |
|---|---|---|
| 기동 시 `Could not resolve placeholder 'redis.server...'` | 예전 `applicationContext-redis.xml`이 남아 있거나, 예전 `applicationContext-jdbc.xml` 배포본이 쓰이고 있음 | 배포 디렉터리와 볼륨을 확인하고 현재 버전 설정으로 교체 |
| 기동 시 `Could not resolve placeholder 'alarm.key'` 또는 SpEL 오류 | 예전 `applicationContext-global-settings.xml`(`notiCipherManager` 빈)이 남아 있음 | 위와 같음 |
| `ClassNotFoundException: redis.clients...` / `org.springframework.data.redis...` | jar는 지웠는데 예전 xml이 남아 있음 | 위와 같음 |
| `NoSuchBeanDefinitionException: notificationComponent` / `notiCipherManager` | 예전 클래스(`build/classes`, Tomcat work 디렉터리)가 남아 있음 | Eclipse Clean, Tomcat `work/` 삭제 후 재배포 |
| 브라우저 콘솔에 `io is not defined` 또는 `gliderwiki.org:3000` 연결 시도 | 브라우저나 프록시가 예전 JS·JSP를 캐시함 | 강력 새로고침, Tomcat `work/` 삭제 |
| `/noti/view/check`, `/noti/view/update` 404 | 예전 클라이언트 캐시 | 정상 동작. 캐시가 만료되면 사라지므로 무시 가능 |
| 알림 배지나 목록이 갱신되지 않음 | **Redis와는 무관하다.** DB 저장 경로의 문제 | `CommonServiceImpl.requestAlarmInfo()`의 insert, `WE_USER_ALARM` 대상 설정, `/noti/newNotiCount` 응답 확인 |
| 예전 인스톨러로 만든 `config.properties`에 `alarm.key`가 남아 있음 | 이전 버전으로 설치한 환경 | 무해함. 그대로 둬도 되고 삭제해도 됨 |

---

## 7. 롤백
- 코드 변경 커밋을 `git revert 6d92ce1`로 되돌린다. 문서 커밋은 되돌리지 않아도 된다.
- 되돌리면 Redis 서버와 `redis.properties` 접속 정보가 다시 필요해진다. 실시간 팝업도 외부 socket.io 서버가 없으면 여전히 동작하지 않는다.

## 8. 실시간 알림이 다시 필요해진다면
Redis와 socket.io를 복구하는 것은 권장하지 않는다. Spring을 업그레이드한 뒤(4.x 이상) **SSE 또는 WebSocket**으로 앱 안에서 직접 구현하는 방향을 검토한다. 그러면 외부 중계 서버가 필요 없다.
