# 36. 공간 관리 화면 React 전환 (9단계 9-2, 2/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `40-my-info-screens`(로고 그림 검사를 공용 `api/UploadedImage`로 빼냄, 받은 초대 수락 화면을 React `/app/my/spaces`로) |
| 선행 작업 | `35-space-view-screens`, `23-space-permission` |
| 계획 | `02_plan/02_screen/36-space-manage-screens.md` |
| 검증 | `04_verify/02_screen/36-space-manage-screens.md` |
| 날짜 | 2026-11-25 |

## 결과 요약
공간 만들기·설정(권한 3종·로고)·가입 관리(승인·거절·초대)를 React로 옮기고 옛 주소 3개를 이동시켰다. 사용자 결정대로 그룹 공개 공간도 회원 권한 행(가입 승인·초대 수락·설정에서 지정한 그룹 밖 회원)을 인정한다. 조사·구현 중 찾은 옛 버그 세 가지를 고쳤다: 초대를 수락해도 권한이 생기지 않음, 초대 수락 API가 요청의 공간 번호로 가입 기록의 공간을 덮어씀(수락 때 권한을 주면 다른 공간에 들어갈 수 있었을 것), 수락 때 자체 ORM이 초대한 사람을 비움. 옛 공간 저장·초대·승인 주소와 JSP·화면 JS·전용 플러그인을 지웠다.

## A. 권한 판정 변경
| 파일 | 내용 |
|---|---|
| `sql/SpaceManage.xml`(`viewableSpace`) | 회원 권한 행 조건을 `USER`일 때만에서 `USER`·`GROUP`일 때로 |
| `SpacePermissionService.hasAuthorityRow` | `GROUP`이면 그룹 행이 없을 때 회원 행도 본다 |
| `sql/SpaceView.xml`(35 `granted`·`members`) | 같은 판정. 공간 정보의 회원 목록도 그룹 공개일 때 보인다 |
| `SpacePermissionServiceTest` | `지정_그룹_공간도_회원_행을_인정한다` 추가 |

## B. 서버 (새 API)
| 파일 | 내용 |
|---|---|
| `sql/SpaceSettings.xml`(새), `mybatis-config.xml` | 이름 중복, 공간 넣기(생성 키)·바꾸기, 권한 행 지우기·넣기(종류별, 옛 모양), `grantViewIfAbsent`, 있는 그룹·회원, 설정 값·선택된 그룹·회원, 그룹 목록·회원 검색, 로고 행, 대기 신청·보낸 초대, 가입 기록 읽기·상태 바꾸기·초대 넣기 |
| `web/space/settings/SpaceForm`(새) | 요청 본문과 `normalize()`(이름 1~100자·설명 800자·공개 범위 3종, 번호 검사·중복 제거, 공개 범위에 맞지 않는 목록 비우기: 전체는 모두, 구성원은 그룹, 그룹은 그룹과 회원을 둘 다) |
| `web/space/settings/SpaceSettingsDao`·`SpaceSettingsService`(새, `@Transactional`) | 만들기(이미지 행도 넣음)·바꾸기(같은 이름 409, 없는 그룹·회원 400), 설정 값, 그룹·회원 검색(LIKE 이스케이프), 로고(`Logo.check`: 확장자·2MB·`ImageIO`, 데이터 폴더 `real/space/{공간}/{임의 이름}`)·기본 그림, 가입 관리(승인 → `grantViewIfAbsent`, 다른 공간·초대 번호 404, 처리한 신청 409), 초대(구성원·기록 있는 회원·승인 안 된 회원 건너뜀, 전체 공개 409) |
| `api/SpaceSettingsApiController`(새) | `POST /api/spaces`(등급 3), `GET …/settings`, `PUT /api/spaces/{idx}`, `POST`·`DELETE …/logo`, `GET /api/space-members/groups`·`users`, `GET …/joins`, `PUT …/joins/{joinIdx}`, `POST …/invites`. 나머지는 `requireManage` |
| `SpaceViewService` | `joinStateOf`(초대 대상 판단에 35 가입 상태 판단을 씀) |
| `UserActionServiceImpl` | 초대 수락·거절·신청 취소를 대기 중인 기록과 맞는 종류만(`allowedTransition`), 공간 번호·초대한 사람은 기록 값, 수락하면 `grantViewIfAbsent` |

