# 85. 왼쪽 위 로고 글자를 "지방세Wiki"로 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-088 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/85-logo-local-tax-wiki.md` |
| 검증 기록 | `04_verify/02_screen/85-logo-local-tax-wiki.md` |
| 작성일 | 2026-12-14 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `frontend/src/layout/AppLayout.tsx` | 로그인 뒤 헤더 로고 링크(`/dashboard`) 글자 "TAS Wiki" → "지방세Wiki" |
| `frontend/src/pages/GuestPages.tsx` | 로그인 전 헤더(`GuestLayout`) 로고 링크(`/`) 글자 "TAS Wiki" → "지방세Wiki". 로그인 상자 안내 제목 `<h2>TAS Wiki</h2>`는 그대로 |
| `frontend/src/pages/AdminSystemPages.test.tsx` | 헤더 사례가 로고 링크를 이름 "지방세Wiki"로 찾음(주소 `/dashboard` 확인은 그대로) |
| `frontend/src/pages/GuestPages.test.tsx` | 로그인 사례에 로그인 전 헤더 로고 링크 "지방세Wiki"(주소 `/`) 확인 한 줄(건수 그대로) |
| `sdd/99_toolchain/browser/csrf-check.js` | `dashboard` 단계 "로고 → 대시보드"가 링크 이름 "지방세Wiki"를 누름. "더 보기 → 접기"의 두 단추를 정확히 일치(`exact: true`)로 찾음(제목에 "접기"가 든 위키의 별 단추 이름과 겹쳐 실패하던 것, 검증 중 발견) |
| 50 기록 | 02_plan·03_build 헤더 `이후 변경`에 85 |

- 로고 모양(글꼴·색·크기, `legacy.css`의 `.tw-logo`)은 바꾸지 않았다.
- 서버·API·DB, 탭 제목(`index.html`), 오류 화면 제목, 앱 이름은 바꾸지 않았다(계획의 제외).
- 새 파일·클래스가 없어 코드 목록(`code-index.md`)·기능 지도는 그대로다.
