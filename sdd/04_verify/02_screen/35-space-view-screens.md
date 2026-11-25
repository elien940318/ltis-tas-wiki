# 35. 공간 보기 화면 React 전환 (9단계 9-2, 1/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/35-space-view-screens.md` |
| 구현 | `03_build/02_screen/35-space-view-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F2·F11·F12·F15·F16·F18·F19·F21, 새 F22) 그대로. 시험 전에 개발 DB를 scratchpad `backup35.sql`(회원 3·공간 2·위키 0, Flyway 6)로 백업했다. 34처럼 예전 시험 회원(4번)·공간(2번 `r022space2`, 사용 안 함)이 권한 행렬의 전제(회원 1·2, 공간 1만)와 맞지 않아, 둘(회원 4의 프로필·그룹 소속 포함, 다른 참조 없음)을 지운 `seed35.sql`을 만들어 시나리오마다 이것으로 되돌렸다. 끝나고 `backup35.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B1·B2 | `docker compose restart app`(컨테이너 안 `mvn clean package`, 화면 포함) | ✅ `Started TasWikiApplication in 19.959 seconds`, `/actuator/health` `{"status":"UP"} 200`, `Schema `glider` is up to date. No migration necessary.` |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 97, Failures: 0, Errors: 0, Skipped: 0`(83 + `WikiTreeTest` 6 + `SpaceViewServiceTest` 8), 화면 `Test Files  9 passed (9)`·`Tests  54 passed (54)`(46 + `SpacePages.test` 8), `BUILD SUCCESS`. 그 전 실행 2번은 결과가 아니다: ① Git Bash가 `-f /src/pom.xml`을 Windows 경로로 바꿔 `POM file … does not exist`(34와 같은 실수, `MSYS_NO_PATHCONV=1`로) ② 앱 재빌드와 동시에 돌린 실행에서 `WikiPages.test.tsx > 리비전 …`이 `Unable to find a label with the text of: 리비전 비교`(지연 로딩 화면이 기본 1초 안에 안 뜸, 이번에 고치지 않은 화면). 다른 빌드가 없을 때 다시 돌려 위 결과 |
| B3 | `src`·`frontend/src`·`docker`·`pom.xml`에서 지운 JSP·주소·메서드·쿼리·화면 JS 이름 grep | ✅ 0건(걸린 4줄은 대시보드 `mainService.js`가 따로 가진 같은 이름 함수 `initUpdate`·`callBackRecentUpdate`), `getRealPath`는 주석 3줄뿐, React 코드의 `/space/main/` 0건 |
| F11·F12 | curl(회원 `user@`) | ✅ `/api/spaces` `{"data":[{"spaceIdx":1,"name":"기본공간",…,"favorited":false}]}`, `?scope=x` `400 BAD_REQUEST "scope는 all, joined, owned 중 하나입니다."`, `/api/spaces/2`(사용 안 함) `NOT_FOUND "공간이 없습니다."`, `/api/spaces/999` 404, `wiki-tree?page=abc` 400, `page=-5` → `"page":1`. 옛 주소: `/space` → `/app/spaces`, `/space/main/1` → `/app/spaces/1`, `/space/1` → `/app/spaces/1/info`, `/space/entryList` → `/app/spaces?scope=joined`, `/space/openList` → `/app/spaces?scope=owned`(모두 302), `/app/spaces/1` 200 |
| F16 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 92, `!!` 0(34의 84 + 35 절 8). 조회 행렬 `공간 정보 API /api/spaces/2 (조회) 403 200 200 200 200`, `위키 트리 API … 403 200 200 200 200`, `옛 공간 메인 /space/main/2 (이동 302) 302 302 302 302 302`. 변경 행렬: `OK stranger 기대 403 실제 403 공간 즐겨찾기 API`, `OK viewer 기대 200 실제 200 공간 즐겨찾기 API {"data":{"added":true}}`, `OK stranger 기대 409 … 가입 신청 API(이미 신청함)`, `(이미 구성원)`, `(전체 공개 공간)` 409, `(없는 공간)` 404, `OK stranger 기대 200 실제 200 가입 신청 API(볼 권한 없이) {"data":{"message":"가입 신청했습니다. …`, `(두 번째)` 409, `35 새 가입 신청 수=1 종류=REQUEST 상태=REQUEST 신청자=5`. 목록 실측: `/api/spaces?scope=all`·`joined`·`owned`·`/api/spaces/2`·`/api/spaces/2/wiki-tree` 모두 `stranger[]`(viewer는 `r043비공개공간`·위키 제목이 보임). stranger 칸이 빈 줄이 아닌 것은 34와 같은 두 줄(`/api/tags/wikis?tag=r043mdtag`의 되돌려 준 검색어, `/user/myspace`의 본인 가입 신청)뿐 |
| F22 화면 | `bash sdd/99_toolchain/browser/run.sh spaces`(시드 DB) | ✅ 10단계 `OK`, `합계 19, 403 또는 토큰 없음 0`. 주요 출력: `비공개 공간 3`, `첫 문서 23, 하위 200`, 즐겨찾기 `POST 200, DELETE 200`, `1페이지 11개(하위 포함), 2페이지 ["r035 문서 02"]`, `join-requests 200`. 콘솔 오류 1건 `user /dashboard … 404`는 회원 2번의 예전 시험 프로필 사진(`/2/20261123/thumb/…png`, 데이터 폴더에 `20261123` 폴더 없음, 브라우저 README의 기존 상황). 처음 3번은 실패해서 고쳤다(아래) |
| S1·S3·S4·F2·F15·F18·F19·F21 | 시드 DB에서 브라우저 `main` → `react` → `markdown` → `lists` | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". 요청 수 main 13·react 5·markdown 33·lists 7(34와 같음). 콘솔·페이지 오류 main·react·markdown 0, lists 1(위와 같은 프로필 사진 404) |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0, `innodb_trx` 0. 이번 시험의 `ERROR` 2건 `GliderwikiHandlerExceptionResolver : null`: 권한 행렬 1회의 기존 건(34와 같음)과 브라우저 첫 실행의 옛 공간 만들기 NPE(아래) |
| 되돌리기 | `backup35.sql` 복원 | ✅ 회원 3·공간 2·위키 0 |

### 고친 것 (검증에서 찾음)
- **403 화면에서 가입 신청한 뒤 안내가 사라짐**: 신청 성공 뒤 공간 정보를 다시 읽게 했는데, 403으로 데이터가 없는 쿼리는 다시 읽을 때 '불러오는 중'으로 돌아가(TanStack Query 5) 안내와 "보냈습니다" 표시가 없어졌다(신청 행은 DB에 들어감). 정보를 읽은 화면에서만 다시 읽게 고치고, 화면 테스트에 "정보를 다시 읽지 않음"을 넣었다. 고치기 전 동작으로 돌려 이 테스트가 실패하는 것(`Tests 1 failed | 7 passed (8)`)을 확인했다.
- **위키 트리 저장 방식**(구현 중): 브라우저 시험 데이터를 짜다가 `we_wiki_parent_idx`가 직계 부모가 아니라 글타래 번호인 것을 확인하고 트리를 다시 짰다(구현 기록 메모).
- 도구: 브라우저 `spaces` 단계의 시험 데이터 ① 옛 공간 만들기 POST에 구성원 목록을 넣지 않아 500(옛 저장 코드 NPE, 화면 폼은 늘 보냄) → 관리자 자신을 구성원으로 ② 12개 문서가 같은 초에 만들어지면 최근 변경 순이 번호 순으로 갈려 하위 문서가 2페이지로 감 → 하위 문서를 1.1초 뒤에 만든다.

## 남은 위험
- 옛 공간 만들기·수정(`POST`·`PUT /space/create`)은 구성원 목록이 비면 NPE가 난다. 36에서 옮길 때 정리한다.
- 가입 승인은 회원 권한 행을 넣지만 공개 범위가 그룹인 공간은 회원 행을 보지 않아 승인해도 볼 수 없다(옛 동작). 36에서 정한다.
- 이전 가입 신청·초대 기록(거절·취소 포함)이 있으면 다시 신청할 수 없다(옛 규칙 유지, 화면은 버튼을 숨기고 API는 409 안내).
- 공간 메인의 게시판·공간 설정·가입 관리 버튼, 공간 목록의 "공간 만들기"는 36·37까지 JSP 화면을 연다.
- 공간 위키 트리는 공간의 사용 중인 위키를 모두 읽어 서버에서 묶는다. 시드 규모에서만 쟀다.
- 배포하지 않음.
