# 40. 내 정보 화면 React 전환 (9단계 9-3, 2/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043, R-034 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-3 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `39-dashboard-screen`, `36-space-manage-screens`(초대 수락 API·회원 고르기), `27-bcrypt-account`(비밀번호 강제 변경) |
| 작성일 | 2026-11-25 |
| 이후 변경 | `48-jsp-sitemesh-removal`(JSP 레이아웃이 쓰던 `POST /user/addfriend` 삭제) |
| 구현 기록 | `03_build/02_screen/40-my-info-screens.md` |
| 검증 기록 | `04_verify/02_screen/40-my-info-screens.md` |

## 사용자 결정 (2026-11-25, 9-3 시작 때)
- 프로필·비밀번호·공간가입/초대목록은 옮긴다. 내 인맥은 **React로 옮긴다**. 활동 내역(`/user/action`)은 **내 위키로 합친다**(옛 주소 이동)

## 조사 결과 (옛 동작의 문제)
- **프로필 저장(`POST /user/updateUserProfile`)이 로그인 회원이 아니라 폼의 회원 번호(`weUserIdx`)로 고친다.** 로그인한 회원이면 남의 이름·닉네임·사이트·사진을 바꿀 수 있다(비밀번호는 그 회원의 현재 비밀번호가 있어야 바뀐다). 닉네임 중복도 검사하지 않는다
- 사진은 임시 폴더에 올린 뒤 저장 때 **폼이 보낸 파일 번호(`weFileIdx`)**로 붙인다(남이 올린 파일 번호를 넣을 수 있다). 그림인지 내용을 검사하지 않는다
- 탈퇴(`POST /user/awayUser`)는 폼의 회원 번호가 로그인 회원과 같은지만 본다(문제 없음). 탈퇴 뒤 로그아웃은 화면이 한다
- 활동 내역은 내 위키(34)와 같은 목록을 공간별로 묶은 것(옛 쿼리는 공간 권한을 보지 않음)
- 인맥 화면은 `/api/users`(회원 검색)·`DELETE /api/friends/{회원}`·`/user/addfriend`(여러 명 추가)를 쓴다. `/user/addfriend`는 JSP 공통 레이아웃의 "인맥추가" 메뉴(`default.jsp`, `tooltip.js`)도 쓴다

## 범위
### A. 새 API (`/api/me/**`, camelCase, 회원 번호는 모두 세션)
새 매퍼 `MyInfo.xml`, `web/user/myinfo/` DAO·서비스(`@Transactional`), 컨트롤러 `MyInfoApiController`.
- `GET /api/me/profile` → `{userIdx, userId, name, nick, site, photoUrl}`
- `PUT /api/me/profile` `{name(1~30자), nick(1~30자, 다른 회원과 겹치면 409), site(100자)}`. 세션의 닉네임도 바꾼다
- `POST /api/me/photo` multipart `file` → `{photoUrl}`. png·jpg·jpeg·gif, 2MB, `ImageIO`로 실제 그림인지(36 로고 검사 재사용). 데이터 폴더 `real/profile/{회원}/`에 새 이름으로 저장하고 프로필의 원본·작은 그림 칸을 그 파일로. `DELETE /api/me/photo`는 기본 그림으로
- `POST /api/me/password` `{currentPassword, newPassword}`(옛 `POST /user/password`와 같은 규칙: 현재 비밀번호 확인, 6자 이상, 같으면 안 됨, 저장 뒤 세션의 초기화 표시 해제). 실패는 400
- `POST /api/me/away` `{password}` → 비밀번호가 맞으면 탈퇴 처리하고 로그아웃(세션 무효화). 틀리면 400
- `GET /api/me/space-joins` → `{requests:[{joinIdx, spaceIdx, spaceName, status, createdAt}], invites:[{joinIdx, spaceIdx, spaceName, inviterNick, status, createdAt}]}`(최근 것부터). 취소·수락·거절은 기존 `PUT /api/space-joins/{번호}`(36)
- `GET /api/me/friends` → `{mine:[{userIdx, nick, addedAt}], toMe:[{userIdx, nick, addedAt, mutual}]}`(사용 중인 것). 추가·삭제는 기존 `POST /api/friends`·`DELETE /api/friends/{회원}`, 회원 찾기는 기존 `GET /api/space-members/users?q=`(36)

### B. 비밀번호 강제 변경(R-034) 경로
- 인터셉터의 이동 주소를 `/app/my/password`로. 허용: `/app/my/password`, 화면 파일 `/app/assets/**`, `GET /api/me`, `POST /api/me/password`, `/user/password`(옛 주소 → 이동), 레이아웃 조각 `/menu/**`
- React `client.ts`의 `PASSWORD_CHANGE_REQUIRED` 이동도 새 주소로. 비밀번호 화면은 강제 변경 중이면 안내를 보이고 바꾼 뒤 대시보드로

