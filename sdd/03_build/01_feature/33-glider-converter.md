# 33. 옛 위키 문서 변환기 (8단계 8-1) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-017, R-016 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `30-markdown-engine`, `32-markdown-wiki-extras` |
| 계획 | `02_plan/01_feature/33-glider-converter.md` |
| 검증 | `04_verify/01_feature/33-glider-converter.md` |
| 날짜 | 2026-11-25 |
| 이후 변경 | `34-wiki-list-screens`(`converter/check.sh`의 Flyway 확인을 최신 버전 5에서 V5 적용 여부로(V6 추가), 구축 때 변환 필수), `47-legacy-wiki-removal`(앱의 옛 태그 파서 삭제. 변환 규칙의 기준이던 파서는 git 이력에만) |

## 결과 요약
옛 위키 태그(`GLIDER`) 원문을 마크다운으로 바꾸는 실행 jar(`converter/`, 별도 Maven 모듈)를 만들었다. 사내 환경에서는 새 서비스를 기존 DB에 연결해 띄운 뒤(Flyway V2~V5) 그 DB에서 `report` → `convert` 한다. 원문은 `WE_GLIDER_BACKUP`(V5)에 남기고 `restore`로 되돌릴 수 있다. V5에서 본문 컬럼을 `MEDIUMTEXT`로 넓혀, 긴 본문이 오류 없이 잘리던 문제도 함께 고쳤다.

## A. 스키마
| 파일 | 내용 |
|---|---|
| `db/migration/V5__glider_backup.sql`(새) | `WE_GLIDER_BACKUP`(대상·대상 키 유일, 원문·옛 HTML, 변환한 마크다운 MD5, 변환일). `WE_WIKI`·`WE_WIKI_BAK`의 `WE_WIKI_TEXT`·`WE_WIKI_MARKUP`, `WE_TEMPLATE`의 `WE_TEMPLATE_TEXT`·`WE_TEMPLATE_MARKUP`을 `TEXT` → `MEDIUMTEXT`(NULL 허용·주석은 V1 그대로) |

앱의 자바 코드는 바꾸지 않았다.

