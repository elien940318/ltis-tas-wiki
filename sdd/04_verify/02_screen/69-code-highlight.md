# 69. 위키 보기 화면 코드 강조·diff 줄 색·복사 버튼 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-070 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/69-code-highlight.md` |
| 구현 | `03_build/02_screen/69-code-highlight.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright Chromium 1.49.1). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - 기본: B1·B2·B4
  - 새 항목: F47(`codehighlight`)
  - 영향: F19(`markdown`), `editorview`
- 서버·스키마를 바꾸지 않아 스키마 확인은 하지 않았다(배포 환경도 없음).
- DB는 사용자 개발 DB를 썼다(위키 719, 최대 번호 741, 임시 첨부 `we_file` 2).
  - `codehighlight`가 위키를 만들고 `markdown`이 첨부를 올린다. 끝난 뒤 시험 전 백업으로 되돌렸고 같은 수치다.
  - 데이터 폴더의 새 파일 3개(첨부와 썸네일)를 지웠다.
- 개발 중 PC의 Node로 `npx vitest run src/markdown`(8파일·55건 통과)과 `npx tsc --noEmit`(오류 없음)을 돌렸다. 판정은 아래 Docker B4다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`, 앱이 기동을 마친 뒤 단독 실행) | `Tests run: 170, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  22 passed (22)`, `Tests  154 passed (154)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` (컨테이너 안 Maven 빌드·화면 빌드 뒤 기동) | `Started TasWikiApplication in 19.057 seconds`(2026-12-09 11:29) |
| F47 | `bash sdd/99_toolchain/browser/run.sh codehighlight` | 아래 원문. `OK` 5, `FAIL` 0 |
| F19 | `browser/run.sh markdown` | `OK` 15, `FAIL` 0, `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| 영향 | `browser/run.sh editorview` | `OK` 11, `FAIL` 0, `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 1`(아래 참고) |

`codehighlight` 원문(기준을 고친 뒤 실행, 200·302 요청 줄은 뺐다)
```
     위키 743
OK   회원: 코드 블록 4개가 든 위키 만들기 (API) → 보기 화면
     {"javaKw":"public,return","javaType":"int","javaStr":"\"Wiki.bySpace\"","javaComment":"// 공간의 사용 중인 위키만","sqlKw":"SELECT,AS,FROM,WHERE","langs":"java,sql,diff","copies":4,"plainSpans":0,"plainText":"언어를 적지 않은 블록 <b>글자</b>\n","bold":false,"kwColor":"rgb(207, 34, 46)"}
OK   Java·SQL 강조, 언어 이름, 언어 없는 블록은 글자 그대로(복사 버튼만)
     {"add":"rgb(218, 251, 225)","del":"rgb(255, 235, 233)","hunk":"rgb(221, 244, 255)","ctx":"rgba(0, 0, 0, 0)"}
OK   diff: + 초록, - 빨강, @@ 파랑 배경, 그 밖은 배경 없음
     보안 컨텍스트 false, 버튼 "복사됨"
OK   복사 버튼: 누르면 "복사됨"(http 주소라 execCommand 경로)
     {"keyword":true,"diff":true,"css":true,"copy":false,"lang":false,"script":false}
OK   HTML 저장: 강조 span·diff 줄과 색 CSS가 남고, 복사 버튼·언어 이름은 없음

== GET 외 요청

합계 3, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 1
== 404 응답 user GET /resource/real/2/20261123/thumb/thumb_2026112332114799224778.png
```
- 위 원문은 CSS를 고치기 전(11:15 빌드)의 실행이다. 끝 줄바꿈을 빼도록 고친 뒤(11:29 빌드) 다시 돌린 결과도 `OK` 5, `FAIL` 0이다(언어 없는 블록 글자 끝의 `\n`만 빠진다).
- `codehighlight`·`editorview`의 콘솔 오류 1건은 대시보드의 프로필 사진 404다. 65에 적은 개발 데이터 문제이고, 사용자가 처리하지 않기로 했다.
- 실제 화면 캡처는 개발 중 진단용으로 scratchpad(`d3mock/d3-real.png`)에 두었다. 시안(`d3mock/d3-mock.png`)과 색·배치가 같다.
  - 첫 캡처에서 첫 줄 밀림과 diff 위 빈 줄을 찾아 고쳤다(구현 기록 "겪은 문제").

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-070-AC1 | 통과 | `codehighlight` 강조 단계(Java 키워드·타입·문자열·주석, SQL 키워드, 언어 없는 블록 span 0), 단위 테스트(별칭·언어 10종, 모르는 언어) |
| R-070-AC2 | 통과 | `codehighlight` diff 단계(배경색 3종, 그 밖 투명), 단위 테스트 |
| R-070-AC3 | 통과 | `codehighlight` 복사 단계(http에서 "복사됨"), 언어 이름 `java,sql,diff`, 복사 버튼 4개, `MarkdownView.test.tsx`(클립보드 글자) |
| R-070-AC4 | 통과 | 단위 테스트(`<script>`·`<img onerror>` 글자 → 요소 0), `codehighlight`(언어 없는 블록의 `<b>`가 글자) |
| R-070-AC5 | 통과 | `codehighlight` HTML 저장 단계, `exportHtml.test.ts` |
| 회귀 | 통과 | B4, `markdown`·`editorview` FAIL 0 |

## 남은 위험
- http 주소에서 복사는 `execCommand('copy')`를 쓴다. 브라우저가 이 방법을 없애면 "복사 실패"가 뜬다. 사내 운영 주소를 https로 두면 `navigator.clipboard`를 쓴다.
- 등록하지 않은 언어(예: `go`, `kotlin`)는 강조하지 않는다. 필요하면 `highlight.ts`에 등록하면 된다.

## 배포
- 배포 환경이 없어 배포하지 않음.
