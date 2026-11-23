# 16. 보안 설정 기본 거부, 거부 시 403 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-036 |
| 계획 | `02_plan/09_security/16-default-deny.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 변경 전 상태
| 요청 | 결과 |
|---|---|
| 비로그인 `GET /admin/group/adduser?arrayCheckId=2&checkGroupIdx=1` | **200, 그룹 1에 회원 2의 행이 생김**(검증 뒤 그 행을 지움) |
| 비로그인 `GET /sysinfo`, `GET /list` | 200 |
| 일반 사용자 `POST /admin/user/approve` | 500 (로그: `Request method 'POST' not supported`) |

## 결과
| ID | 방법 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` | ✅ BUILD SUCCESS, 16건 실패 0 |
| B2 | `docker compose restart app` | ✅ 기동 오류 없음 |
| 역할별 경로 | 46개 경로를 비로그인·일반 사용자·관리자로 호출(아래 표) | ✅ |
| 그룹 추가 차단 | 비로그인 `GET /admin/group/adduser?...` 후 DB | ✅ 로그인 화면으로, 행 생기지 않음 |
| 403 본문 | 일반 사용자 `POST /admin/user/approve` | ✅ 403, "사용 권한이 없습니다" 오류 페이지 |
| F1 | 관리자 로그인 화면(비로그인), 로그인 실패 → `/index?login_error=true` → 200, 로그인 성공, 로그아웃 후 `/user/profile` | ✅ 200 / 302 / 200 / 302 `/` / 로그인 화면으로 |

### 역할별 경로 (302→/ = 로그인 화면으로)
| 경로 | 비로그인 | 사용자 | 관리자 |
|---|---|---|---|
| `/`, `/index`, `/join`, `/dashboard`, `/search`, `/syntax` | 200 | 200 | 200 |
| `/menu/M`, `/menu/headerMenu`, `/user/viewProfile`, `GET /api/authority/wiki` | 200 | 200 | 200 |
| `/space/main/1`, `/space/tag`, `/space/1`, `/space/1/board` | 200 | 200 | 200 |
| `/wiki/2`, `/wiki/list/1`, `/wiki/fullscreen/2`, `/wiki/engine/2` | 200 | 200 | 200 |
| `/space/1/board/form`, `/space/entryList`, `/wiki/new/1`, `/wiki/edit/2`, `/wiki/mywiki`, `/user/profile`, `/user/action`, `/template/list` | 302→/ | 200 | 200 |
| `/space/form` (등급 3) | 302→/ | 403 | 200 |
| `/sysinfo`, `/list`, `/admin/index`, `/admin/group/adduser` | 302→/ | 403 | 200 |
| `POST /admin/filter/create`, `POST /admin/user/approve` | 302→/ | **403** | 404 (파라미터 없음) |
| `POST /user/updateUserProfile` | 302→/ | 200 | 200 |
| `GET /api/users` | 401 | 200 | 200 |
| `GET /api/admin/users/managers` | 401 | 403 | 200 |
| `GET /service/employees` (예제 REST) | 302→/ | 403 | 200 |
| `GET /service/extentionList/1` (기존 permitAll) | 200 | 200 | 200 |
| `/nothing/here`, `/tempupload`, `/calendar` (목록에 없음) | 302→/ | 404 | 404 |

파라미터 없이 보내서 기존 코드가 400·500을 낸 경로(비로그인 `/space` 400, `/moreitem/recent` 500, `POST /space/joinRequest` 500, `/wiki/2/getComment` 404)는 접근 규칙이 R-036 전과 같다. 원인은 로그의 `NumberFormatException`, `MissingServletRequestParameterException`이다.

시험 중 관리자 계정의 `GET /admin/group/adduser?...&checkGroupIdx=99`가 실제로 실행되어 없는 그룹 99에 행이 생겼다. 그 행과 변경 전 비로그인 요청이 만든 행을 지웠다.

## 남은 위험
- 비로그인 사용자는 공개 공간·위키를 계속 읽을 수 있다(기존 동작 유지). 사내 전용이라 막으려면 보안 설정의 "공간: 보기"·"위키: 보기"·"메인·검색" 허용 규칙을 지우면 된다(제품 결정 필요).
- 경로 단위 검사뿐이다. 로그인한 사용자가 남의 데이터를 바꾸는지(소유자 확인)는 컨트롤러마다 다르다. 예: `GET /admin/group/adduser`처럼 GET으로 데이터를 바꾸는 경로가 있다(관리자만, CSRF로 악용 가능 → R-026).
- `/service/*`의 업체 서버용 `permitAll` 4개는 그대로다(R-028).
- 화면은 HTTP 응답으로만 확인했다. 비로그인으로 공개 공간·위키를 브라우저에서 둘러보는 것은 해 보지 않았다.
- 규칙이 URL 문자열 비교라 Spring Security 3.0의 경로 처리(대소문자, `;jsessionid` 등)에 의존한다. Security 5(4단계)에서 `mvcMatchers` 방식으로 옮길 때 다시 확인한다.

## 검증 중 발견 (R-040으로 등록)
파라미터 없는 `POST /wiki/new`(사용자·관리자)가 `WikiServiceImpl.addWikiAllContents` 131행의 NPE로 끝나면서 트랜잭션이 정리되지 않았다(`DBHandleException`만 롤백). 연결이 Tomcat 작업 스레드에 묶인 채 남아 같은 스레드의 다음 요청이 그 트랜잭션에 참여했고, 그 뒤 저장한 위키 `r036test`는 SUCCESS 응답을 받았지만 커밋되지 않았다. 다른 스레드의 위키 저장은 `Lock wait timeout`으로 실패했다. `information_schema.innodb_trx`에 14:14:52~53에 시작된 트랜잭션 2개(그중 하나는 행 4개 변경)가 남아 있었고, 앱을 재시작하자 롤백되어 풀렸다(`r036test`는 사라짐). F2~F4는 재시작 뒤 다시 실행해 통과했다.
