# 85. 왼쪽 위 로고 글자를 "지방세Wiki"로 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-088 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-14) |
| 상태 | 완료 (2026-12-14) |
| 선행 작업 | `50-legacy-look-header`(파란 2단 헤더와 로고 "TAS Wiki") |
| 작성일 | 2026-12-14 |
| 구현 기록 | `03_build/02_screen/85-logo-local-tax-wiki.md` |
| 검증 기록 | `04_verify/02_screen/85-logo-local-tax-wiki.md` |

## 사용자 요구 (2026-12-14)
- 운영 중인 서비스 화면(사진)과 리팩토링 화면을 비교한 뒤 "우선 좌측상단 TASWiki 를 현재 운영서비스처럼 "지방세Wiki"로 변경해줘".

## 범위
- 왼쪽 위 로고 글자 두 곳을 "지방세Wiki"로 바꾼다(운영 화면과 같은 표기, 띄어쓰기 없음).
  - 로그인 뒤 헤더: `frontend/src/layout/AppLayout.tsx`(링크 → `/dashboard`)
  - 로그인 전 헤더(로그인·가입 화면): `frontend/src/pages/GuestPages.tsx`의 `GuestLayout`
- 로고 링크를 이름으로 찾는 곳을 함께 고친다.
  - 화면 테스트 `AdminSystemPages.test.tsx`
  - 브라우저 시나리오 `sdd/99_toolchain/browser/csrf-check.js`의 `dashboard`("로고 → 대시보드")
- 로그인 전 헤더 로고는 브라우저 `join`이 보지 않아서 화면 테스트 `GuestPages.test.tsx`의 로그인 사례에 확인 한 줄을 넣는다(건수 그대로).
- 검증 중 발견: `dashboard`의 "더 보기 → 접기"가 제목에 "접기"가 든 위키의 별 단추 이름("… 접기 … 즐겨찾기 추가")과 부분 일치로 겹쳐 실패한다. 단추를 정확히 일치(`exact: true`)로 찾게 고친다.

## 제외 (요청이 왼쪽 위 로고라서 그대로 둠)
- 로그인 상자 왼쪽 안내 제목 `<h2>TAS Wiki</h2>`, 브라우저 탭 제목(`frontend/index.html`), 오류 화면 제목(`ErrorPageController`)
- 앱·저장소 이름(TAS Wiki, `TasWikiApplication`, `application.yml` 주석, README)
- `wikilist/api.sh`는 탭 제목과 로그인 화면의 "TAS Wiki"를 보는데, 둘 다 그대로라 고치지 않는다.

## 회귀 범위 (`10_test/regression_verification.md`)
- B4: 화면 테스트 전체(로고 링크 사례 갱신)와 자바(기준선대로 함께)
- B2: 앱 다시 빌드(화면 포함) 후 기동
- 브라우저 `dashboard`(로고 → 대시보드)와 `join`(로그인 전 화면)
- 제외: 서버·API·DB는 바꾸지 않는다.

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-088-AC1 | 로그인 뒤 헤더 왼쪽 위 로고가 "지방세Wiki"이고 누르면 대시보드로 간다 | 화면 테스트, 브라우저 `dashboard` |
| R-088-AC2 | 로그인·가입 화면 헤더의 로고도 "지방세Wiki"다 | 화면 테스트(`GuestPages.test.tsx`), 앱이 내려 주는 화면 묶음 |
| R-088-AC3 | B4 실패 0(자바 179·화면 165, 건수 그대로), `build_index.py --check` | B4, `--check` |

## 실행 체크리스트
- [x] 대장 등록
- [x] 로고 두 곳, 화면 테스트, 브라우저 시나리오 수정
- [x] B4·기동·브라우저 확인
- [x] 기록·커밋·푸시

## 현재 메모
- 새 파일·클래스가 없어 코드 목록은 바뀌지 않는다. 기능 지도·`runtime-architecture.md`에는 로고 글자가 없다.
- 50의 결과(로고 "TAS Wiki")가 바뀌므로 50의 02_plan·03_build 헤더 `이후 변경`에 85를 단다.
