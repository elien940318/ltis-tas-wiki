# 33. 옛 위키 문서 변환기 (8단계 8-1) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-017, R-016 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/33-glider-converter.md` |
| 구현 | `03_build/01_feature/33-glider-converter.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B4, F2, F16, F19, F20). 개발 DB는 2026-11-25 사용자 결정으로 옛 위키·템플릿을 지운 상태(회원 3·공간 2, V4)라, 시험 데이터는 `check.sh`가 옛 저장 경로로 만들었다. 시작 전에 scratchpad `r033/orig.sql`(V4)로 백업, V5 적용 직후를 `r033/v5.sql`로 떠서 시험마다 되돌렸고, 끝난 뒤 `v5.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| 변환기 단위 테스트 | 컨테이너 `mvn -B -f /src/converter/pom.xml -Dbuild.dir=/tmp/converter-target install` | ❌ → ✅ 1차 `Tests run: 13, Failures: 5` — 자리 표시에 쓴 NUL을 `String.trim()`이 지워 `B0`이 남음 → 자리 표시 줄을 다시 만듦. 2차 통과. F20 1차 뒤 코드 블록 되돌리기 테스트, 제목 상자 빈 줄을 더해 최종 `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, `build exit=0`. 실행 jar 5,846,516바이트 |
| 스키마 검사 | V4 DB에서 `run.sh report` | ✅ `스키마 버전이 V4입니다. 앱을 먼저 띄워 V5 이상으로 마이그레이션하세요.`, `exit=2` |
| B1·B2 | `docker compose restart app` | ✅ `Migrating schema \`glider\` to version "5 - glider backup"`, `Successfully applied 1 migration to schema \`glider\`, now at version v5`, `Started TasWikiApplication in 24.201 seconds`. 아래 "시험 메모"의 실패 한 번 뒤 다시 `now at version v5`, `Started … in 21.762 seconds` |
| B4 | 앱 `mvn test` | 다시 돌리지 않음. 앱 자바·화면 코드는 바꾸지 않았고(V5 SQL만), 32 기준선(자바 79·화면 39) 그대로 |
| F20 | `bash sdd/99_toolchain/converter/check.sh`(V5 DB) | ❌ → ✅ 1차 `OK` 45, `!!` 1: "옛 원문(CRLF) 그대로 저장" md5 다름 — 옛 저장 경로(`WikiServiceImpl` → `replaceHtmlToParsing`)가 `[syntax]` 안의 `<`를 `&lt;`로 바꿔 저장(541 → 544바이트). **변환기가 코드 블록에 `&lt;`를 글자 그대로 남기는 문제**라 `unescapeCode`(`&lt;`·`&gt;`·`\$`)를 넣음. 2차 `!!` 1: 기대값을 만든 Git Bash `sed`가 CR을 지움 → `sed -b`. 3차 `OK` 47, `!!` 0: `위키 1건`·`리비전 백업 1건`·`템플릿 1건`(시험 실행), `시험 실행은 DB를 바꾸지 않음 (GLIDER 3c32…)`, `모두 MARKDOWN(리비전은 그대로) (MARKDOWN 2 MARKDOWN MARKDOWN)`, `백업에 원문 그대로`, `경고 상자 → 알림 블록`, `그래프 → Mermaid`, `이미지 주소 그대로`, `코드 블록은 원래 글자(&lt; 되돌림)`, `옛 보기 주소 → React(마크다운 문서) (302 …/app/wikis/23)`, `위키 0건`(다시 실행), `위키 원문 md5 그대로 (GLIDER 3c32…)`·리비전 백업·템플릿 원문 그대로, `고친 위키는 되돌리지 않음`, `Flyway V5 (5)`, `본문 컬럼 MEDIUMTEXT`. 제목 상자 수정 뒤 다시 `OK` 47, `!!` 0 |
| 변환 결과 | 리비전 2의 변환한 원문(DB) | ✅ 계획의 표대로: `# 개요`, `**굵게** *기울임* <u>밑줄</u> ~~취소~~ <sup>위</sup> <sub>아래</sub> 빨강\`, `[링크](http://example.com/r017) ![그림](/resource/real/1/20261125/a.png)`, GFM 표, `- 하나` / `    - 둘` / `1. 첫째`, `> [!WARNING]`·`> [!NOTE]`, 코드 블록 `if (a < b) { **x** }`, ```` ```mermaid ```` `pie`, `본문용어[^1] # 제목 아님 a\_b`, `---`, `[^1]: 설명`. 제목 상자가 `> **제목**` 다음 줄과 한 줄로 붙어 보여 빈 인용 줄을 넣음 |
| F19 | `bash sdd/99_toolchain/markdown/api.sh`(V5 DB) | ✅ `OK` 118, `!!` 0. 긴 문서 2줄을 더해 `OK` 120, `!!` 0: `한글 30,000자(약 90KB) 문서 저장 (200)`, `긴 본문이 잘리지 않음(V5 MEDIUMTEXT) (30000 90000)` |
| V4의 잘림 재현 | 같은 서버에서 `TEXT` 임시 테이블에 `REPEAT('가', 30000)` | `TEXT: 21845자 65535바이트` — strict 모드가 아니어서(`NO_ENGINE_SUBSTITUTION`) 오류 없이 잘린다. V5 전에는 마크다운 API(200,000자까지 받음)로 저장한 긴 문서가 이렇게 잘렸다 |
| F16 | 권한 행렬 | 다시 돌리지 않음(앱 코드·보안 설정 변경 없음, 32에서 84 통과) |
| 로그 | 시험 뒤 | ✅ 최근 40분 `트랜잭션 누수` 0, `ERROR` 0 |
| 되돌리기 | `r033/v5.sql` | ✅ Flyway 5, 회원 3, 위키 0, 템플릿 0, `WE_GLIDER_BACKUP` 0 |

### 시험 메모
- **V5 뒤에 V4 백업을 되돌렸다가 앱이 뜨지 않았다.** `mysqldump` 백업은 자기 안의 테이블만 지우고 다시 만들어서 V5의 `WE_GLIDER_BACKUP`이 남았고, 다음 기동 때 `Migration V5__glider_backup.sql failed … Table 'we_glider_backup' already exists`. 그 테이블과 `flyway_schema_history`의 실패 행(version 5, success 0)을 지우고 다시 띄웠다. `04_verify/10_test/README.md` F20에 주의로 적었다.
- 화면에서 변환한 문서를 열어 보는 확인은 조회 API html과 옛 주소 이동(302)으로 대신했다. 변환한 문서는 마크다운 문서라 31·32의 브라우저 `markdown` 단계가 보는 화면과 같다.

## 남은 위험
- 사내 데이터의 실제 태그 사용 분포를 모른다. 사내에서 `report`를 먼저 돌려 경고(그래프)·무시한 서식 건수를 확인한다.
- 옛 파서는 정규식을 차례로 적용해서, 여러 줄에 걸친 글자 서식(`**…**`가 줄을 넘는 경우)이나 짝이 안 맞는 태그는 옛 화면과 다르게 바뀐다(변환기는 글자 서식을 줄 안에서만 찾는다).
- 첨부 파일은 옮기지 않는다. 사내 구축 때 옛 첨부 폴더를 데이터 폴더(`real/`)로 복사해야 이미지가 보인다.
- 파생 데이터는 옛 파서가 만든 값 그대로다(다음 저장 때 다시 만들어짐).
- V2(비밀번호 BCrypt 변환)도 기존 DB에 연결할 때 함께 적용된다(6단계 설계대로, 그 환경의 암호화 키가 필요). 사내 구축 절차에서 따로 확인한다.
- 배포하지 않음.
