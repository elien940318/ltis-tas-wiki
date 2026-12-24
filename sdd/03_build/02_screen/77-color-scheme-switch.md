# 77. 다크 모드 토글 스위치 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-078 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/77-color-scheme-switch.md` |
| 검증 기록 | `04_verify/02_screen/77-color-scheme-switch.md` |
| 작성일 | 2026-12-09 |
| 이후 변경 | `101-ui-refresh-d`(스위치를 헤더 윗줄 아이콘 단추로, 제목 `title` → 툴팁, `.tw-scheme-slot` 없앰, R-101) |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `frontend/src/layout/AppLayout.tsx` | 아랫줄 메뉴에서 "어둡게 보기" 항목과 그 앞 "|"를 빼고, `nav` 뒤 `.tw-scheme-slot`에 `ColorSchemeToggle`. 토글은 `button role="switch"`, `aria-checked`(어둡게), `aria-label="어둡게 보기"`, `title`(바꿀 쪽 안내), 트랙 안 손잡이·해·달 SVG(`aria-hidden`) |
| `frontend/src/layout/legacy.css` | `.tw-sub .tw-wrap` 세로 가운데 정렬, `.tw-scheme-slot`(왼쪽 옅은 세로선, 간격 26·22px, 1000px 이하 12px), `.tw-scheme*`(트랙 52×24 반투명 어두운 바탕·흰 테두리, 흰 손잡이 24×20 이동 0.22초, 고른 쪽 아이콘 색, 초점·올림 표시, 움직임 줄이기). 어두운 헤더에서도 같은 규칙(반투명이라 따로 색을 두지 않음) |
| `frontend/src/layout/ColorScheme.test.tsx` | 버튼 대신 스위치로 찾고 `aria-checked`·`title`, 메뉴(`nav`) 밖 자리, 옛 버튼 없음 확인 |
| `sdd/99_toolchain/browser/csrf-check.js`·README | `darkmode`: 상태는 `.tw-scheme[aria-checked]`, 누르기는 `getByRole('switch', { name: '어둡게 보기' })` |
| `sdd/99_toolchain/testdata/recent.js` | 다크 모드 점검 문서의 안내 문구(앞으로 만드는 문서) |
| 기획 문서 | 대장, `runtime-architecture.md`(다크 모드) |
| 앞 작업 헤더 | 70의 02_plan·03_build `이후 변경`에 77 |

## 계획과 달라진 점
- 없음. 시안 비교는 비공개 미리보기 페이지(claude.ai 아티팩트)와 브라우저 스크린샷으로 했고 저장소에는 남기지 않았다.
