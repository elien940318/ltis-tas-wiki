# 46. 관리자 시스템 화면(메뉴·접근 제어) React 전환과 메뉴 기반 React 헤더 (9단계 9-4, 3/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-022, R-043 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-4 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `42-admin-content-screens`, `45-admin-member-screens`, `29-react-foundation`(공통 레이아웃), `34-wiki-list-screens`(V6 메뉴 정리) |
| 작성일 | 2026-11-26 |
| 이후 변경 | `50-legacy-look-header`(헤더를 옛 파란 2단·말풍선 메뉴로, 기본 메뉴를 옛 이름·순서로 V11, 관리자 링크는 둘째 줄) |
| 구현 기록 | `03_build/02_screen/46-admin-system-screens.md` |
| 검증 기록 | `04_verify/02_screen/46-admin-system-screens.md` |

## 사용자 결정 (2026-11-26)
- 45의 "강제탈퇴"는 필요 없다(만들지 않는다).
- **메뉴**: React 헤더가 메뉴 데이터(`WE_MENU`)를 읽게 바꾸고, 메뉴 관리 화면도 React로 옮긴다. 조사에서 React 헤더는 메뉴를 코드에 적어 두었고 메뉴 데이터는 옛 JSP 공통 헤더만 읽는다는 사실을 알린 뒤에 고르신 것이다.
- **접근 제어(IP 차단)**: React로 옮기고 판정 방식을 고친다.
  - 서버가 아는 접속 주소로 판정한다.
  - 프록시 뒤라면 Spring Boot 설정으로 믿을 프록시만 허용한다.
  - 목록은 메모리에 두고, IP 형식을 검사한다.

## 조사 결과 (옛 동작)
- 메뉴 관리(`/admin/menu`, `menuMgr.jsp`)
  - 종류(S 시스템·M 메인·T 타이틀)별 맨 위 메뉴를 만들고, 고치고, 지운다(지우기는 사용 안 함으로).
  - 하위 메뉴는 보기만 한다("서브메뉴추가" 버튼은 처리기가 없다).
  - API(`/api/admin/menus*`, 15)는 도메인 객체 `WeMenu`를 그대로 내보낸다. 주소 검사가 없어 `javascript:` 같은 주소도 저장된다.
- 메뉴 데이터를 쓰는 곳
  - M과 그 하위 C: JSP 공통 헤더(`default_header.jsp` → `/menu/M`, 마우스를 올리면 `/menu/headerMenu`). 맨 위 메뉴의 링크는 막혀 있고 하위 메뉴로만 이동한다.
  - T: JSP 공간·위키 화면의 제목 메뉴.
  - S: 화면에 나오지 않는다(코드가 주석).
  - React 헤더(`AppLayout`)는 메뉴를 코드에 적어 두었다: 대시보드·공간·내 위키·키워드·템플릿·내 즐겨찾기·내 정보·관리자.
  - 9-5에서 JSP를 지우면 메뉴 데이터를 읽는 곳이 없어진다.
- 기본 메뉴 데이터(V1)
  - M: 공간생성하기 `/space/form`, 공간정보·위키관리·내 정보(묶음, `javascript:void(null);`).
  - C는 옛 주소다: `/space`·`/space/openList`·`/space/tag`·`/wiki/mywiki`·`/template`·`/template/list`·`/user/profile`·`/user/action`·`/user/favorite`·`/user/myspace`·`/user/connection`. 모두 React 화면으로 이동한다(`/wiki/friendwiki`는 사용 안 함).
- 접근 제어(`/admin/filter`, `filterMgr.jsp`)
  - IP를 더하고(`POST /admin/filter/create`) 지운다(`POST /admin/filter/delete`, 행 삭제). 형식 검사는 없다.
  - `IPRestrictFilter`(보안 체인, `FILTER_SECURITY_INTERCEPTOR` 앞)가 로그인한 회원의 요청을 막는다.
  - 문제:
    - IP를 `X-Forwarded-For` 헤더에서 그대로 읽어(`RequestManager.getRemoteAddress`) 헤더를 바꿔 보내면 피할 수 있다.
    - 요청마다 차단 목록을 DB에서 두 번 읽는다.
    - 사용 여부 칸을 보지 않는다.
- 이 작업이 끝나면 관리자 JSP 화면이 하나도 남지 않는다(`admin/include` 헤더·푸터 포함).

