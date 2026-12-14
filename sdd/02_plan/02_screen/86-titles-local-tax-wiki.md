# 86. 탭·로그인 상자·오류 화면 제목도 운영 서비스에 맞춤 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-089 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-14) |
| 상태 | 완료 (2026-12-14) |
| 선행 작업 | `85-logo-local-tax-wiki`(로고 "지방세Wiki", 이 셋은 제외로 남김), `48-remove-jsp`(오류 화면 `ErrorPageController`) |
| 작성일 | 2026-12-14 |
| 구현 기록 | `03_build/02_screen/86-titles-local-tax-wiki.md` |
| 검증 기록 | `04_verify/02_screen/86-titles-local-tax-wiki.md` |

## 사용자 요구 (2026-12-14)
- 85 뒤 "로그인 상자 제목, 브라우저 탭 제목(운영은 "Wiki - LTIS"), 오류 화면 제목은 그대로 두었다"는 안내에 "그것도 동일하게 맞추자".

## 범위
| 대상 | 전 | 후 | 파일 |
|---|---|---|---|
| 브라우저 탭 제목(React 화면 전체, 화면마다 바꾸지 않음) | `TAS Wiki` | `Wiki - LTIS`(운영 화면 사진과 같음) | `frontend/index.html` |
| 로그인 상자 왼쪽 안내 제목 | `TAS Wiki` | `지방세Wiki` | `frontend/src/pages/GuestPages.tsx` |
| 오류 화면 탭 제목 | `{오류} - TAS Wiki` | `{오류} - 지방세Wiki` | `ErrorPageController.html` |

- 운영 서비스의 로그인·오류 화면은 볼 수 없어서(사진은 대시보드뿐) 로고(85)와 같은 "지방세Wiki"로 한다(사용자에게 알림).
- 확인: 화면 테스트 `GuestPages.test.tsx`(안내 제목), 단위 테스트 `ErrorPageControllerTest`(404 탭 제목), F21 `wikilist/api.sh`(대시보드·로그인 HTML의 탭 제목)의 기대값을 새 값으로.

## 제외
- 앱·저장소 이름(TAS Wiki, `TasWikiApplication`, `application.yml` 주석, README), 개발 현황판(`99_toolchain/dashboard`), 시험 데이터.

## 회귀 범위 (`10_test/regression_verification.md`)
- B4(자바·화면 전체), B2(화면 포함 다시 빌드·기동), F21 `wikilist/api.sh`(탭 제목), 오류 화면은 curl로 없는 주소의 HTML 제목.
- 제외: API·DB는 바꾸지 않는다.

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-089-AC1 | React 화면의 탭 제목이 "Wiki - LTIS"다 | F21, curl |
| R-089-AC2 | 로그인 상자 안내 제목이 "지방세Wiki"다 | 화면 테스트 |
| R-089-AC3 | 오류 화면 탭 제목이 "{오류} - 지방세Wiki"다 | `ErrorPageControllerTest`, curl |
| R-089-AC4 | B4 실패 0(자바 179·화면 165, 건수 그대로), `build_index.py --check` | B4, `--check` |

## 실행 체크리스트
- [x] 대장 등록
- [x] 세 곳 수정, 테스트·F21 기대값
- [x] B4·기동·F21·curl
- [x] 기록·커밋·푸시

## 현재 메모
- 85의 결과(로고)는 그대로라 85에 `이후 변경`은 달지 않는다(85가 제외로 남긴 것을 이번에 바꿈).
- 앞 작업 `이후 변경`: 29(React `index.html` 탭 제목), 48(오류 화면), 50(로그인 상자 안내 제목). 각 02_plan·03_build 헤더.
