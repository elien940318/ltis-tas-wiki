# 64. 페르소나 검토의 화면 개선(임시 저장·접기 버튼·태그 자동완성·이미지 크게 보기) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-062, R-063, R-064, R-065 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/64-persona-screen-fixes.md` |
| 구현 | `03_build/02_screen/64-persona-screen-fixes.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright Chromium 1.49.1, `persona64`는 창 1400×900). **배포하지 않음** |
| 날짜 | 2026-12-08 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - 기본: B1·B2·B4
  - 새 항목: F43(`persona64`)
  - 기존 항목: F40·F41(`editorview`), F19(`markdown`)
  - 서버·스키마 변경은 없다.
- DB는 사용자 개발 DB(시험 데이터 54·55, 위키 719)를 썼다.
  - `persona64`·`markdown` 전에 백업(`backup64pre.sql`)하고, 끝날 때마다 되돌렸다. 그 단계가 올린 첨부 파일(데이터 폴더의 새 파일)도 지웠다.
  - 끝난 뒤 위키 719개, 최대 번호 741이다.
  - `editorview`는 저장하지 않는다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`, 앱이 기동을 마친 뒤 단독 실행) | `Tests run: 154, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  20 passed (20)`, `Tests  136 passed (136)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose --profile app up -d` | `Started TasWikiApplication`(14:38), 헬스 체크 healthy |
| F43 | `bash sdd/99_toolchain/browser/run.sh persona64` | 아래 원문. `OK` 8, `FAIL` 0, `합계 9, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| F40·F41 | `browser/run.sh editorview` | `OK` 11, `FAIL` 0, `합계 6, 403 또는 토큰 없음 0`. 첫 실행은 `콘솔·페이지 오류 1`이었고 내용을 남기지 못했다. 다시 돌린 실행은 `콘솔·페이지 오류 0` |
| F19 | `browser/run.sh markdown` | `OK` 15, `FAIL` 0, `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |

`persona64` 원문
```
OK   회원 로그인 → 새 위키
     제안 2개, 첫 제안 "API 106건"
OK   태그 자동완성(R-064): 글자를 치면 기존 태그가 문서 수와 함께 제안되고, 고르면 들어감
OK   접기 버튼(R-063): 선택한 줄을 <details>로 감싸고 "제목"을 선택 → 고쳐 쓰면 미리보기에 접기 블록
OK   큰 이미지 첨부(1400px 캡처)
     되살린 제목 "r064 브라우저 문서", 태그 칸 "API"
OK   임시 저장(R-062): 저장하지 않고 다른 화면으로 갔다 다시 열면 안내 → 불러오기로 되살림
     위키 742
OK   저장 → 첨부가 붙고, 다시 새 위키를 열면 안내가 없음(임시 저장본 지움)
     본문 980px(원본 1400px), 커서 zoom-in, 창 처음 원본의 97%·1352px, 원본 원본의 100%·1400px
OK   이미지 크게 보기(R-065): 본문 이미지를 누르면 창에 맞춘 크기 → 원본 100% → Esc
OK   보기 화면: 접기 블록이 접힌 채 보이고, 누르면 펼쳐짐

합계 9, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 0
```
- "저장 → 첨부가 붙고"가 OK다. 이는 임시 저장본이 올린 첨부의 저장 이름까지 되살려 저장 요청의 `uploads`로 보냈다는 뜻이다(R-062).

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-062-AC1 | 통과 | `persona64` 임시 저장 단계, 화면 테스트 "쓰다가 나간 뒤 다시 열면 안내, 불러오기" |
| R-062-AC2 | 통과 | `persona64` 저장 뒤 다시 열기, 화면 테스트(저장하면 지움·버리기·새 글 취소) |
| R-062-AC3 | 통과 | `wikiDraft.test.ts`(다른 회원 키, 14일 만료, 전체 지우기). 로그아웃 버튼이 전체 지우기를 부르는 것은 코드로 확인(`AppLayout.tsx`) |
| R-062-AC4 | 통과 | 화면 테스트 "리비전 2 → 3" 경고 |
| R-063-AC1 | 통과 | `markdownCommands.test.ts`, `persona64` 접기 단계·보기 화면 접기 단계 |
| R-064-AC1 | 통과 | `persona64` 태그 단계("API 106건"), 화면 테스트(체납 4건 고르기) |
| R-064-AC2 | 통과 | 화면 테스트(`sr` → `SR`) |
| R-065-AC1 | 통과 | `persona64` 이미지 단계(창 처음 97%·1352px → 원본 1400px → Esc), `MarkdownView.test.tsx` |
| R-065-AC2 | 통과 | `MarkdownView.test.tsx`(링크 이미지는 창을 열지 않음) |
| 회귀 | 통과 | B4, `editorview`·`markdown` FAIL 0 |

## 검증 중 발견해 고친 것
- **접기 블록 바로 다음 줄의 이미지가 글자로 보였다.** `persona64` 첫 실행에서 보기 화면 이미지 단계가 실패해 원인을 찾았다.
  - 문서 끝에서 "접기"를 누른 뒤 이미지를 첨부하자, 이미지 줄이 `</details>` 바로 다음 줄에 붙었다.
  - 마크다운 규칙상 HTML 블록은 빈 줄까지 이어지므로, 그 줄의 `![…](…)`가 이미지가 되지 않았다.
  - `detailsBlock`이 `</details>` 뒤에 늘 빈 줄을 남기게 고쳤다. 단위 테스트에 사례를 더하고 앱을 다시 빌드한 뒤 `persona64`를 다시 돌렸다.
- **스크립트 선택자 문제.** `persona64`의 창 안 이미지 선택자가 닫기 아이콘까지 잡았다(strict 위반). `img` 태그로 좁혔다.
- **처음 B4 실패.**
  - 1차: 테스트 타입 오류(`img.src`, 구현 기록 "겪은 문제")로 실패했다.
  - 2차: 앱 재빌드(화면 빌드 포함)와 동시에 돌려 `WikiPages.test.tsx` 3건이 시간 초과로 실패했다.
  - 앱이 기동을 마친 뒤 단독으로 돌리면 통과한다. 위 결과는 단독 실행이다.
- **Docker 엔진 재시작.** 최종 B4 도중 Docker 엔진이 다시 시작되어 컨테이너가 모두 꺼졌다(`error waiting for container: unexpected EOF`, 종료 코드 255). `up -d`로 다시 띄운 뒤 DB(위키 719)를 확인하고 B4부터 다시 돌렸다.

## 배포
- 배포 환경이 없어 배포하지 않음.
