# 87. 헤더 "마크다운 활용"과 오른쪽 안내 창 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-090 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/87-markdown-guide.md` |
| 검증 기록 | `04_verify/02_screen/87-markdown-guide.md` |
| 작성일 | 2026-12-14 |
| 이후 변경 | `101-ui-refresh-d`("마크다운 활용"을 헤더 윗줄 아이콘 단추로, 로그아웃은 사용자 메뉴 안, R-101) |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `frontend/src/components/MarkdownGuide.tsx` (새 파일) | 오른쪽 고정 보조 영역(`Paper component="aside"`, id `markdown-guide`, 이름 "마크다운 활용 안내", 폭 `min(400px, 100vw)`, z-index 300). 모달이 아님(오버레이·포커스 가둠·스크롤 잠금 없음). 닫기 단추("마크다운 활용 안내 닫기")와 창 안의 Esc로 닫음. 위쪽 "기본 문법"·"이 위키 전용" 단추는 해당 절로 스크롤. 표 두 칸(입력·결과)으로 제목 h1~h6, 글자 꾸미기 7개, 목록·링크·인용·코드·표·가로줄·이스케이프 11개, 이 위키 전용 4개(알림·Mermaid·접기·각주)와 알림 5종·첨부·코드 강조 언어 10개 안내. 예시는 JSX 글자, 결과는 같은 뜻의 React 요소 |
| `frontend/src/layout/AppLayout.tsx` | 아랫줄 로그아웃 왼쪽에 단추 "마크다운 활용"(`aria-expanded`, `aria-controls`)과 세로선, 누르면 열고 다시 누르면 닫음. 헤더 뒤에 `MarkdownGuide` |
| `frontend/src/layout/MarkdownGuide.test.tsx` (새 파일) | 화면 테스트 2건: ① 단추 위치(로그아웃 바로 왼쪽)·열고 닫기·`aria-expanded`/`aria-controls`·모달 아님·h1~h6·기본 문법·이 위키 전용(알림 5종 포함) ② 연 채로 검색창에 입력, 창 밖 Esc는 무시, 창 안 Esc·닫기 단추로 닫힘 |
| 기획 문서 | `runtime-architecture.md`("마크다운 활용 안내" 항목, 최종 갱신), 기능 지도 `code-map.md`(공통 행), 코드 목록 `code-index.md`(새 화면 파일) |
| 50 기록 | 02_plan·03_build 헤더 `이후 변경`에 87 |

- Mantine `Drawer`는 모달(`aria-modal`, 포커스 가둠)이라 쓰지 않았다(계획 메모).
- 창 밖의 Esc를 무시하는 것은 편집 화면의 전체 화면 등 다른 Esc 동작과 겹치지 않게 하려는 것이다.
- 서버·API·DB는 바꾸지 않았다.
