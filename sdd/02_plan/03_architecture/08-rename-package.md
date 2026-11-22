# 08. 패키지 이름 변경 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-012 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (2026-11-22) |
| 작성일 | 2026-11-22 |
| 로드맵 | `06-refactoring-roadmap.md` 2단계 (선택 → 사용자가 진행 결정) |
| 기획 문서 | `01_planning/03_architecture/runtime-architecture.md` |
| 구현 기록 | `03_build/03_architecture/08-rename-package.md` |
| 검증 기록 | `04_verify/03_architecture/08-rename-package.md` |

## 배경
Java 패키지가 원본 이름 `org.gliderwiki`다. 사용자가 Maven 도입 직후 GitHub 저장소 이름(`ltis-tas-wiki`)에 맞춰 바꾸기로 했다(2026-11-22). 큰 수정(3단계 이후) 전에 해야 diff가 깨끗하다.

## 결정: 새 이름 `com.ltis.taswiki`
| 후보 | 판단 |
|---|---|
| **`com.ltis.taswiki`** | **채택.** Maven groupId `com.ltis` + 제품 이름 `taswiki`(README·개발 계정 도메인 `taswiki.local`과 같음). Java 패키지에는 `-`를 쓸 수 없어서 `tas-wiki`는 `taswiki`로 붙인다 |
| `com.ltis.tas.wiki` | `tas`와 `wiki`를 나눌 이유가 없다. 깊이만 늘어난다 |
| `kr.co.ltis.taswiki` | 회사 도메인이 확인되지 않았다. 도메인이 정해져서 바꾸더라도 같은 방식으로 기계적으로 바꿀 수 있다 |

## 범위
**포함**
- 디렉터리: `src/{main,test}/{java,resources}/org/gliderwiki` → `.../com/ltis/taswiki`
- Java의 `package`·`import`·문자열의 `org.gliderwiki` → `com.ltis.taswiki`
- 설정 파일의 클래스 이름·패키지·클래스패스 경로: Spring XML(component-scan, DWR annotation-scan, 빈 클래스, import 경로), MyBatis(`typeAlias`, 매퍼 `resource`, `parameterType`), TLD, `log4j.xml` 로거, 보안·메시지 설정, `package-info.properties`

**제외** (사용자가 패키지만 요청함. 필요하면 별도 작업)
- 클래스 이름(`Gliderwiki*`, `GliderWikiFunctions`, `GliderTagParser` 등), TLD 파일 이름(`gliderwiki-function.tld`)
- DB 이름 `glider`, 테이블 접두어 `WE_`
- 외부 URL(`gliderwiki.org`), 데이터에 들어 있는 원본 이름
- 과거 sdd 기록(02_plan·03_build·04_verify의 이전 작업 문서)의 `org.gliderwiki` 표기. 당시 상태의 기록이므로 고치지 않는다

## 가정
- DB에 클래스 이름이 저장된 곳은 없다(`databases/mysql/*.sql`에서 `org.gliderwiki` 0건 확인). 세션 직렬화도 쓰지 않으므로 기존 DB를 그대로 쓸 수 있다.
- JSP와 JS에는 패키지 참조가 없다(TLD를 거쳐 씀).

## 완료 기준
- [x] `src`, `docker`, `pom.xml`, `.vscode`에서 `org.gliderwiki`·`org/gliderwiki` 0건(B3)
- [x] B1 빌드, B2 기동(컨텍스트 3개), B4 테스트 기준선 유지(`Tests run: 30, Failures: 2, Skipped: 4`)
- [x] DWR 원격 서비스(annotation-scan)와 MyBatis 매퍼가 새 패키지에서 로드된다(F3 DWR 공감, D1)
- [x] F1~F5, S1, S3 시나리오 통과, TLD 함수를 쓰는 화면(위키 조회) 정상
- [x] 줄바꿈이 바뀐 파일 없음(`git diff --cached -M --stat`에서 이름만 바뀐 파일은 0줄 변경)
- [x] 배포 환경이 없으므로 배포하지 않는다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1~B4 | 모든 Java 파일과 설정이 바뀜 |
| ✅ | S1~S3 | 인터셉터·태그·TLD 클래스 이름이 바뀜 |
| ✅ | F1~F5 | 보안 설정, DWR, 컨트롤러 스캔 |
| ✅ | D1 | 매퍼 경로·타입 별칭 |
| ⛔ | F6~F8, D2 | 기능 코드와 스키마는 바뀌지 않음 |

## 실행 체크리스트
- [x] 1. 참조 조사
- [x] 2. 디렉터리 이동(git mv)과 문자열 치환(CRLF 유지)
- [x] 3. 검증
- [x] 4. 문서 갱신, sdd 기록, 커밋·푸시

## 현재 메모
- 참조는 Java 외에 Spring XML, MyBatis 설정·매퍼, TLD, log4j, properties에 있었다. JSP·JS·DB 데이터에는 없었다.
- 두 번째 시나리오 실행에서 인맥·가입·초대가 중복 응답(`ALREADY`, `0`, `FAIL`)을 냈다. 첫 실행 데이터가 남아 있어서이며, 새 위키로 DWR 공감을 다시 확인했다.

## 검증 방법
`04_verify/03_architecture/08-rename-package.md`에 기록한다.