## B. 변환기 (`converter/`)
| 파일 | 내용 |
|---|---|
| `pom.xml`(새) | jar, `maven-shade-plugin` 3.2.4(실행 jar, 메인 `ConverterMain`), `build-helper-maven-plugin` 3.6.0으로 앱의 `src/main/java`를 소스 폴더로 더하고 컴파일 포함 목록으로 `MarkdownRenderer`·`MarkdownHtmlPolicy`·`RenderedMarkdown`·`MarkdownTooLongException`만. flexmark 0.64.8, OWASP 새니타이저 20261107.1, MySQL 커넥터 8.0.33(루트 pom과 같음), spring-context 5.3.39 provided(렌더러의 `@Component`), JUnit 4.13.2. `-Dbuild.dir`로 빌드 위치 변경 |
| `GliderToMarkdown.java`(새) | 변환 규칙(계획 "A. 변환 규칙"). 줄바꿈 정리 → `[syntax]`(옛 저장 경로가 넣은 `&lt;`·`&gt;`·`\$`를 되돌려 펜스 코드 블록)·`[%]`(Mermaid `pie`·`xychart`, 못 읽으면 `chart` 코드 블록 + 경고)를 자리 표시로 → 대응 없는 서식(색·배경·글꼴·크기·정렬) 태그만 지움 → 상자류(`[alert]`→`[!WARNING]`, `[info]`→`[!NOTE]`, `[box]`·`[t]`→인용, `[field]`→인용 + 굵은 제목 줄)를 먼저 나오는 것부터 안쪽까지 변환 → `[hr]` → 줄 단위(제목 `h1.`~`h3.`→`#`~`###`, 표(머리 줄 없으면 빈 머리 줄, 병합 표시는 글자만), 목록 `##`~`####`·`--`~`----`(4칸 들여쓰기), 문단(줄 끝 하드 브레이크 `\`)) → 줄 안(굵게·기울임(`:`·`/` 뒤가 아닐 때)·밑줄 `<u>`·위·아래 첨자·취소선·링크·이미지(크기는 무시)·각주·글자 속 주소는 그대로) → 자리 표시 되돌리기 → 각주 정의. 태그가 아닌 글자는 이스케이프(`\` `` ` `` `*` `_` `[` `]` `~`, 표 칸의 `|`, 줄 앞의 `#` `>` `+` `=` `-` `숫자.`·`숫자)`, 앞 공백 제거) |
| `ConversionStats.java`(새) | 바꾼 문법·무시한 서식 건수, 경고 |
| `ConverterMain.java`(새) | 인자(`report`·`convert`·`restore`, `--only`, `--wiki`(템플릿 제외), `--report`), 접속(환경 변수 `DB_HOST`·`DB_PORT`·`DB_NAME`·`DB_USERNAME`·`DB_PASSWORD`), 시작 검사(`flyway_schema_history` V5 미만이면 종료 코드 2). 변환: 형식 `GLIDER`인 행만, 앱 렌더러로 HTML(템플릿은 빈 값), 200,000자·16MB 넘으면 그 문서만 실패. 문서마다 트랜잭션(백업 INSERT → `… WHERE 형식 = 'GLIDER'` UPDATE, 1행이 아니면 롤백·건너뜀). 되돌리기: 백업마다 지금 행을 잠그고(`FOR UPDATE`) 마크다운 MD5가 변환 때와 같을 때만 원문·옛 HTML·`GLIDER`로 되돌리고 백업 행 삭제. 종료 코드 0·1(실패 문서)·2(인자·접속·스키마) |
| `Report.java`(새) | 대상별 처리·건너뜀·실패, 바꾼 문법, 무시한 서식, 문서별 경고·건너뜀·실패(위키 번호·리비전·제목) |
| `README.md`(새) | 사내 환경 운영 방법(전제, 빌드, 실행, 보고서, 바꾸지 않는 것) |

파생 데이터(`WE_WIKI_SUMMARY`·`LINK`·`NOTE`)·첨부·태그·리비전 번호는 바꾸지 않는다(계획대로).

## C. 도구
| 파일 | 내용 |
|---|---|
| `99_toolchain/converter/run.sh`(새) | `build`(앱 이미지에서 `mvn -f /src/converter/pom.xml install` → `m2-cache` 볼륨에 실행 jar), `report`·`convert`·`restore`(그 jar를 compose 네트워크에서, 개발 DB 비밀번호 `pass`) |
| `99_toolchain/converter/check.sh`(새) | F20: 옛 저장 경로로 옛 형식 위키(리비전 2)·템플릿 만들기 → `report`(DB 그대로) → `convert`(형식·백업 원문 md5·저장 HTML에 script 없음·조회 API html의 표·목록·알림·Mermaid·이미지 주소·각주·코드 원래 글자·옛 주소 이동·템플릿 목록·리비전 1) → 다시 `convert`(0건) → `restore`(세 대상 원문 md5) → `convert --wiki` → 마크다운 API로 고친 뒤 `restore`(건너뜀) → V5 스키마 |
| `99_toolchain/converter/README.md`(새) | 로컬 실행 방법 |
| `99_toolchain/markdown/api.sh` | 한글 30,000자 문서 저장·길이 그대로(V5) 2줄. 118 → 120 |

## 단위 테스트
| 대상 | 건수 | 내용 |
|---|---|---|
| `converter/…/GliderToMarkdownTest`(새) | 13 | 글자 서식(겹침 포함), 주소의 `//`, 링크·이미지(크기 무시 건수), 제목·목록 깊이, 표(병합·머리 줄 없음), 상자류 5종과 문장 중간 상자, 코드(내용 그대로, 긴 펜스, 상자 안 코드, `&lt;`·`\$` 되돌리기), 각주, 그래프(pie·xychart·못 읽음), 대응 없는 서식 건수, 이스케이프, 하드 브레이크·문단·`[hr]`·빈 값, 앱 렌더러로 그린 결과(제목·굵게·밑줄·위 첨자·표·목록·알림·Mermaid·각주, script·onclick 없음) |

앱 테스트는 그대로(자바 79·화면 39). 변환기 테스트는 `mvn -f converter/pom.xml test`(B4와 따로).

## 문서 (현재 기준)
`runtime-architecture.md`("마크다운 위키"의 변환기), `schema-management.md`(V5), 로드맵 5장 표(LINE·INDENT 분류 수정, 상자류·GRAPH 확정)·7장 미결 사항, `regression_verification.md`(F20), `04_verify/10_test/README.md`(F20, V5 앞 백업 주의), CLAUDE.md, 대장.
