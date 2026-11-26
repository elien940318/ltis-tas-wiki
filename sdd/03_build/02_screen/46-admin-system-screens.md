# 46. 관리자 시스템 화면(메뉴·접근 제어) React 전환과 메뉴 기반 React 헤더 (9단계 9-4, 3/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-022, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `42-admin-content-screens`, `45-admin-member-screens`, `29-react-foundation`, `34-wiki-list-screens` |
| 계획 | `02_plan/02_screen/46-admin-system-screens.md` |
| 검증 | `04_verify/02_screen/46-admin-system-screens.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `50-legacy-look-header`(헤더를 옛 파란 2단·말풍선 메뉴로, 기본 메뉴를 옛 이름·순서로 V11, 관리자 링크는 둘째 줄) |

## 결과 요약
React 헤더의 주 메뉴를 메뉴 데이터(`WE_MENU`)로 그린다(사용자 결정). 기본 메뉴는 V9로 React 주소에 맞췄다. 메뉴 관리와 접근 제어(IP 차단)는 React 관리 화면(`/app/admin/menus`·`/app/admin/access`)으로 옮겼다. 이로써 관리자 JSP 화면은 모두 없어졌고 9-4가 끝났다.

접근 제어는 판정 방식을 고쳤다.
- 판정 주소: 전에는 누구나 바꿀 수 있는 `X-Forwarded-For` 헤더를 그대로 믿었다. 이제 서버가 아는 접속 주소만 쓴다.
- 차단 목록: 전에는 요청마다 DB에서 읽었다. 이제 메모리에 두고, 목록이 바뀌면 커밋 뒤 다시 읽는다.

메뉴 주소는 저장할 때와 그릴 때 모두 같은 사이트의 상대 주소만 허용한다. 검증 중에 비밀번호 변경이 필요한 회원이 변경 화면에서 무한히 다시 이동하는 문제가 드러나 고쳤다.

## A. 메뉴
| 파일 | 내용 |
|---|---|
| `db/migration/V9__react_header_menus.sql`(새) | 행은 종류·이름·주소로 찾는다.<br>• 대시보드(M)를 넣는다.<br>• 묶음 메뉴 공간·위키·내 정보는 주소를 빈 값으로 하고 순서를 정한다.<br>• 옛 M "공간생성하기"를 공간의 하위 메뉴(C, 등급 3)로 옮긴다.<br>• 하위 메뉴 11개의 이름·주소를 React 화면에 맞춘다.<br>• 활동내역은 숨긴다.<br>T·S 메뉴는 그대로 둔다 |
| `sql/AdminSystem.xml`(새), `mybatis-config.xml` | 헤더 메뉴(M과, 부모가 M인 C, 등급·사용 조건은 선택), 메뉴 하나, 하위 수, 만들기·고치기·지우기. 접근 제어 쿼리도 이 파일에 있다 |
| `admin/system/AdminSystemDao`·`MenuManageService`(새) | `isSafeUrl`: `/`로 시작하고 `//`·`\`·공백·제어 문자가 없는 50자 이하 주소만 통과.<br>헤더 트리(`headerMenus`): 안전하지 않은 주소는 null로 낸다.<br>관리 트리(`allMenus`): 숨긴 것도 포함하고 `safeUrl`을 함께 낸다.<br>만들기: 부모가 없으면 M, 부모가 M이면 C.<br>입력 검사: 이름 1~30자, C는 주소 필수, 순서 0~999, 레벨 0·1·3·8·9, 사용 Y·N.<br>하위가 있는 메뉴는 삭제 400, T·S는 404 |
| `api/MenuApiController`(새) | `GET /api/menus`: 로그인한 회원의 등급으로 거른다 |
| `api/admin/AdminSystemApiController`(새) | `GET·POST /api/admin/menus`, `PUT·DELETE /api/admin/menus/{메뉴}`. 옛 메뉴 API(`AdminContentApiController`의 메뉴 부분, `?type=`·`/{메뉴}`·`/children`, 도메인 객체)와 `AdminMenuService(Impl)`는 지웠다 |
| `views/common/include/MainHeader.jsp` | JSP 헤더에서 맨 위 메뉴에 주소가 있으면 이동한다(대시보드). "공간생성하기" 이름으로 나누던 처리는 지웠다 |
| 화면 `src/api/menus.ts`(새), `src/layout/AppLayout.tsx` | 주 메뉴를 `/api/menus`로 그린다. 하위 메뉴가 있으면 Mantine 펼침 메뉴다.<br>`menuTarget`이 주소를 나눈다: `/app/…`은 화면 안 이동, 그 밖의 사이트 안 주소는 일반 링크, 그 외는 링크로 그리지 않는다.<br>로고·검색·관리자 링크·로그아웃은 코드에 둔다.<br>비밀번호 변경이 필요한 동안에는 메뉴를 부르지 않는다(검증에서 찾음) |
| 화면 `src/api/adminSystem.ts`, `src/pages/AdminSystemPages.tsx`(새) | 메뉴 관리: 트리 표(숨김 배지, "링크로 쓰지 않는 주소" 배지), 맨 위·하위 메뉴 만들기 창, 고치기 창, 지우기 확인. 바꾸면 헤더 메뉴도 다시 읽는다 |

