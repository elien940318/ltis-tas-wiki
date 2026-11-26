# 40. 내 정보 화면 React 전환 (9단계 9-3, 2/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043, R-034 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `39-dashboard-screen`, `36-space-manage-screens`, `27-bcrypt-account` |
| 계획 | `02_plan/02_screen/40-my-info-screens.md` |
| 검증 | `04_verify/02_screen/40-my-info-screens.md` |
| 날짜 | 2026-11-25 |
| 이후 변경 | `48-jsp-sitemesh-removal`(JSP 레이아웃이 쓰던 `POST /user/addfriend` 삭제) |

## 결과 요약
프로필(사진·탈퇴 포함)·비밀번호·공간 가입 신청/받은 초대·내 인맥을 React(`/app/my/...`)로 옮기고, 활동 내역은 내 위키로 합쳤다(사용자 결정). 옛 주소 5개는 새 화면으로 이동한다. **옛 프로필 저장이 폼의 회원 번호로 남의 이름·닉네임·사진을 고칠 수 있던 문제**를 새 API(회원 번호를 받지 않음)로 없앴다. 비밀번호 강제 변경(R-034)은 React 변경 화면과 그 API만 열리게 인터셉터를 바꿨다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/MyInfo.xml`(새), `mybatis-config.xml` | 인맥 추가(대상 회원 확인, 관계 행, 추가, 다시 켜기), 프로필 읽기, 닉네임 중복(다른 회원), 이름·닉네임·사이트 저장, 사진 칸 저장(원본·작은 그림 칸을 같은 파일로), 내 가입 신청·받은 초대(공간 이름·초대한 사람), 내가 추가한 인맥·나를 추가한 인맥(서로 인맥 여부) |
| `web/user/myinfo/MyInfoDao`·`MyInfoService`(새, `@Transactional`) | 이름·닉네임 1~30자, 사이트 100자, 닉네임 409, 저장하면 세션 이름·닉네임도. 사진은 `UploadedImage`로 검사해 `real/profile/{회원}/{새 이름}`. 비밀번호 변경(옛 규칙 그대로, 틀리면 400, 세션 초기화 표시 해제), 탈퇴(비밀번호 확인 뒤 옛 `updateAwayUser`, 그 메서드가 프로그램 방식 트랜잭션을 스스로 열어 `NOT_SUPPORTED`) |
| `api/MyInfoApiController`(새) | `GET·PUT /api/me/profile`, `POST·DELETE /api/me/photo`, `POST /api/me/password`, `POST /api/me/away`(처리 뒤 세션·자동 로그인 쿠키 로그아웃), `GET /api/me/space-joins`, `GET /api/me/friends` |
| `api/UploadedImage`(새) | 36 공간 로고 검사(`SpaceSettingsService.Logo`)를 공용으로 빼냄(안내 문장의 주어만 다름). 로고 검사는 이것을 부른다 |
| `web/system/interceptor/PasswordChangeRequiredInterceptor` | 이동 주소 `/app/my/password`. 허용: `GET /app/my/password`, `/app/assets/**`, `GET /api/me`, `POST /api/me/password`, `GET /user/password`(이동), `/menu/**` |
| `web/user/controller/MyInfoController` | 옛 주소 이동 6개(`/user/profile`·`password`·`action`·`favorite`·`connection`·`myspace`)와 JSP 레이아웃이 쓰는 `POST /user/addfriend`만 남김. `POST /user/password`·`/user/profileUpload`·`/user/updateUserProfile`·`/user/awayUser` 삭제 |
| `api/UserApiController` | `/api/users`·`/api/groups` 삭제(옛 인맥 화면만 씀). `POST /api/friends`는 `MyInfoService.addFriend`로(검증에서 찾음: 옛 `WikiFunctionService.addUserFriend`는 지운 관계 행이 있으면 "이미 등록"이라 다시 추가할 수 없었다 → 지운 행은 다시 켬, 포인트는 처음만, 없거나 탈퇴한 회원 404. 옛 메서드 삭제) |
| 서비스·DAO·쿼리 삭제 | `UserProfileService.updateUserProfile`, `UserActionService`·`Dao`의 `getMyWikiLogAction`·`getSpaceInfoByIdx`·`getUserSpaceJoinList`, `UserConnectionService`·`Dao`의 `getMyConnection`, `CommonService`·`Dao`의 `getGroupList`와 그 쿼리(`MemberManage` 4개, `CommonManage.getGroupList`) |
| JSP 삭제 | `user/profile/profile.jsp`·`password.jsp`, `user/myinfo/userAction.jsp`·`userConnection.jsp`·`mySpace.jsp`, `client/employees.jsp`(쓰는 곳 없음) |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/myinfo.ts`(새) | 프로필·사진(바꾸면 헤더 닉네임 `/api/me`도 다시 읽음)·비밀번호·탈퇴·공간 가입(기존 `PUT /api/space-joins/{번호}`)·인맥(기존 `POST /api/friends`·`DELETE /api/friends/{회원}`) |
| `src/pages/MyInfoPages.tsx`(새) | 내 정보 하위 메뉴(강제 변경 중에는 숨김), 프로필(아이디는 읽기만, 사진 올리기·기본 그림, 탈퇴 확인 창 → 첫 화면), 비밀번호(확인 칸 불일치 막음, 서버 오류 안내, 강제 변경 중이면 안내·바꾼 뒤 대시보드), 공간 가입·초대(대기 중인 것만 수락·거절·취소 버튼, 승인된 공간은 링크), 내 인맥(회원 찾아 추가 `UserPicker`, 삭제, 나를 추가한 인맥은 서로 인맥 배지 또는 나도 추가, 탈퇴한 회원 표시) |
| `src/api/client.ts` | `PASSWORD_CHANGE_PATH` → `/app/my/password` |
| `src/App.tsx`, `src/layout/AppLayout.tsx` | 라우트 4개, 헤더 "내 정보" |
| `src/pages/MyInfoPages.test.tsx`(새), `src/api/client.test.ts` | 화면 테스트 5개(프로필 저장·409, 탈퇴, 비밀번호 불일치·400·강제 변경 뒤 이동, 초대 수락·신청 취소, 인맥 삭제·나도 추가), 강제 변경 이동 주소 |

## C. 단위 테스트 (`src/test`)
- `web/user/myinfo/MyInfoServiceTest`(7): 세션 회원에게 저장·세션 갱신, 남의 닉네임 409(세션 그대로), 길이, 사진 주소·원래 이름, 그림만, 인맥 추가(지운 관계 다시 켜기·포인트는 처음만·본인·없는 회원 404), 옛 주소 6개
- `PasswordChangeRequiredInterceptorTest`: 이동 주소, 허용 목록(React 화면·자산·`/api/me`·비밀번호 API·옛 주소·레이아웃), 다른 내 정보 API·화면은 막힘(+1)

## D. 도구·문서
- `99_toolchain/permission`: `write.sh` 40 절(본문에 남의 회원 번호를 넣어도 자기 것만, 남의 닉네임 409, 공백 400, 사진 400·200, 비밀번호·탈퇴 틀림 400, DB 확인), `read.sh` 내 정보 API·옛 주소 2개, `lists.sh` 옛 내 정보 주소·`/api/users`·`/api/groups` → 내 정보 API 3개
- `99_toolchain/browser`: 새 단계 `myinfo`. `account` 단계를 React 변경 화면으로(강제 변경 중 `/api/me/profile`·`/api/dashboard` 403 확인, React 로그아웃). `main`의 옛 프로필 사진 단계를 빼고, jQuery가 필요한 단계는 로그인한 첫 화면(`/index`, JSP)에서 보낸다. `lists`의 JSP 헤더 검색창은 그 주소(`/search?qry=`)로
- `04_verify/10_test/README.md`: F13·F5 curl을 새 API로
- `01_planning`: `runtime-architecture.md`(비밀번호 강제 변경 경로, React 화면 행, 내 정보 구성), `api-conventions.md`, `regression_verification.md`(F26), 대장·로드맵

## 메모
- 일반 회원이 여는 JSP 공통 레이아웃 화면이 옛 형식 위키 화면뿐이 되어, 브라우저 도구는 jQuery·`wiki.js`가 필요할 때 로그인한 첫 화면(`/index`)을 쓴다. 41에서 첫 화면을 옮기면 다시 정한다.
- 활동포인트, 회원 정보의 다른 칸(이메일·전화)은 다루지 않았다.
