# 01. Redis 및 실시간 알림 제거 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-001 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (F8 인스톨러만 미확인, 남은 위험으로 기록) |
| 이후 변경 | `03-remove-notification`(남은 알림 기능 전체 제거) |
| 작성일 | 2026-11-22 |
| 기획 문서 | `01_planning/03_architecture/runtime-architecture.md` (Redis 제거 반영) |
| 구현 기록 | `03_build/03_architecture/01-remove-redis.md` |
| 검증 기록 | `04_verify/03_architecture/01-remove-redis.md` |
| 커밋 | `6d92ce1` (코드), `ef5cb05` (최초 문서, `docs/`에 작성 후 sdd로 이관) |

## 배경
Redis는 실시간 알림 Pub/Sub에만 쓰였다.

```
requestAlarmInfo()
  ├─ ① DB(WE_ALARM_INFO) 저장                    ← 유지
  └─ ② NotificationComponent → Redis PUBLISH     ← 제거
          → 외부 socket.io (gliderwiki.org:3000, 저장소에 없음)
          → 브라우저 notification.js → 실시간 팝업
```

제거 이유:
1. 실시간 알림이 필요 없다(사용자 결정).
2. 구독하는 쪽 서버가 저장소에 없어서 원래 동작하지 않는 기능이다.
3. `@Async`가 실제로는 꺼져 있어서, Redis에 연결하지 못하면 알림이 발생할 때마다 요청이 최대 2초씩 지연된다.
4. 외부 IP(`14.63.225.165`)가 하드코딩되어 있다. Redis를 빼면 Docker 운영 구성이 MySQL과 앱 두 개로 줄어든다.

## 범위
**포함**
- Redis 발행 코드, Redis 설정 XML과 properties, jedis와 spring-data-redis jar 제거
- 알림 채널 암호화(`SimpleAesStringCipherManager`, `notiCipherManager` 빈, `alarm.key`) 제거
- 실시간 팝업 on/off 기능(`/noti/view/update`, `/noti/view/check`, 서비스·DAO·SQL, taskbar 체크박스) 제거
- socket.io 클라이언트 제거, `notification.js`는 배지 갱신만 남김

**제외 (의도적으로 유지)**
- 알림 DB 저장, 알림 목록, 배지
- DB 컬럼 `we_profile.we_noti_checked`와 `WeProfile` 필드: 스키마 변경을 피하려고 남김
- `SecretKeyPBECipher`, `Base64Coder`: 로그인, 메일, 인스톨러에서 사용
- `commons-pool` jar: DBCP가 사용
- `GlobalRequestAttributesInterceptor`의 `commonService` 주입: 지금은 쓰지 않지만 XML 변경을 줄이려고 유지

## 가정
- 배포 환경(DEV/PROD)이 없다. 이번 작업에서 배포는 범위 밖이다.
- 스키마를 변경하지 않으므로 DEV/PROD 스키마 비교는 필요 없다.

## 완료 기준
- [x] 금지 참조 grep 결과 0건 (주석 제외)
- [x] 전체 Java 컴파일 성공
- [x] Spring 컨텍스트 3개 정상 초기화, Redis와 placeholder 관련 오류 없음
- [x] 알림 발생 시 응답 지연 없음, 배지와 목록에 알림이 반영됨 (2026-11-22, 로컬 MySQL. 02-local-mysql-container에서 확인)
- [x] 공통 레이아웃 HTML에 `socket.io` 참조가 없음 (브라우저 콘솔은 직접 보지 않음)
- [ ] 인스톨러로 새로 설치해도 정상 기동 (메일 의존으로 로컬에서 완료 불가, 남은 위험)

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2, B3 | 필수 |
| ✅ | S1, S2, S3, S4 | 데코레이터 두 개, taskbar, 공통 JS를 수정함 |
| ✅ | F3, F4, F5 | 알림을 발생시키는 경로와 알림 목록 |
| ✅ | F8 | `InstallPropertyUtil` 수정 |
| ✅ | D1 | 매퍼 쿼리 2개와 DAO 메서드 제거 |
| ⛔ | F1, F2, F6, F7 | 인터셉터는 수정했지만 로그인 사용자 세팅 경로는 그대로 둠. 직접 관련 없음 |
| ⛔ | D2 | 스키마 변경 없음 |

## 실행 체크리스트
- [x] 1. 백엔드 Redis 발행 제거 (`NotificationComponent`, `CommonServiceImpl`)
- [x] 2. 채널 암호화 제거 (cipher 클래스 2개, 인터셉터, Spring XML, `config.properties`, `InstallPropertyUtil`)
- [x] 3. 실시간 팝업 설정 제거 (컨트롤러, 서비스, DAO, `CommonManage.xml`)
- [x] 4. 프론트 정리 (`socket.io.js`, `notification.js`, 데코레이터, `jsconstants.jspf`, `taskbar.jsp`, `list.jsp`)
- [x] 5. 설정과 라이브러리 정리 (redis xml·properties, jar 2개)
- [x] 6. 컨테이너 컴파일·기동 검증
- [x] 7. 커밋·푸시 (`6d92ce1`)
- [x] 8. MySQL 환경에서 수동 회귀 검증 (S1~S3, F3, F5 완료. F4는 기존 버그, F8은 범위 밖)

## 현재 메모
- 커밋은 계획한 3개 대신 2개(코드, 문서)로 나눴다. `CommonServiceImpl`에 서로 다른 단계의 변경이 섞여 있어서 나누기 어려웠다.
- 저장소에 커밋된 `build/classes/org/gliderwiki/sql/CommonManage.xml`에는 지운 쿼리가 남아 있다. Eclipse에서 빌드하면 덮어쓰이고 호출하는 코드도 없다.
- 2026-11-22: 문서를 `docs/refactoring/01-remove-redis.md`에서 sdd 체계(02_plan, 03_build, 04_verify)로 옮겼다.
- 2026-11-22: 로컬 MySQL 환경(`02-local-mysql-container`)에서 수동 회귀 검증을 마쳤다. 그 과정에서 위키나 공간 정보가 없는 알림이 NOT NULL 제약 때문에 저장되지 않는 기존 버그를 발견했다(이번 변경과 무관).

## 검증 방법
`04_verify/03_architecture/01-remove-redis.md`에 결과를 기록한다.