## C. 지운 것·이동
| 파일 | 내용 |
|---|---|
| `SpaceController` | 이동만 남김: 35의 5개 + `GET /space/form` → `/app/spaces/new`, `/space/{idx}/form` → `/app/spaces/{idx}/settings`, `/space/joinManage/{idx}` → `/app/spaces/{idx}/members`. 대시보드 JSP용 `/space/addFavorite`·`/space/checkSearchSpaceInfo`(메서드 이름 정리)는 남김. 나머지 14개 주소 삭제 |
| `SpaceService`·`SpaceDao`·`SpaceManage.xml` | 대시보드의 최근 공간과 게시판 JSP의 공간 정보, 권한 판정 쿼리만 남기고 옛 저장·권한 목록·가입 관리 메서드와 쿼리 삭제 |
| `WikiApiController` | 옛 폼만 쓰던 `GET /api/spaces/{idx}/authority/groups`·`users` 삭제 |
| `GliderwikiAccessDeniedHandler`, 보안 설정 | 지운 `/space/createSpaceCheck`의 특수 처리와 규칙, `/space/*/form`·`/space/form`의 등급 3 규칙 삭제(설정은 공간 관리 권한, 만들기는 API가 등급 검사·화면이 안내) |
| `common/include/MainHeader.jsp` | 헤더 "공간생성하기"의 등급 확인 AJAX 대신 바로 이동 |
| `space/form.jsp`·`joinManage.jsp`, `resource/glider/space/spaceService.js`, 플러그인 `jquery-user-list-layer.js`·`jquery-group-info-layer.js` | 삭제. `space/board/list.jsp`의 쓰지 않던 `spaceService.js` 태그 삭제 |
| `src/test/.../SpaceServiceTest` | 지운 옛 저장(`create`)의 시험이라 삭제 |

## D. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/spaceSettings.ts`(새) | 타입과 훅(설정·그룹·회원 검색·만들기·저장·로고·가입 관리·승인·초대), `CREATE_GRADE` |
| `src/components/UserPicker.tsx`(새) | 닉네임·이름 찾기 → 더하기, 고른 회원 배지와 빼기(이름은 글자로) |
| `src/pages/SpaceFormPage.tsx`(새) | 만들기(등급 3 미만은 안내만)·설정 같은 폼: 이름·설명·대시보드 공개, 조회·수정 권한(전체·그룹 지정(`MultiSelect` + 그룹 밖 회원)·구성원 지정), 저장 뒤 만들기는 설정 화면으로. 설정 화면의 로고(`FileButton`, multipart)·기본 그림 |
| `src/pages/SpaceMembersPage.tsx`(새) | 가입 신청(승인·거절), 초대(관리자 자신은 결과에서 뺌, 건너뛴 수 안내), 보낸 초대 상태 |
| `src/App.tsx`, `SpaceMainPage.tsx`, `SpacesPage.tsx` | 라우트 3개, 메인의 공간 설정·가입 관리 버튼을 화면 안 이동으로, 목록의 공간 만들기는 등급 3 이상에게만 |
| `src/pages/SpaceManagePages.test.tsx`(새), `SpacePages.test.tsx` | 화면 테스트 5개(만들기 본문·이동, 등급 안내, 설정 채우기·409, 로고 multipart·헤더 토큰, 가입 관리 승인·초대·상태), 35 테스트의 버튼 기대값 |

## E. 단위 테스트 (`src/test`)
- `web/space/settings/SpaceSettingsTest`(7): 이름·설명 검사, 공개 범위 값, 공개 범위별 목록 정리(그룹 공개는 그룹과 회원), 0 이하 번호, 대시보드 공개 기본값, 로고 검사(정상 png, html 확장자, 그림이 아닌 내용, 빈 파일, 2MB 넘음), 로고 주소·LIKE 패턴
- `web/user/service/UserActionServiceImplTest`(2): 대기 중인 초대만 수락·거절, 대기 중인 신청만 취소
- `SpacePermissionServiceTest`(+1), `SpaceViewServiceTest`(옛 주소 3개 단언 추가)

## F. 도구·문서
- `99_toolchain/permission`: `read.sh` 공간 설정·가입 관리 행을 새 API 2개와 옛 주소 이동 2개로(옛 권한 목록 API 행 삭제), `write.sh` 공간 관리 절을 새 API 시험으로(설정 403, 만들기 등급·같은 이름·없는 회원, 초대·승인 403·404, 로고 403·가짜 그림 400·200, 그룹 공개 공간의 승인 전 403·승인 뒤 200·다시 승인 409, 초대 → 공간 번호를 위조한 수락 → 볼 수 있음, 원래 설정으로 되돌림), `lists.sh`에 새 API 4개
- `99_toolchain/browser`: 새 단계 `spacemanage`, `spaces` 단계의 시험 공간을 새 만들기 API로
- `01_planning`: `runtime-architecture.md`(권한 판정, React 화면 3행, 공간 관리 구성), `api-conventions.md`(API 8행, 초대 수락 설명, 옛 권한 목록 2행 삭제), 대장·로드맵

## 메모
- 공간 설정은 이제 공간 관리 권한(개설자·등급 9)만 본다. 옛 JSP는 보안 설정의 등급 3 규칙 때문에 등급 1 개설자에게 403이었다(저장 주소는 등급을 보지 않았다).
- 대시보드 공지 쿼리(`MainManage` 공지)는 그룹 공개 공간의 회원 행을 보지 않아 가입으로 들어온 회원에게 공지가 덜 보인다(누출은 아님, 9-3에서 대시보드와 함께).
