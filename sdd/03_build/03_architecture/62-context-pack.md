# 62. 컨텍스트 팩 (C1~C8 항목별 규칙 파일과 ID) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-060 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `61-acceptance-criteria-ids`, `26-sdd-doc-rules`, `25-subagents` |
| 계획 | `02_plan/03_architecture/62-context-pack.md` |
| 검증 기록 | `04_verify/03_architecture/62-context-pack.md` |
| 작성일 | 2026-12-01 |

## 결과 요약
- 공통 규칙이 `sdd/01_planning/00_context/`에 항목별로 ID를 달고 있다.
  - C2 코드 8, C3 공통모듈 16, C4 응답·오류 2, C5 데이터 3, C6 보안 8
  - C7 레퍼런스 구현 11(초안), C8 액터·경계 10(초안)
  - C1은 이미 있는 문서를 가리킨다
- CLAUDE.md "꼭 지킬 것"은 설명 몇 줄과 `@` 가져오기 6줄이 되었다(C2·C3·C4·C5·C6·C8). 새 세션은 지금처럼 규칙을 함께 읽는다.
- `build_index.py --check`가 컨텍스트 팩을 검사한다. 단위 테스트는 18건에서 32건으로 늘었다.
- 리뷰 에이전트는 규칙을 ID로 가리킨다.
- 앱 코드는 바꾸지 않았다.

## 옮긴 규칙 대응표 (CLAUDE.md "꼭 지킬 것" 순서, 커밋 `a7cce58` 기준)
| # | 원래 규칙(첫 구절) | 새 ID | 바뀐 글자 |
|---|---|---|---|
| 1 | 코드를 지우거나 시그니처를 바꾸면 | C2-01 | 없음 |
| 2 | CRLF 파일을 sed로 고칠 때는 | C2-02 | 없음 |
| 3 | 프로그램 방식 트랜잭션 | C2-03 | 없음 |
| 4 | 보안 설정은 기본 거부다 | C6-01 | 없음 |
| 5 | CSRF 보호가 켜져 있다 | C6-02 | 없음 |
| 6 | 공간에 딸린 데이터 | C6-03 | 없음 |
| 7 | 비밀번호는 `PasswordService`로만 | C6-04 | 없음 |
| 8 | REST API는 회원 번호를 요청 값으로 받지 않고 | C4-01 | 없음 |
| 9 | 사용자가 입력한 값은 출력할 때 이스케이프 | C6-05 | "(아래 React 규칙)" → "(C2-05의 React 규칙)". 파일이 나뉘어 "아래"가 가리킬 곳이 없어짐 |
| 10 | 오류 화면은 `/error` 하나 | C4-02 | 없음 |
| 11 | `ServletContext.getRealPath`를 쓰지 않는다 | C2-04 | 없음 |
| 12 | HashMap 결과 MyBatis 쿼리 별칭 | C5-01 | 없음 |
| 13 | curl로 한글을 보낼 때 | C2-07 | 없음 |
| 14 | 검증 명령은 `docker compose`로 | C2-08 | 없음 |
| 15 | 시크릿을 저장소·이미지에 넣지 않는다 | C6-06 | 없음 |
| 16 | MCP 사용 규칙 | C6-07 | 없음 |
| 17 | React 화면 | C2-05 | 없음 |
| 18 | 마크다운 위키 | C5-02(원문·컬럼), C6-08(HTML·첨부) | 제목을 "마크다운 위키 데이터"·"마크다운 위키 HTML·첨부"로 나누고 서로 가리키는 문장 한 줄씩 |
| 19 | 옛 문서 변환기 | C2-06 | 없음 |
| — | (CLAUDE.md "프로젝트"의 Flyway 설명) | C5-03 | "프로젝트"에는 "바꾸는 규칙은 C5-03"만 남김 |

## 바뀐 파일
- 새 파일 `sdd/01_planning/00_context/`
  - `README.md`: 항목 표(위치·생성 주체·상태·자동 로드), 규칙 ID, 바꾸는 법, 변경 이력
  - `C2-code-convention.md`·`C4-response-errors.md`·`C5-data-convention.md`·`C6-nfr-security.md`: 위 대응표의 규칙(상태 승인)
  - `C3-common-modules.md`: 서버 13·화면 3개 모듈의 경로·쓰는 때·관련 규칙(코드에서 추출, 규칙은 사람 결정이라 승인)
  - `C7-reference-impl.md`(초안): 공간 게시판 한 벌 10행과 따라 하지 말 것 1행(응답이 `Map` → 새 API는 전용 VO, `MeVo`·`WikiListItemVo`)
  - `C8-actors-boundary.md`(초안): 액터 6, 시스템 경계 4
- `CLAUDE.md`: "꼭 지킬 것" 19개 글머리표를 지우고 설명과 `@sdd/01_planning/00_context/C?-*.md` 6줄로 바꿨다. "프로젝트"의 Flyway 문장을 줄였다.
- `sdd/99_toolchain/tasks/build_index.py`: `check_context(root)`를 넣었고 `main`이 `check(tasks)` 뒤에 부른다.
  - 색인 C1~C8 행과 그 칸
  - `C<n>-<이름>.md` 파일이 색인에 있는지
  - 규칙 ID(`RULE_DEF`: `- **Cn-NN**` 또는 `| Cn-NN |`)의 형식·항목·중복
  - CLAUDE.md `@` 줄(`claude_imports`, 코드 블록 밖)의 대상 파일, 자동 로드 예·아니오와 가져오기가 맞는지
  - C3·C7의 저장소 경로(`REPO_PATH`)
- `sdd/99_toolchain/tasks/test_build_index.py`: `ContextTree`·`ContextTest` 14건을 더했다(정상 1, AC3 4, AC4 9).
- `.claude/agents/sdd-reviewer.md`
  - 설명과 "먼저 읽는다"를 컨텍스트 팩 기준으로 바꿨다.
  - 점검표를 규칙 ID 21행으로 바꿨다. 없던 C2-06·C4-02·C5-02·C5-03·C6-04·C6-08·C3을 더했다.
  - 옛 JSP 기준이던 CSRF·출력 이스케이프 확인 방법(`wiki.js`·`fn:escapeXml`)을 React 기준으로 고쳤다.
  - 보고 형식을 "규칙 ID" 열로 바꾸고, sdd 점검에 컨텍스트 팩 항목을 더했다.
- `.claude/agents/sdd-researcher.md`: 컨텍스트 팩을 읽고 규칙을 ID로 적는다.
- `.claude/skills/sdd/SKILL.md`(기획 확인), `references/section-map.md`(`00_context`), `sdd/README.md`(폴더 표·문서 성격·검사 목록·환경 메모), `sdd/99_toolchain/tasks/README.md`(검사 규칙 5행)
- 요구사항 대장: R-060 등록·완료, 변경 이력.
- 앞 작업 헤더: `26-sdd-doc-rules`·`25-subagents`의 02_plan·03_build `이후 변경` 행에 62를 덧붙였다.

## 메모
- 옮기면서 본 규칙의 낡은 곳은 고치지 않았다(범위 밖). C6-04의 "`/user/password` 외를 막는다"는 지금 React 기준으로는 `/app/my/password`다(`runtime-architecture.md` "프런트엔드"). 규칙 문장을 고치는 일은 따로 요구사항으로 올릴 후보다.
- 리뷰 에이전트 점검표의 JSP 기준 문구는 확인 방법이라 이번에 고쳤다. 규칙 원문은 고치지 않았다.
