# 70. 다크 모드(밝게·어둡게 보기 전환) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-071 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/70-dark-mode.md` |
| 검증 기록 | `04_verify/02_screen/70-dark-mode.md` |
| 작성일 | 2026-12-09 |
| 이후 변경 | `77-color-scheme-switch`(글자 버튼 "어둡게 보기"/"밝게 보기"를 아랫줄 맨 오른쪽 토글 스위치로, R-078) |

## 결과 요약
- 헤더 아랫줄 "로그아웃" 앞에 "어둡게 보기"/"밝게 보기" 버튼이 생겼다.
  - 처음에는 PC(운영체제) 설정을 따른다.
  - 고른 값은 그 브라우저에 저장된다(`localStorage` 키 `taswiki-color-scheme`). 서버·DB에는 저장하지 않는다.
- 어두운 모드에서 바뀌는 것
  - Mantine 화면 전체
  - 옛 화면 모양 헤더: 파란 2단은 그대로, 톤만 어둡게
  - 말풍선 메뉴, 본문(표·알림 블록·코드 강조·diff·복사 버튼)
- 어두운 모드에서도 밝게 두는 것
  - Mermaid 그림과 확대 창: 흰 바탕 상자에 넣는다.
  - 로그인·가입 화면, 인쇄(PDF), HTML 저장: 항상 밝다.
- 서버·DB·패키지는 바꾸지 않았다.

## 화면
- `App.tsx`
  - `MantineProvider`에 `localStorageColorSchemeManager({ key: 'taswiki-color-scheme' })`, `defaultColorScheme="auto"`
  - `isGuestPath`(`/login`·`/join`)면 `forceColorScheme="light"`
  - `PrintInLight`: `beforeprint`에서 `data-mantine-color-scheme`를 `light`로 바꾸고, `afterprint`에서 되돌린다. 저장한 선택은 그대로다.
- `layout/AppLayout.tsx`: `ColorSchemeToggle`(`useComputedColorScheme`로 지금 보이는 모드를 읽어 반대로 `setColorScheme`)
- `layout/legacy.css`: `[data-mantine-color-scheme='dark']` 선택자로 헤더 윗줄(`#1f4e6e`)·아랫줄(`#173f5a`)·메뉴 강조·검색창·말풍선 메뉴의 어두운 색을 정했다. 로그인 화면(`.tw-guest`)은 고치지 않았다(밝게 고정).
- `markdown/markdown.css`: 같은 선택자로 덮었다.
  - 표 테두리·머리글, 알림 블록 바탕과 제목 색(한 단계 밝은 색)
  - Mermaid 상자·확대 창 흰 바탕, 확대 버튼·오류·각주 색
  - 복사 버튼·언어 이름
  - 코드 강조(GitHub 어두운 테마 계열), diff 줄(반투명 초록·빨강·파랑 바탕)
- `markdown/DiagramZoom.tsx`: 확대 창 그림 영역에 `diagram-zoom-canvas` 클래스
- `postcss-preset-mantine`의 `light-dark()`는 쓰지 않았다. 헤더와 본문 모두 선택자 방식으로 통일했다.

## 테스트
- 화면 `layout/ColorScheme.test.tsx`(새, 3건): `App` 전체를 그린다.
  - 처음 밝게(테스트의 PC 설정), 버튼으로 어둡게·밝게, 저장, 다시 그려도 유지
  - 로그인 화면은 어둡게 저장해 두어도 밝게, `isGuestPath`
  - 인쇄 사건 동안 밝게, 끝나면 어둡게
- 브라우저 새 단계 `darkmode`(5단계), README

## 문서
- `runtime-architecture.md`(React 화면), 회귀 F48, B4 기준선, 대장 R-071
- 50(헤더)·69(코드 강조)의 02_plan·03_build 헤더에 `이후 변경`

## 겪은 문제
- 브라우저 단계의 로그인 화면 확인에서 처음 고른 입력란(`.tw-login input` 첫 요소)이 체크박스여서 배경이 투명으로 나왔다. "아이디" 입력란을 이름으로 찾도록 고쳤다. 화면 자체는 처음부터 밝았다(`data-mantine-color-scheme` `light`, 바탕 흰색).
