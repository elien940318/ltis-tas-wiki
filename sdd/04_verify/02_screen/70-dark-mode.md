# 70. 다크 모드(밝게·어둡게 보기 전환) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-071 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/70-dark-mode.md` |
| 구현 | `03_build/02_screen/70-dark-mode.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright Chromium 1.49.1). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - 기본: B1·B2·B4
  - 새 항목: F48(`darkmode`)
  - 영향: `loginlayout`, `codehighlight`, F19(`markdown`)
- 서버·스키마를 바꾸지 않아 스키마 확인은 하지 않았다(배포 환경도 없음).
- DB는 사용자 개발 DB를 썼다(위키 719, 최대 번호 741, 임시 첨부 `we_file` 2).
  - `darkmode`·`codehighlight`가 위키를 만들고 `markdown`이 첨부를 올린다. 끝난 뒤 시험 전 백업으로 되돌렸고 같은 수치다.
  - 데이터 폴더의 새 파일 3개(첨부와 썸네일)를 지웠다.
- 개발 중 PC의 Node로 `npx vitest run`(23파일·157건 통과)과 `npx tsc --noEmit`(오류 없음)을 돌렸다. 판정은 아래 Docker B4다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`, 앱이 기동을 마친 뒤 단독 실행) | `Tests run: 170, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  157 passed (157)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` (컨테이너 안 Maven 빌드·화면 빌드 뒤 기동) | `Started TasWikiApplication in 19.157 seconds`(2026-12-09 11:52) |
| F48 | `bash sdd/99_toolchain/browser/run.sh darkmode` | 아래 원문. `OK` 5, `FAIL` 0, `합계 3, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 2`(아래 참고) |
| 영향 | `browser/run.sh loginlayout` | `OK` 2, `FAIL` 0, `합계 0, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| 영향 | `browser/run.sh codehighlight` | `OK` 5, `FAIL` 0, `합계 3, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 1`(아래 참고) |
| F19 | `browser/run.sh markdown` | `OK` 15, `FAIL` 0, `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |

`darkmode` 원문(로그인 단계의 선택자를 고친 뒤 실행, 200·302 요청 줄은 뺐다)
```
     {"attr":"dark","body":"rgb(36, 36, 36)","header":"rgb(31, 78, 110)","sub":"rgb(23, 63, 90)"}
OK   PC 설정이 어두우면 처음부터 어둡게: 바탕·헤더 색, 버튼 "밝게 보기"
     {"saved":"light","attr":"light","body":"rgb(255, 255, 255)","header":"rgb(71, 164, 215)"}
OK   버튼으로 밝게 → 새로 열어도 밝게(PC 설정보다 고른 값), 다시 어둡게
     위키 743 {"th":"rgb(46, 46, 46)","kw":"rgb(255, 123, 114)","add":"rgb(175, 245, 180)","copy":"rgb(46, 46, 46)","mermaid":"rgb(255, 255, 255)"}
OK   위키 보기(어둡게): 표 머리글·코드 강조·diff 어두운 색, Mermaid는 흰 바탕
     {"during":["light","rgb(255, 255, 255)"],"after":"dark","lightCss":true,"darkCss":false}
OK   인쇄 중에는 밝게, 끝나면 어둡게. HTML 저장은 밝은 색
     {"attr":"light","guest":"rgb(255, 255, 255)","input":"rgb(255, 255, 255)"}
OK   로그인 화면: 어둡게 저장해 두어도 밝게

== GET 외 요청

합계 3, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 2
== 404 응답 user GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png, user GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png
```
- 첫 실행은 로그인 단계만 FAIL이었다. 시험이 고른 첫 입력란이 체크박스(배경 투명)여서다. 화면은 `attr` `light`, 바탕 흰색으로 맞았다. 선택자를 고친 뒤 위 결과다.
- `darkmode`·`codehighlight`의 콘솔 오류는 대시보드의 프로필 사진 404다. 65에 적은 개발 데이터 문제이고, 사용자가 처리하지 않기로 했다.
- 화면 캡처(진단용, scratchpad `d3mock/dark-dashboard.png`·`dark-wiki.png`): 어두운 헤더·대시보드, 위키 보기의 표·코드 강조·diff·흰 바탕 다이어그램을 눈으로 확인했다.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-071-AC1 | 통과 | `darkmode` 1·2단계(PC 설정 어둡게 → 처음 어둡게, 밝게 고르면 새로 열어도 밝게), `ColorScheme.test.tsx` |
| R-071-AC2 | 통과 | `darkmode` 1·3단계(바탕·헤더·표·코드 강조·diff·복사 버튼 어두운 색, Mermaid 흰 바탕), 화면 캡처 |
| R-071-AC3 | 통과 | `darkmode` 5단계, `ColorScheme.test.tsx` |
| R-071-AC4 | 통과 | `darkmode` 4단계(인쇄 사건 동안 밝게, 끝나면 어둡게, HTML 저장 파일은 밝은 색만), `ColorScheme.test.tsx` |
| 회귀 | 통과 | B4, `loginlayout`·`codehighlight`·`markdown` FAIL 0 |

## 남은 위험
- 인쇄는 브라우저의 `beforeprint`·`afterprint` 사건으로 확인했다. 실제 인쇄 창(PDF 저장)은 브라우저 시험으로 열 수 없다.
- 페이지마다 눈으로 본 것은 대시보드와 위키 보기뿐이다. 다른 화면은 Mantine 컴포넌트만 쓰고(고정 색 없음, 조사) 자동으로 어두워진다.

## 배포
- 배포 환경이 없어 배포하지 않음.
