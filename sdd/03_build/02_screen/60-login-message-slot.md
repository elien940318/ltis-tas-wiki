# 60. 로그인 화면 안내 자리 고정 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-058 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/60-login-message-slot.md` |
| 검증 기록 | `04_verify/02_screen/60-login-message-slot.md` |
| 작성일 | 2026-11-27 |
| 이후 변경 | `101-ui-refresh-d`(로그인 화면을 두 칸으로. 안내 자리 두 줄 고정은 그대로, `legacy.css` → `guest.css`, R-101) |

## 결과 요약
- 로그인 화면의 안내 자리는 늘 같은 자리(LOGIN 그림 아래, 두 줄 높이)에 있다. 안내가 나와도 체크박스·입력칸·버튼이 움직이지 않는다.
- 회색 상자는 로그인 폼 높이만큼 늘어난다. 버튼이 테두리를 넘지 않는다.

## 바뀐 파일
- `frontend/src/pages/GuestPages.tsx`
  - 실패 때만 그리던 Mantine `Alert`를 `<div className="tw-login-msg" role="alert">{error}</div>`로 바꿨다. 늘 그린다.
  - 아이디·비밀번호 입력이 바뀌면 입력 안내(`invalid`)를 지운다.
- `frontend/src/layout/legacy.css`
  - `.tw-box-top`: `display: flex; justify-content: space-between; align-items: flex-start`.
  - `.tw-login`: `position: absolute; right: 0; top: 0`에서 `flex: 0 0 350px`로 바꿔 흐름 안에 둔다.
  - `.tw-login-art`: 아래 여백 20px에서 8px로.
  - `.tw-login-msg`: `height: 36px; max-width: 256px; margin: 0 0 6px; overflow: hidden; color: #e03131; font-size: 12px; line-height: 18px`.
  - 좁은 화면(`max-width: 1000px`): `.tw-box-top { flex-direction: column; align-items: stretch }`, `.tw-login { flex: none; width: auto; … }`.

## 테스트·도구·문서
- 화면 테스트 `GuestPages.test.tsx` 1건
  - 안내가 없어도 `tw-login-msg` 자리가 비어 있다.
  - 빈 제출이면 같은 요소에 "아이디를 입력하세요."가 보인다.
  - 아이디를 입력하면 지운다.
  - 화면 테스트는 112건이다.
- 브라우저 도구 `run.sh loginlayout`(새, DB를 바꾸지 않음)
  - 창 1280·800에서 `/app/login`, `?error=disabled`, `?error=bad`를 연다.
  - 버튼 위치가 같고, 버튼 아래가 상자 아래보다 위이며, 안내가 자리 안에 다 들어가는지 본다.
- 문서
  - `runtime-architecture.md`(로그인 행), 회귀 F42, 브라우저 README.
  - B4 기준선(`04_verify/10_test/README.md`·`CLAUDE.md`).
  - 대장 R-058.
  - 앞 작업 41·50의 `이후 변경`.
