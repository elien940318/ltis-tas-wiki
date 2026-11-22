# 01. Redis 및 실시간 알림 제거 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-001 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/01-remove-redis.md` |
| 구현 | `03_build/03_architecture/01-remove-redis.md` |
| 검증일 | 2026-11-22 |
| 배포 | **배포하지 않음** (DEV/PROD 환경 없음, 로컬 리팩토링 단계) |

## 회귀 범위
`02_plan/10_test/regression_verification.md` 기준으로 B1~B3, S1~S4, F3~F5, F8, D1을 골랐다. 제외한 항목과 그 이유는 계획 문서에 있다.

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| B3 | 금지 참조 0건 | ✅ | 아래 grep 결과는 주석 두 줄뿐: `WikiController.java:1428`(옛 주석 "jedis.txt"), `notification.js:8`(제거 안내 주석) |
| B1 | 전체 컴파일 | ✅ | `tomcat:7-jdk8` 컨테이너에서 `javac -source 1.6 -target 1.6`. Java 파일 293개, `javac exit=0`, class 파일 315개 |
| B2 | Spring 기동 | ✅ | 같은 컨테이너에 ROOT로 배포. `Root WebApplicationContext: initialization completed`, `FrameworkServlet 'applicationContext'` / `'rest'` 초기화 완료. `BeanCreationException`, `Could not resolve placeholder`, `ClassNotFound` 없음 |
| S4 (일부) | 정적 리소스 | ✅ | `GET /resource/glider/common/notification.js` 200, `GET /resource/glider/common/socket.io.js` 404 |
| D1 | 매퍼와 DAO | ✅ | 지운 쿼리 ID 2개를 참조하는 코드가 없음(B3 grep). 컴파일 통과 |
| S1, S3 | 공통 레이아웃과 알림 바 표시 | ✅ (2026-11-22) | 로컬 MySQL 환경. `/dashboard` HTML에 `notification.js` 있음, `socket.io`·`checkRealTimeNotification`·`alarmChannel` 0건 |
| S2 | 게스트 레이아웃 | ✅ (2026-11-22) | 로그인하지 않은 상태로 `/` 200. `guest.jsp`에서 `socket.io.js` 참조를 제거함 |
| F3 | 알림 발생, 응답 지연 없음 | ✅ (2026-11-22) | 공감(DWR `updateAgreeUserInsert`) 응답 0.11초, `WE_ALARM_INFO` 저장 |
| F5 | 배지와 목록 반영 | ✅ (2026-11-22) | 수신자 배지 0 → 1, `/user/alarm`에 알림 표시, 조회 후 읽음 처리 |
| F4 | 공간 가입·초대 알림 | ⛔ | 기존 버그로 원래 저장되지 않음 (아래 남은 위험 참고) |
| F8 | 인스톨러로 새로 설치 | ⏳ | 메일 발송이 성공해야 끝나는 구조라 로컬에서 완료할 수 없음 |

S·F 항목의 상세 근거와 명령은 `04_verify/06_iac/02-local-mysql-container.md`에 있다.

검증 명령은 `04_verify/10_test/README.md`에 있다. grep 패턴:
```
grep -rniE 'redis|jedis|socket\.io|alarmChannel|notiCipherManager|SimpleAesStringCipher|alarm\.key|realNotiView|changeRealTimeView|loginUserChannel|viewAlarm|notificationComponent|checkRealTimeNotification' src test WebContent --exclude-dir=lib
```

참고: MySQL 없이 기동하면 `GET /`가 404를 반환한다. 변경 전 커밋(`d1fd5fa`)을 같은 방식으로 기동해도 404였으므로 이번 변경과는 관계없다.

## 남은 위험
- F8(인스톨러로 새로 설치)은 확인하지 않았다. 인스톨러 코드 중 바뀐 것은 `alarm.key` 한 줄을 지운 것뿐이다.
- 화면은 HTML 응답으로 확인했고, 실제 브라우저 콘솔은 보지 않았다. 자동화 테스트도 없다.
- 기존 버그: 위키나 공간 정보가 없는 알림(인맥 추가, 공간 가입·초대)은 `WE_ALARM_INFO`의 NOT NULL 제약 때문에 저장되지 않는다. Redis 제거 전부터 있던 문제다(insert가 제거한 발행 코드보다 먼저 실행됨). `01_planning/03_architecture/runtime-architecture.md` 기술 부채에 기록했다.
- 스키마 변경이 없으므로 DEV/PROD 스키마 비교는 필요 없다.

## 장애 대응 가이드
운영 중 아래 증상이 보이면 참고한다.

| 증상 | 원인 | 조치 |
|---|---|---|
| 기동 시 `Could not resolve placeholder 'redis.server...'` | 예전 `applicationContext-redis.xml`이나 예전 `applicationContext-jdbc.xml` 배포본이 남아 있음 | 배포 디렉터리와 볼륨을 확인하고 현재 버전 설정으로 교체 |
| 기동 시 `Could not resolve placeholder 'alarm.key'` 또는 SpEL 오류 | 예전 `applicationContext-global-settings.xml`(`notiCipherManager` 빈)이 남아 있음 | 위와 같음 |
| `ClassNotFoundException: redis.clients...` / `org.springframework.data.redis...` | jar는 지웠는데 예전 xml이 남아 있음 | 위와 같음 |
| `NoSuchBeanDefinitionException: notificationComponent` / `notiCipherManager` | 예전 class 파일(`build/classes`, Tomcat `work/`)이 남아 있음 | Eclipse Clean, Tomcat `work/` 삭제 후 재배포 |
| 브라우저 콘솔에 `io is not defined` 또는 `gliderwiki.org:3000` 연결 시도 | 브라우저나 프록시가 예전 JS·JSP를 캐시함 | 강력 새로고침, Tomcat `work/` 삭제 |
| `/noti/view/check`, `/noti/view/update` 404 | 예전 클라이언트 캐시 | 정상 동작. 캐시가 만료되면 사라지므로 무시 가능 |
| 알림 배지나 목록이 보이지 않음 | 알림 기능 전체를 제거했다(`03-remove-notification`). 정상이다 | `04_verify/01_feature/03-remove-notification.md`의 장애 대응 표 참고 |
| 예전 인스톨러로 만든 `config.properties`에 `alarm.key`가 남아 있음 | 이전 버전으로 설치한 환경 | 무해함. 그대로 둬도 되고 삭제해도 됨 |

## 롤백
- `git revert 6d92ce1`로 되돌린다. 문서 커밋은 되돌리지 않아도 된다.
- **주의**: 이후 `03-remove-notification` 커밋이 같은 파일(`notification.js`, `taskbar.jsp`, `CommonServiceImpl` 등)을 삭제하거나 수정했다. 그 커밋을 먼저 되돌리지 않으면 충돌이 난다.
- 되돌리면 Redis 서버와 `redis.properties` 접속 정보가 다시 필요해진다. 실시간 팝업도 외부 socket.io 서버가 없으면 여전히 동작하지 않는다.
