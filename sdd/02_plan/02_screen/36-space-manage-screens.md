# 36. 공간 관리 화면 React 전환 (9단계 9-2, 2/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `40-my-info-screens`(로고 그림 검사를 공용 `api/UploadedImage`로 빼냄, 받은 초대 수락 화면을 React `/app/my/spaces`로) |
| 로드맵 | 9단계 9-2 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `35-space-view-screens`(공간 보기, 9-2 1/3), `23-space-permission`(공간 권한) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/36-space-manage-screens.md` |
| 검증 기록 | `04_verify/02_screen/36-space-manage-screens.md` |

## 사용자 결정
- (2026-11-25, 9-2 시작 때) 공간 만들기·수정의 권한 3종(전체·그룹·구성원)과 로고는 그대로 옮긴다. 가입 신청·초대·가입 관리도 React로 옮긴다
- (2026-11-25, 36 시작 때) **그룹 공개 공간에서도 가입 승인·초대 수락으로 들어온 회원은 볼 수 있게 한다**(권한 판정을 넓힘). 공개 범위 3종은 그대로

## 조사 결과 (옛 동작의 문제)
- 초대를 수락해도 가입 기록의 상태만 `APPROVE`로 바뀌고 권한 행이 생기지 않아 공간을 볼 수 없다(`UserActionServiceImpl.updateSpaceJoinStatus`)
- 가입 승인은 회원 조회 권한 행을 넣지만, 공개 범위가 그룹이면 권한 판정이 회원 행을 보지 않아 승인해도 볼 수 없다
- 공간 만들기·수정(`POST`·`PUT /space/create`)은 구성원 목록이 비면 NPE(`Splitter.split(null)`), 저장 주소에 등급 검사가 없다(만들기 화면만 보안 설정의 등급 3 규칙)
- 로고는 임시 폴더에 올린 뒤 저장 때 복사한다. 그림인지 내용을 검사하지 않는다

## 범위
### A. 권한 판정 변경 (R-043, 사용자 결정)
- 공개 범위가 그룹(`GROUP`)일 때 그룹 권한 행에 더해 **회원 권한 행**도 인정한다(조회·수정 각각). 구성원(`USER`)일 때는 지금처럼 회원 행만
- 바꿀 곳: `SpaceManage.viewableSpace`(목록 쿼리 조각), `SpacePermissionService`(`hasAuthorityRow`), `SpaceView.granted`·`members`(35)
- 화면 설정: 그룹 공개를 고르면 그룹 선택과 함께 "그룹 밖에서 볼 수 있는(고칠 수 있는) 회원" 목록을 둔다(가입·초대로 들어온 회원이 여기 보이고 관리자가 빼거나 더할 수 있다)

### B. 새 API (`/api/**`, camelCase 전용 VO, 회원 번호는 세션)
새 매퍼 `SpaceSettings.xml`, DAO·서비스 `SpaceSettingsDao`·`SpaceSettingsService`(`@Transactional`), 컨트롤러 `SpaceSettingsApiController`.
- `POST /api/spaces` `{name, description, exposed, viewPrivacy, editPrivacy, viewGroups[], viewUsers[], editGroups[], editUsers[]}` → `{spaceIdx}`. 등급 3 이상(옛 만들기 화면의 보안 규칙과 같게). 만든 사람이 관리자. 이름 1~100자·같은 이름의 사용 중인 공간이 있으면 409, 설명 800자, 공개 범위 값 검사, 그룹·회원 번호는 사용 중인 것만 저장(없는 번호는 400)
- `GET /api/spaces/{공간}/settings`(관리) → 위 값 + 선택된 그룹·회원의 이름, 로고 주소
- `PUT /api/spaces/{공간}`(관리) 같은 본문. 권한 행은 받은 목록으로 바꾼다(조회·수정 각각). 전체 공개를 고른 쪽의 행은 지운다
- `POST /api/spaces/{공간}/logo`(관리) multipart `file` → `{logoUrl}`. png·jpg·jpeg·gif, 2MB까지, `ImageIO`로 실제 그림인지 확인(아니면 400). 데이터 폴더 `real/space/{공간}/`에 새 이름으로 저장, `we_space_image` 갱신. `DELETE /api/spaces/{공간}/logo`(관리)는 기본 그림으로
- `GET /api/space-members/groups` → `[{groupIdx, name}]`(사용 중인 그룹), `GET /api/space-members/users?q=` → `[{userIdx, nick, name}]`(승인된 회원, 닉네임·이름 검색 1~50자, 최대 50건)
- `GET /api/spaces/{공간}/joins`(관리) → `{requests:[{joinIdx, userIdx, nick, requestedAt}], invites:[{joinIdx, userIdx, nick, invitedAt, status}]}`(대기 신청, 보낸 초대)
- `PUT /api/spaces/{공간}/joins/{신청}` `{action: approve|reject}`(관리). 다른 공간의 신청·초대·이미 처리된 신청은 404·409. 승인하면 회원 조회 권한 행(이미 있으면 그대로)
- `POST /api/spaces/{공간}/invites` `{userIdxs[]}`(관리) → `{invited, skipped}`. 관리자 자신·이미 권한이 있는 회원·이미 신청·초대 기록이 있는 회원은 건너뜀. 전체 공개 공간은 409
- 초대 수락(기존 `PUT /api/space-joins/{번호}` `APPROVE`, 9-3 내 정보 화면이 씀)에 회원 조회 권한 행 추가(버그 수정)

### C. React 화면 (`frontend/`)
- `/app/spaces/new` 공간 만들기, `/app/spaces/:spaceIdx/settings` 공간 설정(같은 폼): 이름·설명·대시보드 공개, 조회·수정 권한(전체·그룹·구성원 + 그룹 선택(`MultiSelect`)·회원 검색 선택), 로고(설정 화면에서 올리기·지우기. 만들기 화면은 저장 뒤 설정 화면으로 가서 올린다)
- `/app/spaces/:spaceIdx/members` 가입 관리: 가입 신청 목록(승인·거절), 초대(회원 검색 → 초대), 보낸 초대 목록(상태)
- 공간 메인의 "공간 설정"·"가입 관리" 버튼, 목록의 "공간 만들기"(등급 3 이상만 보임)를 화면 안 이동으로

### D. 옛 주소 이동·삭제
| 옛 주소 | 새 주소 |
|---|---|
| `GET /space/form` | `/app/spaces/new` |
| `GET /space/{공간}/form` | `/app/spaces/{공간}/settings` |
| `GET /space/joinManage/{공간}` | `/app/spaces/{공간}/members` |

지운다: JSP `space/form.jsp`·`joinManage.jsp`, 화면 JS `resource/glider/space/spaceService.js`와 그것만 쓰던 플러그인(다른 데서 쓰지 않으면), `SpaceController`의 `POST`·`PUT /space/create`, `/space/logo/preUpload`, `/space/group/search`·`/space/user/search`, `/space/user/delete`·`/space/group/delete`, `/space/inviteRequest`, `/space/nameDuplicateCheck`, `/space/group/{공간}/selectList`·`/space/user/{공간}/selectList`·`/space/group/list`·`/space/user/list`, `/space/entryReject`·`/space/entryApprove`, `/space/createSpaceCheck`(과 그 보안 규칙), 기존 `GET /api/spaces/{공간}/authority/groups`·`users`(옛 폼만 씀), 그것들만 쓰던 서비스·쿼리. **남긴다**: `/space/addFavorite`·`/space/checkSearchSpaceInfo`(대시보드, 9-3), `/api/groups`·`/api/users`(내 인맥 JSP, 9-3)

### E. 도구·문서
- `99_toolchain/permission`: 옛 공간 설정·가입 관리 행을 새 API로(`read.sh`: settings·joins, `write.sh`: 설정 변경·로고·초대·승인·거절의 403·404·409·200, 그룹 공개 공간에서 승인한 회원이 볼 수 있음, 초대 수락 뒤 볼 수 있음)
- `99_toolchain/browser`: 새 단계 `spacemanage`(공간 만들기 → 설정에서 그룹 공개로 바꾸고 로고 올리기 → 다른 회원 가입 신청 → 가입 관리에서 승인 → 그 회원이 볼 수 있음, 초대)
- 문서: `runtime-architecture.md`, `api-conventions.md`, `regression_verification.md`(F23), 대장·로드맵

## 제외
- 받은 초대·내 신청 목록 화면(`/user/myspace`, 9-3). 이번에는 수락 API의 권한 행만 고친다
- 관리자 화면의 공간 관리(`/admin`, 9-4), 게시판(37)
- 대시보드 공지 쿼리(`MainManage` 공지, 그룹 공개 공간의 회원 행을 보지 않음 = 덜 보일 뿐 누출 아님, 9-3)

## 완료 기준
- `mvn test` 실패 0(자바: 입력 검사·권한 행 계산·로고 검사·초대 건너뜀 / 화면: 만들기·설정·가입 관리)
- 그룹 공개 공간에서 승인한 회원·초대를 수락한 회원이 볼 수 있다. 권한 없는 회원은 설정·가입 관리 API 403, 다른 공간의 신청 번호 404
- 옛 주소 3개 이동, 지운 주소 404(B3 참조 0)
- 브라우저 `spacemanage`·`spaces` 단계와 기존 단계 통과, 콘솔 오류 0
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 권한 판정 변경, 새 API·매퍼, 초대 수락 수정, 옛 경로 삭제·이동, 단위 테스트
- [x] 2. 화면: 만들기·설정·가입 관리, 화면 테스트
- [x] 3. 도구(권한 행렬·브라우저)
- [x] 4. 리뷰·검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·화면, 컨트롤러·JSP·화면 JS 삭제 |
| B3 | 지운 JSP·주소·JS 참조 0 |
| S1·S3·S4 | 헤더 메뉴(공간생성하기·초대/가입신청관리·공간정보수정이 옛 주소 → 이동), 콘솔 오류 |
| F11·F12·F15·F16 | 새 API 401·JSON·CSRF, 권한 판정 변경(모든 공간 권한 행렬) |
| F18·F22 | React 화면, 35 공간 보기(가입 신청·목록 범위가 바뀐 판정을 씀) |
| F5 | 내 정보의 공간가입/초대목록(초대 수락 API) |

## 현재 메모
- 2026-11-25: 시작. 조사 결과는 위 "조사 결과"
- 2026-11-25: 구현 중 찾음: 초대 수락 API가 요청의 공간 번호로 가입 기록의 공간을 덮어씀(수락 때 권한을 주게 바꾸면서 기록 값으로), 수락 때 자체 ORM이 초대한 사람을 비움, 헤더 JSP가 지운 등급 확인 주소를 부름. 공간 설정은 공간 관리 권한만 보게 했다(등급 1 개설자도 설정 가능, 옛 JSP는 등급 3 규칙으로 403)
- 2026-11-25: 구현·검증 완료
