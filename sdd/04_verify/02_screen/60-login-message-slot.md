# 60. 로그인 화면 안내 자리 고정 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-058 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/60-login-message-slot.md` |
| 구현 | `03_build/02_screen/60-login-message-slot.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright 1.49.1 Chromium). **배포하지 않음** |
| 날짜 | 2026-11-27 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다: B1·B2·B4, F42, F27(`join`), F35(옛 배치). 서버·스키마 변경은 없다.
- DB는 다음 순서로 썼다.
  - `loginlayout`은 로그인하지 않아 개발 DB 그대로 돌렸다.
  - `join`은 백업(`backup60pre.sql`) 뒤 시드(`seed53.sql`)에서 돌렸다.
  - 끝나고 백업으로 되돌렸다(위키 719).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면) | `Tests run: 154, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  18 passed (18)`, `Tests  112 passed (112)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` | 기동·헬스 `healthy` |
| F42 | `bash sdd/99_toolchain/browser/run.sh loginlayout` | 아래 원문. `OK` 2, `FAIL` 0, `콘솔·페이지 오류 0` |
| F27 | `browser/run.sh join` (시드) | `OK` 8, `FAIL` 0, `합계 7, 403 또는 토큰 없음 0`(승인 대기 안내·틀린 비밀번호 안내 포함) |

`loginlayout` 원문(문구 고친 뒤 첫 실행의 판정 줄은 같음)
```
     없음 버튼 위 401·아래 441/상자 아래 472, 안내 높이 36 넘침 없음 true
     승인 대기 버튼 위 401·아래 441/상자 아래 472, 안내 높이 36 넘침 없음 true "관리자 승인을 기다리는 계정입니다. 승인된 뒤 로그인할 수 있습니다."
     틀림 버튼 위 401·아래 441/상자 아래 472, 안내 높이 36 넘침 없음 true
OK   창 1280: 안내 유무와 관계없이 로그인 버튼 자리가 같고 상자 안
     없음 버튼 위 482·아래 522/상자 아래 543, 안내 높이 36 넘침 없음 true
     승인 대기 버튼 위 482·아래 522/상자 아래 543, 안내 높이 36 넘침 없음 true "관리자 승인을 기다리는 계정입니다. 승인된 뒤 로그인할 수 있습니다."
     틀림 버튼 위 482·아래 522/상자 아래 543, 안내 높이 36 넘침 없음 true
OK   창 800: 안내 유무와 관계없이 로그인 버튼 자리가 같고 상자 안
합계 0, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 0
```

- 진단 스크린샷(scratchpad `shots/login60-*.png`)
  - 승인 대기 안내가 LOGIN 그림 아래에 빨간 두 줄로 보이고, 체크박스·입력칸·버튼은 안내가 없을 때와 같은 자리다.
  - 처음에는 문구가 상자 오른쪽 끝까지 붙어서, 입력칸 너비로 줄인 뒤 다시 찍었다.

## 남은 위험
- 안내가 두 줄을 넘으면 잘린다(`overflow: hidden`). 지금 문구는 가장 긴 것(승인 대기)이 두 줄이다. 문구를 늘리면 자리 높이도 함께 늘린다.
- 배포하지 않았다.