## B. 접근 제어
| 파일 | 내용 |
|---|---|
| `web/system/security/IPRestrictFilter` | `request.getRemoteAddr()`로만 판정한다. `RequestManager` 의존을 지웠고 보안 XML의 `requestManager` 속성도 지웠다 |
| `web/wiki/common/service/RestrictIpService` | 사용 중인 IP만 표준 문자열(Guava `InetAddresses`, 이름 조회 없음)로 메모리에 둔다. `reload()`는 트랜잭션 안이면 끝난 뒤에 목록을 비운다. `normalize()`: IPv6는 전체 형식으로 바꾸고, IP가 아니면 null |
| `application.yml` | `server.forward-headers-strategy: ${TASWIKI_FORWARD_HEADERS:none}`. 프록시 뒤라면 `native`로 켠다(Tomcat이 믿을 프록시에서 온 헤더만 반영) |
| `db/migration/V10__access_ip_length.sql`(새) | `WE_ACCESS.WE_TARGET_IP`를 45자로 넓혔다(IPv6 전체 형식) |
| `admin/system/AccessControlService`(새) | 목록과 내 접속 주소를 낸다. 더하기 검사: IP 형식 400, 자기 주소 400(표기가 달라도), 이미 막은 주소 409, 지웠던 주소는 같은 행을 다시 사용으로. 풀기는 사용 안 함으로 바꾸고 지운 사람·시각을 남긴다. 바꾸면 목록을 다시 읽고 로그를 남긴다 |
| API | `GET·POST /api/admin/access`, `DELETE /api/admin/access/{번호}` |
| 화면 | 내 접속 주소 안내, 막기, 목록, 풀기 확인 |
| `web/domain/WeAccess` | 쓰는 곳이 없어 지웠다 |

## C. 지우기·옛 주소
- `admin/SystemController`: 이동만 남겼다(`/admin/menu` → `/app/admin/menus`, `/admin/filter` → `/app/admin/access`). `POST /admin/filter/create`·`delete`는 지웠다.
- JSP: `admin/system/menuMgr.jsp`·`filterMgr.jsp`, `admin/include/adminHeader.jsp`·`adminFooter.jsp`를 지웠다. `views/admin` 폴더가 없어졌다.
- React 관리자 메뉴: "메뉴"·"접근 제어"를 넣고 JSP 링크 묶음을 없앴다. 라우트는 `admin/menus`·`admin/access`.

## D. 테스트·도구·문서
- 단위 테스트(새)
  - `admin/system/MenuManageServiceTest`(5): 안전한 주소, 헤더 트리(등급·숨김·주소), 만들기·고치기 검사(부모 규칙, T 404), 하위가 있으면 삭제 400, 옛 주소 이동.
  - `admin/system/AccessControlServiceTest`(3): IP 표준 문자열, 더하기·지우기 검사와 메모리 목록, 필터. 필터는 막은 주소에서 헤더를 위장해도 막고, 다른 주소에서 막은 주소를 헤더로 보내도 막지 않는다.
- 화면 테스트
  - `AdminSystemPages.test.tsx`(새, 5): `menuTarget`, 헤더(펼침·링크·막힌 주소), 비밀번호 변경 중 메뉴 미호출, 메뉴 관리 본문·고치기·지우기, 접근 제어.
  - `AdminPages.test.tsx`의 메뉴 링크 기대값을 고쳤다.
- `99_toolchain/permission/write.sh` 46 절(42건)
  - 일반 회원 403.
  - 등급별 헤더, V9 데이터.
  - 메뉴 검사(`javascript:`·`//`·레벨·T 아래 400, 하위 주소 필수, 하위가 있으면 삭제 400, 숨김 반영, T 고치기 404).
  - 접근 제어(형식·자기 주소 400, 409, IPv6, 위장 헤더 무시, 풀기 404, 다시 더하기는 같은 행).
  - 옛 주소, 지운 경로.
- `99_toolchain/browser/csrf-check.js`
  - main: 접근 제어 단계는 React 화면으로, JSP 관리자 로그아웃은 React 헤더로 바꿨다.
  - react: 즐겨찾기 이동이 헤더 펼침 메뉴를 쓴다.
  - 새 단계 `system`. README도 고쳤다.
- `01_planning` 갱신
  - `schema-management.md`(V9·V10), `runtime-architecture.md`(헤더 메뉴, IP 차단, React 화면 표).
  - `api-conventions.md`, `local-dev-environment.md`(`TASWIKI_FORWARD_HEADERS`), 회귀 F31.
  - 대장·로드맵(9-4 완료), 기준선, `sdd/README.md`.
- 앞 작업 `이후 변경`: 15, 29, 34, 42, 45.

## 메모
- T(공간·위키 제목 메뉴)·S 메뉴와 JSP 헤더용 `/menu/**`·`MenuDao`·`CommonInfoService`는 9-5에서 JSP와 함께 정리한다.
- 막은 주소에서 오는 요청을 실제로 막는지는 단위 테스트로 확인한다. 권한 행렬은 같은 PC에서 돌아 관리자와 회원의 주소가 같고, 자기 주소는 막을 수 없기 때문이다.
- `RequestManager.getRemoteAddress`(헤더를 믿는 방식)는 다른 곳의 기록용 IP에 아직 쓰인다. 프록시 설정을 켜면 접속 주소 자체가 바르게 되므로, 이 메서드를 정리하는 일은 남은 과제로 둔다.
