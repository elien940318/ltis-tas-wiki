# 68. 위키 편집기: 엑셀·HTML 표 붙여 넣기를 마크다운 표로 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-069 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/68-table-paste.md` |
| 구현 | `03_build/02_screen/68-table-paste.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright Chromium 1.49.1). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - 기본: B1·B2·B4
  - 새 항목: F46(`tablepaste`)
  - 영향: F19(`markdown`), `editorview`
- 서버·스키마를 바꾸지 않아 스키마 확인은 하지 않았다(배포 환경도 없음).
- DB는 사용자 개발 DB를 썼다(위키 719, 최대 번호 741, 임시 첨부 `we_file` 2).
  - `tablepaste`의 그림 붙여 넣기와 `markdown`이 첨부를 올리고 위키를 만든다. 끝난 뒤 시험 전 백업으로 되돌렸고 같은 수치다.
  - 데이터 폴더의 새 파일 5개(임시·저장 첨부와 썸네일)를 지웠다.
- 개발 중 PC의 Node로 `npx vitest run src/markdown/tablePaste.test.ts`(8건 통과)와 `npx tsc --noEmit`(오류 없음)을 돌렸다. 판정은 아래 Docker B4다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면, `MSYS_NO_PATHCONV=1`, 앱이 기동을 마친 뒤 단독 실행) | `Tests run: 170, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  21 passed (21)`, `Tests  145 passed (145)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` (컨테이너 안 Maven 빌드·화면 빌드 뒤 기동) | `Started TasWikiApplication in 15.555 seconds`(2026-12-09 10:38) |
| F46 | `bash sdd/99_toolchain/browser/run.sh tablepaste` | 아래 원문. `OK` 6, `FAIL` 0, `합계 4, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| F19 | `browser/run.sh markdown` | `OK` 15, `FAIL` 0, `합계 32, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| 영향 | `browser/run.sh editorview` | `OK` 11, `FAIL` 0, `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |

`tablepaste` 원문(200·302 요청 줄은 뺐다)
```
OK   로그인 → 새 위키 작성 화면
     "| SR | 제목 | 담당 |\n| --- | --- | --- |\n| 101 | 로그인 \\| 오류 | 김 |\n| 102 | 메모<br>두 줄 | 이 |\n"
OK   엑셀 탭 텍스트(그림 함께): 업로드 없이 표, 칸 안 |·줄바꿈 처리, 미리보기에 표
     "SR\t제목\t담당\n101\t로그인 | 오류\t김\n102\t\"메모\n두 줄\"\t이\n"
OK   Ctrl+Z 한 번: 원래 탭 텍스트가 남음
     표만 "| 이름 | 값 |\n| --- | --- |\n| 가 | 1 |\n" / 글 섞임 "설명\n가\t1"
OK   웹 페이지 HTML 표: 표로, 표 밖 글이 섞이면 그대로
     ["그냥 글\n두 줄","a\tb","```\nx\ty\n1\t2"]
OK   바꾸지 않음: 일반 글, 한 줄 탭 글, 코드 블록 안
     업로드 200, "![image.png](/api/files/202612097057395431360.png)"
OK   그림만 붙여 넣기: 전처럼 업로드해 그림 문법을 넣음

== GET 외 요청

합계 4, 403 또는 토큰 없음 0
== 콘솔·페이지 오류 0
```

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-069-AC1 | 통과 | `tablepaste` 엑셀 탭 텍스트 단계(표 글자, 미리보기 `th` "담당"·본문 2줄), 단위 테스트 |
| R-069-AC2 | 통과 | `tablepaste` HTML 표 단계(표만 → 표, 글 섞임 → 그대로), 단위 테스트(여러 표·중첩·스크립트) |
| R-069-AC3 | 통과 | `tablepaste` Ctrl+Z 단계 |
| R-069-AC4 | 통과 | `tablepaste` 바꾸지 않음 단계, 엑셀 단계의 `\|`·`<br>`, 단위 테스트(칸 수 다름·탭 들여쓰기 코드) |
| R-069-AC5 | 통과 | `tablepaste` 엑셀 단계(그림과 함께 → 업로드 0)·그림만 단계(업로드 200) |
| 회귀 | 통과 | B4, `markdown`·`editorview` FAIL 0 |

## 남은 위험
- 브라우저 시험은 실제 엑셀·브라우저 클립보드가 아니라, 같은 형식의 데이터를 실은 붙여 넣기 사건으로 확인했다. 엑셀·구글 시트·웹 페이지마다 클립보드 HTML이 조금씩 다를 수 있다.
  - HTML이 조건(표 하나, 표 밖 글 없음)에 맞지 않으면 탭 텍스트로 다시 판정한다. 그것도 아니면 바꾸지 않고 그대로 붙인다.
- 병합 셀은 `colspan`만 빈 칸으로 채운다. `rowspan`은 아래 줄의 칸이 앞으로 당겨질 수 있다.

## 배포
- 배포 환경이 없어 배포하지 않음.
