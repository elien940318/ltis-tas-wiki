# 08. 패키지 이름 변경 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-012 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/08-rename-package.md` |
| 검증 | `04_verify/03_architecture/08-rename-package.md` |
| 날짜 | 2026-11-22 |

## 결과 요약
Java 패키지 `org.gliderwiki` → **`com.ltis.taswiki`**. 동작 변경은 없다.

## 변경
| 대상 | 내용 |
|---|---|
| 디렉터리 (`git mv`) | `src/main/java`, `src/main/resources`, `src/test/java`, `src/test/resources`의 `org/gliderwiki` → `com/ltis/taswiki` |
| Java 280 + 테스트 33개 | `package`, `import`, 문자열의 패키지 이름 |
| Spring XML | `component-scan base-package`(`com.ltis.taswiki.*`, `com.ltis.taswiki`, `com.ltis.taswiki.rest`), `dwr:annotation-scan base-package`, 빈 `class`, `classpath:/com/ltis/taswiki/...` import, JAXB 클래스 목록 |
| MyBatis | `mybatis-config.xml`의 `typeAlias` 29개, 매퍼 `resource` 7개, 매퍼의 `parameterType` 3곳 |
| 그 밖의 설정 | TLD 2개의 `function-class`·`tag-class`, `log4j.xml`의 로거 이름, `package-info.properties`의 키 |

치환한 줄: 1,383줄(파일마다 추가·삭제 줄 수가 같음 → 줄바꿈 변화 없음). 치환은 `perl -pi`로 해서 CRLF를 유지했다.

## 바꾸지 않은 것
클래스 이름(`Gliderwiki*` 등), `gliderwiki-function.tld` 파일 이름, DB 이름 `glider`, 외부 URL `gliderwiki.org`, 과거 sdd 기록의 표기. 이유는 계획 문서의 "제외" 참고.

## 문서
`runtime-architecture.md`(스택 표에 "Java 패키지" 행), `README.md`(디렉터리 구조, 리팩토링 현황), `CLAUDE.md`(스택).