### C. React 화면 (`frontend/`)
- `/app/my/profile` 프로필(이름·닉네임·사이트 저장, 사진 올리기·지우기, 탈퇴: 비밀번호 확인 → 로그아웃)
- `/app/my/password` 비밀번호 변경
- `/app/my/spaces` 공간 가입 신청·초대(신청 취소, 초대 수락·거절)
- `/app/my/friends` 내 인맥(내가 추가한 인맥 삭제, 나를 추가한 인맥 추가, 회원 찾아 추가)
- 메뉴에 "내 정보"(프로필·비밀번호·공간 가입/초대·인맥) 묶음

### D. 옛 주소 이동·삭제
| 옛 주소 | 새 주소 |
|---|---|
| `GET /user/profile` | `/app/my/profile` |
| `GET /user/password` | `/app/my/password` |
| `GET /user/myspace` | `/app/my/spaces` |
| `GET /user/connection` | `/app/my/friends` |
| `GET /user/action` | `/app/my/wikis` |

지운다: JSP `user/profile/profile.jsp`·`password.jsp`, `user/myinfo/userAction.jsp`·`userConnection.jsp`·`mySpace.jsp`, `client/employees.jsp`(쓰는 곳 없음), `MyInfoController`의 `POST /user/password`·`/user/profileUpload`·`/user/updateUserProfile`·`/user/awayUser`, `UserApiController`의 `/api/users`·`/api/groups`(옛 인맥 화면만 씀), 그것들만 쓰던 서비스·쿼리. **남긴다**: `/user/addfriend`(JSP 레이아웃의 인맥추가 메뉴, 9-5), `/user/favorite` 이동

### E. 도구·문서
- `99_toolchain/permission`: 새 API(남의 프로필을 고칠 수 없음: 회원 번호를 받지 않음, 닉네임 409, 사진 400·200, 비밀번호 400, 탈퇴 400), 목록 실측(`/user/action` 등 옛 주소 줄을 새 API로)
- `99_toolchain/browser`: `account` 단계(임시 비밀번호 로그인 → `/app/my/password`로만, 다른 화면·API는 막힘 → 변경 → 대시보드), 새 단계 `myinfo`(프로필 저장·사진, 공간 초대 수락, 인맥 추가·삭제, 옛 주소 이동). 다른 단계가 JSP 화면으로 쓰던 `/user/profile`은 다른 JSP 화면으로
- 문서: `runtime-architecture.md`, `api-conventions.md`, `regression_verification.md`(F26, F17 비밀번호 강제 변경 경로), 대장·로드맵

## 제외
- 로그인·가입·아이디 찾기(41)
- 활동포인트, 회원 정보의 다른 칸(이메일·전화)

## 완료 기준
- `mvn test` 실패 0(자바: 입력 검사·닉네임 중복·인터셉터 허용 목록·옛 주소 / 화면: 프로필·비밀번호·공간 가입·인맥)
- 남의 프로필·사진을 바꿀 길이 없다, 사진은 실제 그림만, 비밀번호 강제 변경 중에는 새 비밀번호 화면과 그 API만 열린다
- 옛 주소 5개 이동, 지운 주소·JSP 참조 0(B3)
- 브라우저 `myinfo`·`account` 단계와 기존 단계 통과, 콘솔 오류 0
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 새 API·매퍼, 인터셉터, 옛 경로 이동·삭제, 단위 테스트
- [x] 2. 화면: 프로필·비밀번호·공간 가입·인맥, 화면 테스트
- [x] 3. 도구(권한 행렬·브라우저)
- [x] 4. 리뷰·검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·화면, 컨트롤러·JSP 삭제 |
| B3 | 지운 주소·JSP 참조 0 |
| S1·S3·S4 | 헤더 메뉴 "내 정보"의 옛 주소 → 이동, 콘솔 오류 |
| F11·F12·F15·F16 | 새 API 401·JSON·CSRF, 남의 프로필, 목록 실측 |
| F17 | 비밀번호 변경·강제 변경 경로(R-034) |
| F5·F23 | 공간 가입 신청·초대(수락 API) |
| F18·F21·F25 | React 화면, 내 위키(활동 내역), 대시보드 인맥 추가 |

## 현재 메모
- 2026-11-25: 시작. 조사 결과는 위
- 2026-11-25: 구현·검증 완료. 검증에서 지운 인맥을 다시 추가할 수 없는 옛 버그를 찾아 인맥 추가를 MyInfoService로 옮겨 고침
