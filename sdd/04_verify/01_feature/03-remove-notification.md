# 03. 알림 기능 전체 제거 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-004 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/03-remove-notification.md` |
| 구현 | `03_build/01_feature/03-remove-notification.md` |
| 검증일 | 2026-11-22 |
| 환경 | 로컬 Docker Compose (`mysql:5.7`, `tomcat:7-jdk8`), `down -v` 후 새로 초기화한 DB |
| 배포 | **배포하지 않음** (DEV/PROD 환경 없음) |

> **사후 정정 (2026-11-22, 리팩토링 기준선 정리 중 발견)**: 이 작업은 `test/WikiControllerTest.java`를 깨뜨렸다(제거한 `requestAlarmInfo`, `SystemConst.SPACE_NEW_POST` 참조). 남은 참조를 찾을 때 grep 범위에서 `test/`를 빠뜨렸고, 앱 컨테이너는 `src`만 컴파일해서 드러나지 않았다. 해당 stub 한 줄을 지워 고쳤고, 단위 테스트 결과가 작업 전 커밋(`d1fd5fa`)과 같아진 것을 확인했다(클래스 23개, 30건 실행, 기존 실패 6건). 재발을 막으려고 회귀 기준에 B4(단위 테스트)를 추가하고 B3 검색 범위에 `test`를 넣었다. 상세: `02_plan/03_architecture/00-refactoring-baseline.md`

## 회귀 범위
B1~B3, S1~S4, F1~F5, D1, D2를 확인했다. F6, F7, F8은 제외했고 그 이유는 계획 문서에 있다.

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| B3 | 남은 참조 | ✅ | `alarm\|alimi\|notification\|notifiation\|newNotiCount\|notiAllRead\|updateAllRead\|requestAlarmInfo\|MetaInfo\|알림 상수 8개\|nodeTest` grep 결과는 `we_wiki_agree`, `we_space_join` 같은 이름만 비슷한 것뿐(databases·lib 제외) |
| — | 줄바꿈 보존 | ✅ | 바뀐 파일 중 CRLF→LF로 바뀐 파일 없음. diff는 `5 insertions, 374 deletions` 수준 |
| B1 | 컴파일 | ✅ | `javac exit=0`, Java 파일 280개(기존 293개에서 13개 삭제) |
| B2 | 기동 | ✅ | Root context, `rest`, `applicationContext` 초기화 완료, `Server startup in 5051 ms` |
| D2 | 초기 데이터 | ✅ | 메뉴 34개(기존 35개), `/user/alarm` 메뉴 0, `we_user_alarm` 0, `we_meta_info` 8(유지), 테이블 43(유지) |
| F1 | 로그인 | ✅ | admin, user 모두 302 |
| S1, S3 | 로그인 레이아웃 | ✅ | `/dashboard` 200. `notificationCount`·`notification.js`·`alimi` 0건, `tooltip.js` 1건(다른 공통 JS는 그대로) |
| S2 | 게스트 레이아웃 | ✅ | `/` 200. `notification.js`·`alimi` 0건 |
| S4 | 제거된 리소스 | ✅ | `notification.js` 404, `alimi.css` 404 |
| F5 | 제거된 화면·API | ✅ | `/user/alarm` 404, `/noti/newNotiCount` 404, `/nodeTest` 404, DWR `UserAlarmService.js` 501 |
| — | 내 정보 화면 | ✅ | `/user/profile`, `/user/action`, `/user/favorite`, `/user/connection`, `/user/myspace` 모두 200. DWR `WikiFunctionService.js`, `CommonService.js` 200 |
| F2 | 위키 등록 | ✅ | `POST /wiki/new` → `SUCCESS`, `we_wiki` 1건 |
| F2 | 위키 수정 | ✅ | `POST /wiki/edit`(다른 사용자가 수정) → `SUCCESS`, revision 증가 |
| F3 | 공감 (DWR) | ✅ | `updateAgreeUserInsert` 콜백 `1`, 0.06초, `we_wiki_agree` 1건 |
| F3 | 인맥 추가 (DWR) | ✅ | `addUserFriend` → "관심인맥으로 등록했습니다." |
| F3 | 즐겨찾기 (DWR) | ✅ | `addWikiFavorite` → "즐겨찾기를 추가했습니다." |
| F3 | 즐겨찾기 (`/space/addFavorite`) | ✅ | WIKI 1, SPACE 1 |
| F3 | 인맥 추가 (`/user/addfriend`) | ✅ | `SUCCESS`. 기존에 알림 insert 실패로 남던 `WE_SPACE_IDX cannot be null` 예외가 더 이상 생기지 않음 |
| F4 | 공간 가입·초대 | ✅ | `/space/joinRequest` 1, `/space/inviteRequest` `SUCCESS`, `we_space_join` 2건 |
| — | 알림 미생성 | ✅ | 위 시나리오를 모두 실행한 뒤에도 `we_alarm_info` 0건. 앱 로그에 새 예외 없음(일부러 요청한 DWR `UserAlarmService`의 "Class not found"만 있음) |
| D2 | 기존 DB 마이그레이션 | ✅ | 예전 메뉴 행(`we_use_yn='Y'`)을 넣은 상태에서 `/menu/headerMenu?weMenuIdx=12`의 하위 메뉴에 `/user/alarm`이 나옴 → `migration/20261122_hide_alarm_menu.sql` 실행 → 사라짐(나머지 5개 메뉴는 그대로) |

