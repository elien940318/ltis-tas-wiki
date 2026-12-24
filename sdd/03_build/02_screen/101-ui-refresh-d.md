# 101. 화면 전체 UI 개선(D안: 2단 탭형 헤더 + 플랫) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-101 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `50`, `60`, `70`, `77`, `87`, `100` |
| 계획 | `02_plan/02_screen/101-ui-refresh-d.md` |
| 검증 | `04_verify/02_screen/101-ui-refresh-d.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- 모든 React 화면을 D안 모양으로 바꿨다. 서버·API·DB·보안 설정은 그대로다.
- 헤더는 2단을 유지한다. 윗줄은 로고·검색창(`/` 키)·마크다운 활용·밝게/어둡게·사용자 메뉴, 아랫줄은 주 메뉴 밑줄 탭과 관리자다. 로그아웃은 사용자 메뉴 안으로 옮겼다.
- 화면 머리(`PageHeader`)·머리 띠 상자(`Panel`)·왼쪽 메뉴(`SideNavLayout`)·폼 구획(`FormSection`·`SaveBar`)과 공간 머리·탭(`SpaceHeader`)을 공통으로 쓴다.
- 위키 보기는 주 동작(공감·즐겨찾기·수정)만 버튼으로 둔다. 나머지 동작은 ⋯ 메뉴에 지금과 같은 이름으로 넣었다. 위키 편집은 위에 붙는 동작 막대를 두고 `Ctrl+S`로 저장하며, 도구 막대는 아이콘으로 바꿨다.
- 로그인·가입은 두 칸 화면으로 바꿨다. 왼쪽은 파란 소개·통계 판, 오른쪽은 폼이다. 옛 `legacy.css`와 옛 그림 4개는 지웠다.
- 새 기능 후보(사용자 결정으로 뺌)는 넣지 않았다: 공간 목록 찾기·정렬, 키워드 찾기·정렬, 리비전 나란히 보기, 검색 태그 탭, 회원 한꺼번에 승인, 시험 계정 접기.

## 바꾼 파일
| 파일 | 내용 |
|---|---|
| `frontend/package.json`·`package-lock.json` | `@tabler/icons-react` `3.56.0`(2026-12-07 공개, 정확한 버전) |
| `frontend/src/theme.ts` (새 파일) | Mantine 테마. 주 색 `brand`(`#157eb7`이 6번), 모서리 6px, 글꼴 Pretendard → 맑은 고딕, 어두운 색 `dark` 10단계(GitHub 계열), 컴포넌트 기본값(Card·Paper 그림자 없음, Table 올림 강조·좁은 간격, Menu·Tooltip 등) |
| `frontend/src/icons.ts` (새 파일) | 아이콘 57개를 아이콘별 경로(`@tabler/icons-react/icons/IconX`)에서 가져와 다시 내보낸다. 묶음 import는 아이콘 6천여 개를 읽어 화면 테스트의 import 시간이 크게 늘었다. 화면은 여기서만 가져온다 |
| `frontend/src/App.tsx` | `MantineProvider`에 `theme` |
| `frontend/src/layout/app.css` (새 파일) | 색 변수(`--tw-sub`·`--tw-bd`·`--tw-row` 등, 어둡게 보기에서 값만 바꿈). 헤더 `.tw-hd*`·`.tw-tabs`, 화면 머리 `.tw-ph*`, 상자 `.tw-panel*`, 왼쪽 메뉴 `.tw-side*`, 폼 구획 `.tw-fsec`, 저장·동작 막대 `.tw-savebar`·`.tw-actionbar`, 공간 탭 `.tw-ultabs`, 위키 메타·목차 `.tw-meta`·`.tw-toc`, 편집 도구 막대 `.tw-toolbar`. 860px 이하 한 칸 |
| `frontend/src/layout/guest.css` (새 파일) | 로그인·가입 두 칸(`.tw-guest-brand` 화면 높이 고정, `.tw-guest-main`), 로그인 폼(`.tw-box-top`·`.tw-login-msg` 두 줄 높이·`.tw-login-btn`), 개발용 시험 계정 표 |
| `frontend/src/layout/legacy.css`, `frontend/src/assets/legacy/*` (지움) | 옛 JSP 모양 CSS와 그림 4개(`dot.gif`·`ico-bullet.png`·`img-count.jpg`·`img-top.gif`) |
| `frontend/src/layout/AppLayout.tsx` | 헤더를 새로 그림. `HeaderSearch`(`role="search"` "위키 검색", 입력 "검색어 입력", `/` 키), 마크다운 활용 아이콘 단추(툴팁, `aria-expanded`), `ColorSchemeToggle`(`role="switch"` "어둡게 보기", 해·달, 툴팁), `UserMenu`(단추 "<닉네임> 님 메뉴", `data-testid="me-nick"`, 내 정보·내 위키·관리자·로그아웃). 아랫줄 `nav "주 메뉴"`(밑줄 탭, 하위 메뉴 주소면 부모 탭에 밑줄)·`nav "사용자 메뉴"`(관리자). 본문 폭 1192px |
| `frontend/src/components/PageHeader.tsx`·`Panel.tsx`·`SideNavLayout.tsx`·`FormSection.tsx` (새 파일) | 화면 머리(경로·제목 h2·설명·동작), 머리 띠 상자(`section`, 이름은 제목), 왼쪽 메뉴(`NavLink`, 지금 화면 굵게·파란 막대, 묶음 이름), 폼 구획(`section`, 이름은 제목)·`SaveBar` |
| `frontend/src/pages/DashboardPage.tsx`, `components/SemuMenuTree.tsx` | 상자를 `Panel`로. 목록 상자 `SectionPanel`의 "더 보기"·"접기"를 머리 띠 오른쪽으로, 전체 위키 수는 제목 옆 |
| `frontend/src/pages/WikiViewPage.tsx` | 경로(공간 › 위키)·제목·아이콘 메타 줄·태그, 오른쪽 공감·즐겨찾기·수정 + ⋯(`aria-label "문서 동작 더 보기"`, 항목은 하위 글 쓰기·리비전 기록 / 인쇄·PDF·HTML 저장·전체 화면 / 관심인맥 추가·신고 / 이동·삭제). 목차는 따라오는 상자(`.tw-toc`). 머리 주석을 파일 맨 위로(코드 목록이 첫 60줄에서 읽는다) |
| `frontend/src/pages/WikiEditPage.tsx` | 위에 붙는 동작 막대(제목·공간·임시 저장 표시·취소·저장·`Ctrl+S`). 아래쪽 취소·저장 줄은 없앰. `useHotkeys('mod+S', [], true)`로 입력란·편집기 안에서도 저장. 템플릿·전체 화면 단추 아이콘 |
| `frontend/src/markdown/MarkdownEditor.tsx` | 도구 막대를 아이콘 단추(`ActionIcon` + 툴팁)와 묶음 사이 세로선으로. 이름(`aria-label`)은 그대로 |
| `frontend/src/pages/SpaceMainPage.tsx` | `SpaceHeader`: 로고·이름·즐겨찾기·설명·오른쪽 주 동작, 아래 `nav "공간 메뉴"` 탭(위키·게시판·공간 정보 / 관리 권한이면 가입 관리·공간 설정). 공간 메인의 동작 단추 줄은 탭과 "새 위키"로. 위키 목록은 `Panel` |
| `frontend/src/pages/BoardPages.tsx`, `SpaceMembersPage.tsx` | 머리를 `SpaceHeader`로(게시판은 글쓰기 단추를 오른쪽에. 공간을 못 읽으면 옛 머리) |
| `frontend/src/pages/SpaceFormPage.tsx` | 한 상자 안에 구획(기본 정보·볼 수 있는 사람·고칠 수 있는 사람·로고), 아래 `SaveBar`. 설정은 공간 머리·탭 아래. 공개 범위 라디오는 제목 대신 `aria-label` |
| `frontend/src/pages/MyInfoPages.tsx`, `MyWikisPage.tsx`, `FavoritesPage.tsx` | `MyInfoLayout`(내보냄)을 왼쪽 메뉴 "내 정보 메뉴"로, 내 위키·즐겨찾기도 그 안에. 프로필은 한 상자 안의 구획(사진·회원 정보)과 빨간 테두리의 회원 탈퇴 상자 |
| `frontend/src/pages/AdminPages.tsx` | `AdminLayout`을 묶음별 왼쪽 메뉴(개요·콘텐츠·회원·시스템)로, 화면 머리는 지금 메뉴 이름(경로 "관리자"). `Section`을 `Panel` 모양으로 |
| `frontend/src/pages/SpacesPage.tsx`·`SearchPage.tsx`·`TagsPage.tsx`·`TemplatesPage.tsx`·`TemplateNewPage.tsx`·`WikiRevisionsPage.tsx` | 제목을 `PageHeader`로(동작 단추·설명·경로는 머리 안). 템플릿 보기의 단추 순서는 목록·삭제·수정(주 동작 끝) |
| `frontend/src/pages/GuestPages.tsx` | `GuestLayout` 두 칸. 왼쪽 판(`header`, 로고 h1 "지방세Wiki", 소개 h2, 통계 방문·개설된 Wiki·총태그), 오른쪽 로그인(h2 "로그인", 입력은 보이는 라벨, 안내 자리, 아이디 저장·자동 로그인, 로그인, 아이디 찾기·가입 링크, 시험 계정 표)·가입 폼. 베스트·최신 Wiki 빈 자리는 없앰 |
| `frontend/src/pages/NotFoundPage.tsx` | 가운데 404·안내·"대시보드로 가기" 단추 |
| `frontend/src/pages/WikiPages.test.tsx` | ⋯ 메뉴를 열고 `menuitem`(신고·삭제·이동·HTML 저장·하위 글 쓰기·리비전 기록)으로 찾음 |
| `frontend/src/layout/ColorScheme.test.tsx`·`MarkdownGuide.test.tsx` | 스위치 자리 `.tw-hd-top`(`title` 확인 뺌), 마크다운 활용 단추 순서(검색 → 마크다운 활용 → 사용자 메뉴, `banner` 안) |
| `frontend/src/pages/GuestPages.test.tsx` | 서비스 이름은 로고 h1, h2 "로그인" |
| `sdd/99_toolchain/browser/csrf-check.js` | `wikiMenu`(⋯ 메뉴 열고 항목)·`clickLogout`(사용자 메뉴 → 로그아웃) 도움 함수, `darkmode`의 헤더 선택자 `.tw-hd`와 새 어두운 색 값(바탕 `rgb(13, 17, 23)`, 헤더·표 머리·복사 단추 `rgb(21, 27, 35)`, 밝은 헤더 `rgb(246, 248, 250)`). `system`은 공간 목록의 "공간 만들기" 단추·"개설한 공간" 탭을 세기 전에 잠깐(5초) 기다린다(전에는 바로 세서 화면이 늦게 그려지면 0으로 셌다) |
| `sdd/99_toolchain/mockup/` (새 폴더) | 시안 생성기(`pages-d.mjs`, CSS·조각·아이콘 경로, 미리보기 서버 `serve.mjs`, README). `out/`은 git 제외 |
| `sdd/01_planning/03_architecture/runtime-architecture.md`·`code-map.md`·`code-index.md` | 헤더·로그인·다크 모드 설명, 다크 모드 파일, 새 화면 파일 6개 |

