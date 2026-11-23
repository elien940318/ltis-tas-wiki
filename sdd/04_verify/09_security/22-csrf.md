# 22. CSRF 보호 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-026 |
| 계획 | `02_plan/09_security/22-csrf.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 방법
1. 개발 DB를 `mysqldump`로 백업했다.
2. curl로 서버 동작(토큰 없음·틀림·있음, GET 상태 변경, 로그아웃)을 확인했다.
3. headless Chromium(Playwright 1.49.1 공식 이미지, compose 네트워크)으로 화면을 실제로 눌렀다: `sdd/99_toolchain/browser/run.sh join|main|rest`. GET 외 요청을 모두 기록해서 응답 코드와 토큰(헤더 또는 필드) 유무를 셌다.
4. 토큰을 붙이도록 바꾼 curl 시나리오(`04_verify/10_test/README.md`)를 처음부터 끝까지 실행했다.
5. 끝난 뒤 백업으로 되돌렸다(회원 2명, 위키 2건). 시험 중 올린 파일은 앱 컨테이너에서 지웠다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` | ✅ BUILD SUCCESS, **24건** 실패 0(기준선과 같음) |
| B2 | `docker compose --profile app up -d`, `restart app` | ✅ 필터 체인에 `CsrfFilter`, Root 컨텍스트·서블릿 초기화 완료, `SEVERE` 0 |
| B3 | `csrf disabled`, GET으로 부르는 5개 주소, GET 로그아웃 링크, `$.form.get("/wiki/replace`, GET `/logout` 매핑 (`src` main·test, `docker`, `pom.xml`) | ✅ 모두 0건 |
| F15 토큰 없음 | 비로그인 로그인 POST, 틀린 `_csrf`, `/api/account/find-id`, 로그인 후 `/api/wikis/1/agree`, `/space/addFavorite` | ✅ 403. API는 `{"error":{"code":"CSRF_INVALID",...}}` |
| F15 토큰 있음 | 로그인(302 → `/dashboard`), API 공감(200), 인맥 추가 POST(200) | ✅ |
| F15 토큰 교체 | 로그인 전 토큰으로 API 호출 | ✅ 403(로그인하면 토큰이 바뀜) |
| F15 GET 상태 변경 | GET `/admin/group/adduser`, `/user/addfriend`, `/wiki/removeFile`, `/template/delete/{idx}`, `/wiki/replace/...`, `/logout` | ✅ 모두 404, 컨트롤러 실행 안 됨(계획의 405가 아니라 기존 오류 처리의 404. 계획 메모 참고) |
| F1 로그아웃 | POST `/logout` 토큰 없음 / 있음 | ✅ 403 / 302 → `/`, remember-me 쿠키 삭제, 이어서 `/dashboard`는 로그인 화면으로 |
| 브라우저 join | 비로그인 가입 화면(아이디·닉네임 중복 확인, 가입 신청) | ✅ 3건 모두 헤더 토큰, 403·토큰 없음 0 |
| 브라우저 main | 로그인 폼, 위키 작성(첨부 XHR 업로드·AJAX 저장), 프로필 사진 업로드·저장, 게시글(form:form 네이티브 제출), 템플릿 작성·삭제, 인맥 추가, 접근 제어 등록(버튼 제출 → `this.submit()`)·삭제(JS로 만든 폼), 그룹 회원 추가, 관리자 헤더 로그아웃(→ `/admin/wikiadminlogin`), 관리자 로그인 | ✅ 14건, 403·토큰 없음 0. XHR은 헤더, 네이티브 폼은 `_csrf` 필드 |
| 브라우저 rest | 첨부 삭제, 위키 수정, 댓글, 리비전 되돌리기(새 리비전 3, 본문이 1번 내용으로), 가입 승인, 첫 화면 로그아웃 버튼, 승인된 새 회원 로그인, 다른 탭에서 로그인해 토큰이 바뀐 뒤 열려 있던 화면의 AJAX | ✅ 10건, 403·토큰 없음 0. 열려 있던 화면의 AJAX 200 |
| S4 | 브라우저 콘솔·페이지 오류 | ✅ 기존 동작 1건만: 프로필 사진이 없는 사용자의 빈 이미지 주소(`/resource/real`) 404 |
| R-015 회귀 | 프로필 사진 업로드 뒤 미리보기 | ❌ → ✅. `/resource/temp//1/...` 500(`StrictHttpFirewall`이 `//` 거부) → 고친 뒤 200 |
| 시나리오 | `04_verify/10_test/README.md`의 시나리오 전체(`pc`로 토큰) | ✅ 기대값과 같음. 공감 `-1`, 공간 가입 `0`, 초대 `"FAIL"`은 개발 DB에 이미 공감·가입·초대가 있어서 나온 값(토큰은 통과) |
| F7·F9·F11·F12 | 관리자 화면, 가입 → 승인 대기 → 승인 → 로그인, API 401·403, 기본 거부 | ✅ 시나리오와 브라우저 확인에 포함 |
| F13 | 시나리오·브라우저 확인 뒤 `information_schema.innodb_trx`, 앱 로그 `트랜잭션 누수` | ✅ 0건 |
| 줄바꿈 | 바뀐 파일의 CR·LF | ✅ 변경 전과 같은 형태(diff는 고친 줄만) |

## 남은 위험
- **사람이 직접 브라우저로 누르는 확인은 하지 않았다.** headless Chromium으로만 확인했다. 브라우저에 예전 `wiki.js`가 캐시돼 있으면 모든 POST가 403이 되므로 **강력 새로고침(Ctrl+F5)이 필요하다**(정적 파일에 버전 쿼리가 없음).
- 이번에 누르지 않은 화면: 공간 만들기·설정(`form:form` + `form.submit()`), 공간 로고 업로드(`ajaxSubmit`), 게시글 수정(`_method=PUT`), 하위 위키, 관리자 엑셀 일괄 등록, 관리자 회원·공간·위키·게시판 관리의 POST 폼, 첫 화면의 아이디 찾기, 공감 버튼. 모두 위에서 확인한 공통 처리(prefilter, 폼 제출 감싸기, `form:form`)를 거친다.
- 시나리오 실행 중 GET `/user/addfriend`가 한 번 500이었다. 로그는 `Request method 'GET' not supported`(컨트롤러 실행 안 됨)이고, 앱 재시작 직후를 포함해 다시 해 보면 404였다. 재현하지 못했다.
- 토큰 쿠키는 JS가 읽을 수 있다. XSS가 있으면 토큰을 읽을 수 있다(meta 태그 방식도 같다). XSS는 R-025(8·9단계)에서 다룬다.
- 토큰이 없는 화면 POST(쿠키를 지운 경우 등)는 레이아웃 없는 403 화면이 나온다. 사용자 안내 문구는 없다.
- 첨부 삭제·템플릿 삭제·리비전 되돌리기는 대상의 작성자·공간 권한을 확인하지 않는다 → R-043(접수).
- `sysinfo.jsp`(관리자 전용)가 환경 변수를 그대로 출력한다 → R-028에서 다룬다.