## 검증 중 확인한 것
- curl 명령줄 인자로 한글을 보내면 Windows에서 CP949로 넘어가 저장 값이 깨진다(`C8B8`). UTF-8로 퍼센트 인코딩한 본문(`--data-binary @file`)으로 보내면 정상(`EBB3B8`)이다. 앱 문제가 아니라 테스트 도구 문제다. 하네스 문서에 주의 사항으로 적었다.
- 하위 메뉴는 페이지 HTML이 아니라 `/menu/headerMenu` AJAX 응답으로 그려진다. 그래서 메뉴 확인은 이 API로 했다.

## 장애 대응 가이드
| 증상 | 원인 | 조치 |
|---|---|---|
| '내 정보 > 알람관리' 메뉴가 보이고, 누르면 404 | 기존 DB에 메뉴 행이 남아 있음 | `WebContent/WEB-INF/databases/mysql/migration/20261122_hide_alarm_menu.sql` 실행 |
| 기동 시 `Could not resolve type alias 'alarmInfoVo'` / `'metaInfoVo'` | 예전 매퍼 XML(`MemberManage.xml`)이 남아 있음 | 배포본의 `WEB-INF/classes/org/gliderwiki/sql/*.xml`을 현재 버전으로 교체, Tomcat `work/` 삭제 |
| `ClassNotFoundException: ...UserAlarmServiceImpl` / `NoSuchBeanDefinitionException: notifiationService` | 예전 `applicationContext-servlet.xml`이나 예전 class 파일이 남아 있음 | Eclipse Clean, 배포 디렉터리 정리 후 재배포 |
| JSP 컴파일 오류: `/WEB-INF/views/common/notification/taskbar.jsp` 없음 | 예전 `default_footer.jsp`가 남아 있음 | Tomcat `work/` 삭제, 배포본 JSP 교체 |
| 브라우저 콘솔 `GliderWiki.Notification is undefined` | 예전 데코레이터 JSP나 캐시된 HTML | 강력 새로고침, Tomcat `work/` 삭제 |
| `/noti/newNotiCount` 404, DWR `UserAlarmService` 501 | 예전 페이지(캐시)가 지운 API를 호출함 | 정상. 캐시가 만료되면 사라짐 |
| 공감·즐겨찾기·인맥 추가 후 상대에게 알림이 안 감 | 알림 기능을 제거했음 | 정상 동작 |

## 롤백
- 코드: `git revert 5b29ab4`.
- 데이터: 마이그레이션 SQL을 실행한 DB는 `UPDATE we_menu SET we_use_yn='Y' WHERE we_menu_url='/user/alarm';`으로 메뉴를 다시 보이게 한다. 새로 설치한 DB에는 메뉴 행이 없으므로 `data_insert.sql`의 이전 버전 행을 다시 넣어야 한다.
- 알림 테이블은 지우지 않았으므로 스키마는 되돌릴 필요가 없다. 롤백하면 알림 수신 설정(`we_user_alarm`)이 비어 있어서, 사용자가 다시 설정해야 알림이 쌓인다.

## 남은 위험
- 화면은 HTML과 API 응답으로 확인했고, 실제 브라우저 렌더링과 JS 콘솔은 보지 않았다. 특히 `show.jsp`(위키 보기)의 공감·인맥 추가 버튼은 DWR을 직접 호출해서 확인했다.
- 이미 설치된 운영 DB에는 마이그레이션 SQL을 수동으로 실행해야 한다. 실행하지 않으면 '알람관리' 메뉴가 남고, 누르면 404가 난다.
- 알림 테이블과 `WE_NOTI_CHECKED` 컬럼은 쓰지 않는 채로 남아 있다. 이후 스키마를 정리할 때 함께 제거할 대상이다.
