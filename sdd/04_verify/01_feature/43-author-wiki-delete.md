# 43. 일반 회원의 본인 위키 삭제와 삭제 플래그 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-051, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/43-author-wiki-delete.md` |
| 구현 | `03_build/01_feature/43-author-wiki-delete.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F11·F12·F16, F18·F21·F22·F23·F25·F28, 새 F29). F20(변환기)은 제외: 변환기와 리비전 백업(`WikiManage.insertWeWikiBak`)은 `WE_WIKI` 칸을 명시해 읽고 쓰므로(`ConverterMain`의 UPDATE·SELECT) 칸 추가의 영향이 없다. 사용자 DB를 V7 전(`backup43pre.sql`)과 뒤(`backup43.sql`)로 백업했고, 시험은 V7 뒤 시드(`seed43.sql`)에서, 끝나고 `backup43.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| S1·S3·B2 | `docker compose restart app`(사용자 DB) | ✅ `Migrating schema \`glider\` to version "7 - wiki delete flag"`, `Successfully applied 1 migration to schema \`glider\`, now at version v7`, `Started TasWikiApplication in 30.952 seconds`. 사용자 DB `사용 중 1, 사용 안 함 0 … 삭제 플래그 Y 0`(지운 문서 없음). 시드 DB도 같은 방법으로 V7 적용(`now at version v7`) |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 139, Failures: 0, Errors: 0, Skipped: 0`(136 + `WikiDeleteServiceTest` 3), 화면 `Test Files  15 passed (15)`·`Tests  86 passed (86)`(85 + 위키 삭제 1), `BUILD SUCCESS`. PC `npm run typecheck` 오류 없음 |
| B3 | 지운 코드 | 해당 없음(지운 코드 없음. 삭제 API의 등급 검사만 서비스로 옮김) |
| F16·F11·F12·F29 | `bash sdd/99_toolchain/permission/all.sh seed43.sql` | ✅ `OK` 180, `!!` 0(42의 172 + 43 절 8). `OK viewer 기대 403 … 위키 삭제 API(볼 권한만, 남의 글)`, `OK editor 기대 403 … (수정 권한 있지만 남의 글, 등급 1)`, `편집자가 본 자기 글: "canManage":false "canDelete":true "childCount":1`, `편집자가 본 남의 글: "canDelete":false`, `관리자가 본 남의 글: "canDelete":true`, `OK owner 기대 403 … (남의 글, 등급 1)`, `OK editor 기대 200 실제 200 위키 삭제 API(처음 쓴 사람) {"data":{"msg":"처리 되었습니다.","flag":"success"}}`, 이미 지움 404, 지운 위키 보기 404, 하위 글 200, `내 위키 목록에 지운 글: 0, 공간 트리에 지운 글: 0, 트리에 하위 글: 1, 검색: 0`, 삭제 이력 `"deletedByNick":"r043u4" "deletedAt":"2026-11-26 08:31:04"`, DB `43 지운 글 27 삭제=Y 지운 회원=4 사용=N 보호=9 지운 시각 있음=1 / 하위 글 사용=Y 삭제=N / 편집자 번호=4`, `43 태그 사용=N` |
| F29 화면 | 시드 DB에서 `run.sh wikidelete` | ✅ 5단계 `OK`, "403 또는 토큰 없음 0". 관리자 글에는 회원 화면에 삭제 버튼 없음, 내 글 삭제 → 확인 창 `하위 글이 1개 있습니다` → `DELETE 200` → 공간 메인, `트리에 지운 글 0, 보기 API 404`, 관리자 삭제 이력 `"23 r051 내 글 기본공간 사용자 사용자 2026-11-26 08:32:04"`(지운 사람 = 작성자 본인) |
| F28·F18·F21~F27·S4 | 시드 DB에서 `admin`, `join` → `main` → `rest` → `account`, `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK` 수 admin 8, join 8, main 10, rest 9, account 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6 |
| 콘솔 오류 | 위 단계 | rest의 일부러 보내는 `POST /api/wikis/1/agree` 404 1건, 그리고 wikidelete·myinfo의 `== 404 응답 … GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png` 1건씩: 시드 DB의 회원 2번 프로필 사진 파일이 데이터 폴더에 없다(개발 데이터, 브라우저 도구 README의 알려진 상태). wikidelete의 `user GET /api/wikis/23` 404는 지운 뒤 일부러 확인한 것 |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup43.sql` 복원 | ✅ `공간 3, 회원 3, V7` |

### 고친 것 (검증에서 찾음)
- 권한 시험: 한글 제목을 명령줄 인자로 보내 CP949로 넘어가 400 → 영문 제목으로(CLAUDE.md의 알려진 문제)
- 브라우저 시험: 삭제 뒤 바로 화면이 옮겨 응답 본문을 읽지 못함 → 읽지 않음. 콘솔의 자원 404가 주소를 알려 주지 않아 도구가 404 주소를 함께 출력

## 남은 위험
- 지운 문서를 되살리는 기능은 없다(이력은 남음)
- 옛 형식 문서의 JSP 보기 화면에는 작성자에게 삭제 버튼이 보이지 않는다(9-5에서 JSP 삭제)
- 시드 DB의 회원 2번 프로필 사진 파일 없음(개발 데이터)
- 배포하지 않음
