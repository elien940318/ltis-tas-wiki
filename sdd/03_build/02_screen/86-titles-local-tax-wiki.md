# 86. 탭·로그인 상자·오류 화면 제목도 운영 서비스에 맞춤 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-089 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/86-titles-local-tax-wiki.md` |
| 검증 기록 | `04_verify/02_screen/86-titles-local-tax-wiki.md` |
| 작성일 | 2026-12-14 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `frontend/index.html` | `<title>` "TAS Wiki" → "Wiki - LTIS"(모든 React 화면의 탭 제목, 운영 화면과 같음) |
| `frontend/src/pages/GuestPages.tsx` | 로그인 상자 왼쪽 안내 제목 `<h2>` "TAS Wiki" → "지방세Wiki" |
| `src/main/java/.../web/error/ErrorPageController.java` | 오류 화면 HTML `<title>` "{오류} - TAS Wiki" → "{오류} - 지방세Wiki"(제목 글자는 전처럼 `HtmlUtils.htmlEscape`) |
| `frontend/src/pages/GuestPages.test.tsx` | 로그인 사례에 안내 제목(`heading` 2단계 "지방세Wiki") 확인 한 줄(건수 그대로) |
| `src/test/.../ErrorPageControllerTest.java` | 404 HTML 사례에 탭 제목 확인 한 줄(건수 그대로) |
| `sdd/99_toolchain/wikilist/api.sh` (F21) | 대시보드·로그인 HTML의 탭 제목 기대값을 `<title>Wiki - LTIS</title>`로 |
| 29·48·50 기록 | 02_plan·03_build 헤더 `이후 변경`에 86 |

- API·DB, 앱·저장소 이름은 바꾸지 않았다. 새 파일·클래스가 없어 코드 목록·기능 지도는 그대로다.
