# 47. 옛 위키 화면·옛 태그 파서 제거와 옛 형식 문서의 React 처리 (9단계 9-5, 1/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-016, R-017 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/47-legacy-wiki-removal.md` |
| 구현 | `03_build/02_screen/47-legacy-wiki-removal.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S4, F11·F12·F15·F16, F18·F19·F20(빌드), F21~F25·F29, 새 F32, F13.
- 스키마 변경은 없다(V10 그대로).
- 시험은 시드 `seed46.sql`에서 했다. 시드에는 옛 형식 문서가 없어서, API로 만든 위키를 SQL로 GLIDER로 바꿔 시험했다.
- 끝나고 사용자 DB를 `backup46.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 151, Failures: 0, Errors: 0, Skipped: 0`(153 − 옛 저장 경로 시험 4 + 이동 시험 2), 화면 `Test Files  17 passed (17)`·`Tests  95 passed (95)`(94 + 옛 형식 수정 1), `BUILD SUCCESS`. PC `tsc --noEmit` 오류 없음 |
| F20(빌드) | `bash sdd/99_toolchain/converter/run.sh build` | ✅ `build exit=0`. 변환기는 앱의 렌더러 소스만 함께 컴파일하고, 옛 파서에는 의존하지 않는다 |
| B3 | 지운 코드 참조 | ✅ 컴파일 성공. 아래 이름의 참조가 `src/main`·`src/test`·`converter`에 0건이다(변환기 주석 제외): `GliderTagParser`·`GliderTagPaserUtil`·`WikiEngineService`·`WikiTemplateService`·`WikiRegistDao`·`DiffEngine`, JSP `wiki/*`·`revision/*` |
| S4·B2 | `docker compose restart app` | ✅ `/actuator/health` 200 |
| F32·F11·F12·F16·F19 | `bash sdd/99_toolchain/permission/all.sh seed46.sql` | ✅ `OK` 264, `!!` 0. 시험 데이터 줄 `데이터: wiki=23 … tag=2 fav=2`(API로 만듦). 판정 줄 원문은 아래에 적는다 |
| F32 화면 | 시드에서 `run.sh legacy GWIKI=23` | ✅ 3단계 `OK`, "403 또는 토큰 없음 0". 판정 줄 원문은 아래에 적는다 |
| F18·F21~F29·F15 | 시드에서 `join` → `main` → `rest` → `account`, `system`·`members`·`admin`·`wikidelete`(각각 시드), `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK` 수: join 8, main 8, rest 6, account 5, system 5, members 6, admin 8, wikidelete 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6.<br>main `POST 200, 이동 /app/wikis/23/edit`, rest `이동 /app/wikis/23/revisions` |
| 콘솔 오류 | 위 단계 | 아래 세 건뿐이다(46과 같다).<br>• rest가 일부러 보내는 `POST /api/wikis/1/agree` 404.<br>• 시드의 프로필 사진 파일 없음 404.<br>• wikidelete가 일부러 확인하는 404 |
| F13 | 시험 뒤 앱 로그 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup46.sql` 복원 | ✅ `공간 3, 회원 3, V10` |

권한 행렬(F32·F11·F12·F16·F19)의 판정 줄 원문:
- `read.sh`(stranger, viewer, editor, owner, admin 순)
  - 위키 조회 API 5줄: `403 200 200 200 200`.
  - 옛 주소 9줄: 모든 역할 `302`.
  - 옛 내보내기·첨부·댓글 4줄: 모든 역할 `404`.
- `write.sh`
  - `OK editor 기대 404 … 옛 저장 경로(지움)` 15건.
  - 템플릿 삭제 API: stranger 403, owner 200.
- 47 절, 옛 형식 문서 보기
  - 응답: `"format":"GLIDER" "source":"[b]r047bold[/b] <script>alert(1)</script>"  html 칸: 0, markdown 칸: 0`.
  - 볼 권한만으로 수정 403, 옛 리비전 409, 수정 권한으로 저장 200.
- 47 절, 저장 뒤
  - 응답: `"format":"MARKDOWN" "revision":2  html: "html":"<p><strong>r047bold</strong></p>\n"`.
  - DB: `47 문서 형식=MARKDOWN 리비전=2 원문=**r047bold** / 백업(리비전 1) 형식=GLIDER 원문=[b]r047bold[/b] <script>alert(1)</script>`.
  - 옛 형식 리비전 되돌리기 400.
- 47 절, 옛 주소: `/wiki/28 → 302 /app/wikis/28`, `/wiki/edit/28 → …/edit`, `/wiki/engine/28 → …/revisions`, `/wiki/new/2 → /app/spaces/2/wikis/new`, `/wiki/new/2/28 → …?parent=28`, `/template/list → /app/templates`.

브라우저 `legacy` 단계(F32 화면)의 판정 줄 원문:
- `원문 "[b]r047[/b] <script>alert(1)</script>", HTML 저장 버튼 0, 원문 안 script 요소 0`.
- `편집기 원문 "[b]r047[/b] <script>alert(1)</script>", PUT 200, 형식 MARKDOWN, 안내 0`.
- 리비전 `이동 /app/wikis/23/revisions`(옛 형식 표시).

### 고친 것 (검증에서 찾음)
- 브라우저 도구: `legacy` 단계가 편집기 값을 `inputValue`로 읽었다. 실제 화면의 편집기는 CodeMirror(입력 칸이 아님)라 FAIL 1건이 났다. markdown 단계처럼 `.cm-content`의 글자를 읽도록 바꾸고 다시 실행해 3단계 모두 OK였다. 화면 동작 문제는 아니었다.

## 남은 위험
- 사내 데이터의 옛 형식 문서는 변환기를 돌리지 않으면 원문으로만 보인다. 수정하면 옛 서식이 깨질 수 있다(사용자 결정 범위).
- 옛 JS·JSON 주소·SiteMesh·오류 화면은 48에서 정리한다.
- 배포하지 않았다.
