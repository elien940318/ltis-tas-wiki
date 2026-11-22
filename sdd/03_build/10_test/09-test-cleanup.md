# 09. 단위 테스트 정리 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-013 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/09-test-cleanup.md` |
| 검증 | `04_verify/10_test/09-test-cleanup.md` |
| 날짜 | 2026-11-22 |

## 결과 요약
- `src/test`: Java 33개 + HTML 3개 → **테스트 클래스 8개, 16건**. 모두 통과하고, 실패하면 빌드가 실패한다.
- 남은 테스트는 테스트 대상과 같은 패키지에 있다. `com.ltis.taswiki.mock.*` 패키지는 없어졌다.

## 남긴 테스트 (이동)
| 테스트 | 이전 패키지 (`com.ltis.taswiki.mock.`) | 새 패키지 (`com.ltis.taswiki.`) | 건수 | 변경 |
|---|---|---|---|---|
| `GliderwikiExceptionTest` | `framework.exception` | `framework.exception` | 2 | 패키지만 |
| `GliderWikiFunctionsTest` | `web.tag` | `framework.util` (대상 `DateUtil`, `StringUtil`) | 2 | `changeDateFormat`이 현재 날짜를 출력만 하던 것을 고정 날짜 assert로. 쓰지 않는 import 정리 |
| `SecretKeyPBECipherTest` | `framework.util` | `framework.util` | 4 | **다시 작성** (아래) |
| `RequestManagerTest` | `web.util` | `util` | 1 | 패키지만 |
| `CommonServiceTest` | `wiki.common.service` | `web.wiki.common.service` | 2 | 패키지만 |
| `SpaceServiceTest` | `wiki.space` | `web.space.service` | 1 | 패키지만 |
| `WikiControllerTest` | `wiki.temp` | `web.wiki.parser.controller` | 3 | 패키지만 |
| `WikiServiceTest` | `wiki.temp` | `web.wiki.parser.service` | 1 | 패키지만 |

### `SecretKeyPBECipherTest` (다시 작성)
이전에는 개인 이메일처럼 보이는 값과 비밀번호로 암호문을 출력만 했다(assert 없음). 지금 비밀번호 저장 방식의 특성을 검증하도록 바꿨다. 로드맵 6단계(BCrypt 일괄 전환)는 기존 값을 복호화할 수 있다는 데 의존한다.
- 개발 계정 시드 값(`02-dev-users.sql`의 `gHvnq6nKvvqDuATPEASpdQ==`, 키 `taswiki-local-dev-key`)이 `taswiki1234`로 복호화된다
- 같은 키와 비밀번호는 항상 같은 암호문이 된다(salt 고정)
- 암호화 → 복호화 왕복(영문, 특수문자, 한글)
- 다른 키로는 원래 값을 얻지 못한다

## 삭제 (25개 + 테스트 입력 HTML 3개)
| 분류 | 파일 |
|---|---|
| 테스트가 아닌 실행 프로그램 | `ImageThumbnail`, `JdbcConnection`, `SigleDatasource`, `CreateProperties`, `MailSendTest`, `PingTest`, `SendMailSSL`, `SendMailTLS`, `TestGMailSend`, `TestExec` |
| 파서 시제품 복사본과 그 출력 테스트 | `GliderTagParserTest`, `GliderTagParserMethodTest`, `tagTest` |
| 외부 라이브러리 학습·예제·출력만 하는 테스트 | `GuavaApiTest`, `GsonTest`, `LogPrintTest`, `RegexTest`, `GliderWikiTest`, `Calculator`, `CalculatorTest`, `Operation` |
| 동작하지 않는 Spring 컨텍스트 테스트(`@Ignore`) | `ConfigResourceTest`, `DBConnectionTest`, `MessageUtilTest`, `SessionLocaleResolverTest` |
| 참조 없는 테스트 입력 | `src/test/resources/.../fileexport/{example,kwon,test}.html` |

삭제한 파일 중 일부(`SendMail*`, `TestGMailSend`, `SigleDatasource`, `CreateProperties`)에는 계정 정보가 들어 있었다. 작업 트리에서는 사라졌지만 git 이력에는 남아 있다. 로드맵 10단계(시크릿 분리·키 교체)의 대상이다.

## 빌드 설정
`pom.xml`의 surefire에서 `includes`(`**/*Test.java`만)와 `testFailureIgnore`를 지웠다. 기본 포함 규칙을 쓰고, 테스트가 실패하면 `mvn test`·`mvn package`가 실패한다. 앱 컨테이너(`run.sh`)는 지금처럼 `-DskipTests`로 빌드한다.

## 문서
`04_verify/10_test/README.md` B4 판정 기준(16건, 실패 0), `CLAUDE.md` 테스트 기준선, `README.md` 리팩토링 현황.