## 메모
- 접근 이름은 되도록 그대로 두었다. 바뀐 것은 다음과 같다. 로그아웃은 단추에서 사용자 메뉴의 `menuitem`이 됐다. 위키 보기의 부가 동작 9개도 `menuitem`이 됐다(하위 글 쓰기·리비전 기록은 링크 주소 그대로). 로그인 서비스 이름은 h2에서 로고 h1로 옮겼다. 공간 메인의 "공간 정보"·"게시판"·"공간 설정"·"가입 관리"는 탭 링크이고 이름은 같다.
- 화면 테스트는 이 PC(Windows, 다른 일과 함께)에서 시간 초과(5초)가 자주 났다. 바꾸기 전 판(HEAD 임시 작업 트리)에서도 같은 테스트가 시간 초과였다. 같은 두 파일을 차례로 돌리면 HEAD 62초, 이번 판 51초였다. 판정은 Docker B4로 한다. Docker에서 화면 테스트만 돌려 비교하면 HEAD 79·84초, 이번 판 86·98초(24개 파일 모두 통과, 한 번은 2건 시간 초과)였다. 가장 느린 `WikiPages.test.tsx`가 26초에서 30초로 늘었다(⋯ 메뉴를 한 번 더 연다). 4초에 가까운 테스트는 HEAD에도 있었다.
- R-052(옛 화면 모양)를 이 작업이 바꿨다. 50·60·77·87 기록에 `이후 변경`을 달았다.