## 범위
### A. 메뉴
- **React 헤더용 API** `GET /api/menus`(로그인)
  - 사용 중인 M 메뉴 중 접근 레벨이 내 등급 이하인 것을 순서대로 낸다. 각 메뉴에 같은 조건의 하위 C 메뉴가 붙는다.
  - 응답: `[{menuIdx, name, url|null, children:[{menuIdx, name, url}]}]`.
  - 주소가 안전한 상대 주소(`/`로 시작, `//`·`\`·공백 없음)가 아니면 `url`을 null로 낸다(옛 `javascript:` 등).
- **React 헤더**(`AppLayout`)
  - 로고(대시보드), 검색, 닉네임, 로그아웃, 관리자 링크(관리자만)는 지금처럼 코드에 둔다.
  - 그 사이 메뉴는 `/api/menus`로 그린다. 하위 메뉴가 있으면 펼침 메뉴가 된다.
  - `/app/…` 주소는 화면 안 이동, 그 밖의 상대 주소는 일반 링크다.
  - 메뉴를 못 읽으면 메뉴 자리를 비운다(다른 화면 기능은 그대로).
- **기본 메뉴 데이터 정리**(Flyway `V9__react_header_menus.sql`, 종류와 주소로 찾아 고친다. 다른 DB에서도 같은 행만 바뀐다)
  - 대시보드 `/app/dashboard`(M, 1)를 새로 넣는다.
  - 공간(M, 묶음): 전체 공간 `/app/spaces`, 공간 만들기 `/app/spaces/new`(등급 3, 옛 M "공간생성하기"를 하위로 옮김), 내가 개설한 공간 `/app/spaces?scope=owned`, 키워드 `/app/tags`.
  - 위키(M, 묶음): 내 위키 `/app/my/wikis`, 템플릿 `/app/templates`, 템플릿 만들기 `/app/templates/new`.
  - 내 정보(M, 묶음): 프로필 `/app/my/profile`, 즐겨찾기 `/app/favorites`, 공간 가입·초대 `/app/my/spaces`, 내 인맥 `/app/my/friends`. 활동내역 `/user/action`은 내 위키로 이동하던 주소라 사용 안 함으로 바꾼다.
  - 묶음 메뉴의 주소는 빈 값으로 둔다. T·S 메뉴는 그대로 둔다(JSP 전용, 9-5에서 정리).
- **JSP 공통 헤더**(`MainHeader.jsp`): 맨 위 메뉴에 주소가 있으면 이동한다(대시보드). 묶음은 지금처럼 펼침만 한다.
- **메뉴 관리**
  - API(`/api/admin/menus*`, 관리자)는 전용 VO로 다시 만든다. 다루는 것은 헤더 메뉴(M과 그 하위 C)뿐이다.
    - `GET /api/admin/menus`: 전체 트리(숨긴 것 포함).
    - `POST /api/admin/menus`: `{parentIdx|null, name, url, orderIdx, accessLevel, useYn}`. 부모가 없으면 M, 부모가 M이면 C다.
    - `PUT /api/admin/menus/{메뉴}`: 같은 칸, 부모는 바꾸지 않는다.
    - `DELETE /api/admin/menus/{메뉴}`: 하위 메뉴가 있으면 400. T·S 메뉴 번호는 404.
  - 검사:
    - 이름 1~30자.
    - 주소는 50자까지의 안전한 상대 주소. M은 빈 값(묶음)도 허용, C는 반드시 있어야 한다.
    - 순서 0~999, 접근 레벨 0·1·3·8·9, 사용 Y·N.
  - 화면 `/app/admin/menus`: 트리 표(맨 위·하위, 숨김 표시), 만들기·하위 메뉴 만들기·고치기 창, 지우기 확인.
  - 옛 `/menu/headerMenu`(JSP 펼침)는 9-5까지 둔다.

### B. 접근 제어
- **판정**(`IPRestrictFilter`)
  - `request.getRemoteAddr()`로만 판정한다.
  - 프록시 뒤에서 운영하면 `server.forward-headers-strategy=native`(환경 변수 `TASWIKI_FORWARD_HEADERS`, 기본 `none`)로 켠다. 이때 Tomcat이 믿을 프록시(기본 사설·루프백 대역, `server.tomcat.remoteip.internal-proxies`)에서 온 `X-Forwarded-For`만 반영한다.
  - 차단 목록은 사용 중(`WE_USE_YN='Y'`)인 것만 메모리에 두고, 바꿀 때 다시 읽는다.
- **API**(관리자)
  - `GET /api/admin/access` → `{currentIp, items:[{accessIdx, ip, createdByNick, createdAt}]}`.
  - `POST /api/admin/access` `{ip}`
    - IPv4·IPv6 형식만 받는다(이름 조회 없이).
    - 이미 있으면 409. 지웠던 IP는 다시 사용으로 바꾼다.
    - 지금 접속한 관리자 자신의 주소는 400(스스로 잠기는 것을 막음).
  - `DELETE /api/admin/access/{번호}`: 사용 안 함으로 바꾼다(이력은 남음).
- **화면** `/app/admin/access`: 내 접속 주소 안내, 목록, 더하기, 지우기 확인.

### C. 지우는 것·옛 주소
- `SystemController`의 화면·POST 처리를 지우고 이동만 남긴다: `/admin/menu` → `/app/admin/menus`, `/admin/filter` → `/app/admin/access`.
- JSP를 지운다: `admin/system/menuMgr.jsp`·`filterMgr.jsp`, `admin/include/adminHeader.jsp`·`adminFooter.jsp`. 관리자 JSP가 모두 없어진다.
- `AdminMenuService(Impl)`를 지운다. 공통 헤더용 `MenuDao`·`CommonInfoService`는 9-5까지 둔다.
- React 관리자 메뉴의 "아직 JSP" 링크 묶음을 없애고 "메뉴"·"접근 제어"를 넣는다.

### D. 도구·문서
- 단위 테스트
  - 메뉴: 주소 검사(`javascript:`·`//`·`http:`·공백 거부), 종류·부모 규칙, 하위가 있는 메뉴 삭제 400, 헤더 트리의 레벨·숨김.
  - 접근 제어: IP 형식, 중복 409, 자기 주소 400, 필터가 원격 주소만 보고 `X-Forwarded-For`는 무시.
  - 옛 주소 이동.
- 화면 테스트
  - 헤더가 `/api/menus`로 그려지는지(펼침·화면 안 이동, 안전하지 않은 주소 없음).
  - 메뉴 관리·접근 제어 화면.
  - 기존 화면 테스트의 헤더 가정을 고친다.
- 권한 행렬 `write.sh` 46 절
  - 일반 회원 403.
  - 메뉴 API 검사, 헤더 API가 등급별로 다른지.
  - IP 추가·중복·자기 주소·지우기.
  - 차단: 위장 `X-Forwarded-For`로 피할 수 없고, 차단된 주소에서는 403. 같은 PC라 판정은 단위 테스트와 DB·응답으로 확인한다.
  - V9 데이터를 확인한다.
- 브라우저 도구
  - main의 접근 제어 단계와 JSP 관리자 헤더 로그아웃 단계를 React로 바꾼다.
  - 새 단계 `system`: 헤더 메뉴 펼침 이동, 메뉴 만들기·숨기기·지우기, 접근 제어 더하기·지우기.
- 문서
  - `schema-management.md`(V9), `runtime-architecture.md`(헤더 메뉴, IP 판정, 프록시 설정), `api-conventions.md`, 회귀 F31.
  - `local-dev-environment.md` 또는 운영 설정 문서(`TASWIKI_FORWARD_HEADERS`).
  - 대장·로드맵(9-4 완료), 기준선.
- 앞 작업의 `이후 변경`
  - 15: 메뉴 API.
  - 29·34: React 헤더, V6 메뉴.
  - 42·45: 관리자 메뉴.
  - 그 밖에 `IPRestrictFilter`·`/admin/filter`를 다룬 작업(22 CSRF 등)이 있으면 같이 적는다.

## 완료 기준
- React 헤더가 메뉴 데이터로 그려지고, 관리자가 바꾼 메뉴가 헤더에 반영된다.
- 안전하지 않은 주소는 저장되지도, 그려지지도 않는다.
- 접근 제어는 원격 주소로만 판정한다. 헤더 위장으로 피할 수 없고, 목록을 요청마다 DB에서 읽지 않는다.
- 옛 주소 `/admin/menu`·`/admin/filter`는 이동한다. 관리자 JSP는 없다.
- 일반 회원은 403을 받는다.
- 검증 결과:
  - B4 실패 0.
  - 권한 행렬 `!!` 0.
  - 브라우저 전 단계 FAIL 0.

## 회귀 범위
- B1·B2·B3·B4, S1·S3·S4(V9).
- F11·F12·F15·F16(권한·CSRF), F18(React 공통 레이아웃: 모든 React 화면의 헤더), F21~F30(헤더를 쓰는 화면 전부. 브라우저 전 단계), F13.
- 배포하지 않는다.

## 실행 체크리스트
- [x] A 메뉴(V9, API, 헤더, 관리 화면)
- [x] B 접근 제어(V10: IP 칸 45자 추가)
- [x] C 지우기·옛 주소
- [x] D 도구
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- 구현 중 추가: V10(IPv6 전체 형식이 30자 칸에 들어가지 않음). 검증에서 비밀번호 변경 중 헤더 메뉴 반복 이동 문제를 찾아 고쳤다(04_verify).
- T(공간·위키 제목 메뉴)·S 메뉴는 JSP 전용이라 관리 화면에서 다루지 않는다. 9-5에서 JSP와 함께 정리한다.
