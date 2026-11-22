# 09. 단위 테스트 정리 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-013 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (2026-11-22) |
| 작성일 | 2026-11-22 |
| 근거 | 기준선 `00-refactoring-baseline.md` 7장 "테스트" 항목, 사용자 요청(Maven·패키지 변경 후 테스트 정리) |
| 구현 기록 | `03_build/10_test/09-test-cleanup.md` |
| 검증 기록 | `04_verify/10_test/09-test-cleanup.md` |

## 배경
`src/test`에는 Java 파일 33개가 있지만 의미 있는 자동 테스트는 적다. `mvn test` 기준선은 30건 실행, 실패 2건(예제 `CalculatorTest`), Skipped 4건이고, 실패를 무시하도록(`testFailureIgnore`) 설정해 두었다. 앞으로 4·5단계(Spring 5, Boot)에서 회귀를 잡으려면 **"실패 0건, 실패하면 빌드가 멈춤"** 상태가 먼저 필요하다.

## 조사 결과 (2026-11-22)
| 분류 | 파일 | 처리 |
|---|---|---|
| 앱 코드를 검증하는 테스트 (assert·verify 있음) | `GliderwikiExceptionTest`, `GliderWikiFunctionsTest`, `RequestManagerTest`, `CommonServiceTest`, `SpaceServiceTest`, `WikiControllerTest`, `WikiServiceTest` | **유지.** 테스트 대상 클래스와 같은 패키지로 옮긴다(`com.ltis.taswiki.mock.*` → `com.ltis.taswiki.<대상 패키지>`) |
| 출력만 하는 테스트지만 대상이 중요함 | `SecretKeyPBECipherTest` (비밀번호 암호화. 개인 이메일·비밀번호 같은 값으로 암호문을 출력만 함) | **다시 작성.** 암호화·복호화 왕복과 개발 계정 시드 값의 복호화를 검증한다. 6단계(BCrypt 일괄 전환)가 이 복호화에 의존한다 |
| 테스트가 아닌 실행 프로그램 (`main`) | `ImageThumbnail`, `JdbcConnection`, `SigleDatasource`, `CreateProperties`, `MailSendTest`, `PingTest`, `SendMailSSL`, `SendMailTLS`, `TestGMailSend`, `TestExec` | 삭제. 외부 메일·DB·네트워크에 접속하거나 명령을 실행한다. 일부는 계정 정보가 들어 있다 |
| 파서 시제품 복사본 | `GliderTagParserTest`, `GliderTagParserMethodTest`(실제 파서의 2012년 사본, `@Test` 없음), 이를 쓰는 `tagTest`(출력만) | 삭제 |
| 외부 라이브러리 학습·예제 | `GuavaApiTest`, `GsonTest`, `LogPrintTest`, `RegexTest`(앱에 없는 정규식), `GliderWikiTest`(출력만), `Calculator`·`CalculatorTest`·`Operation`(실패하는 예제) | 삭제 |
| 동작하지 않는 Spring 컨텍스트 테스트 (`@Ignore`) | `ConfigResourceTest`, `DBConnectionTest`, `MessageUtilTest`, `SessionLocaleResolverTest` | 삭제. 존재하지 않는 설정 경로(`classpath:/spring/applicationContext-*.xml`)를 가리켜서 켜도 실행되지 않는다 |
| 테스트 입력 HTML 3개 (`src/test/resources/.../fileexport`) | 참조하는 테스트 없음 | 삭제 |

## 범위
**포함**: 위 표의 처리, `GliderWikiFunctionsTest.changeDateFormat`에 assert 추가(출력만 하던 것), `pom.xml`의 surefire에서 `testFailureIgnore`와 `includes` 제한 제거(실패하면 빌드 실패), 검증 문서의 B4 기준선 갱신.
**제외**: 새 기능 테스트 추가(위키 파서 특성 테스트는 8단계 변환기 작업에서 만든다), 테스트 라이브러리 업그레이드(JUnit 4.10·Mockito 1.8.5는 4단계에서), DB가 필요한 통합 테스트.

## 완료 기준
- [x] `mvn test`: 실패 0, 오류 0, Skipped 0. 실패하면 빌드가 실패한다(일부러 실패하는 assert로 확인 후 되돌림)
- [x] `src/test`에 `main` 메서드, 외부 접속, `@Ignore`가 없다(B3)
- [x] 남은 테스트가 대상 클래스와 같은 패키지에 있다
- [x] B1 빌드, B2 기동(앱 코드는 바뀌지 않음)
- [x] 줄바꿈이 바뀐 파일 없음
- [x] 배포 환경이 없으므로 배포하지 않는다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B3, B4 | 테스트 코드와 surefire 설정이 바뀜 |
| ✅ | B2 | `pom.xml`이 바뀜 |
| ⛔ | S·F·D | `src/main`은 바뀌지 않음 |

## 실행 체크리스트
- [x] 1. 테스트 파일 분류
- [x] 2. 삭제·이동, `SecretKeyPBECipherTest` 다시 작성
- [x] 3. surefire 설정 변경
- [x] 4. 검증 (B1~B4, 실패 시 빌드 중단 확인)
- [x] 5. 문서 갱신, sdd 기록, 커밋·푸시

## 현재 메모
- JUnit 4.10에 들어 있는 Hamcrest 1.1에는 `isEmptyString()`이 없어서 길이 검사로 바꿨다.
- 테스트 수는 30 → 16. 테스트 대상 패키지로 옮기면서 `mock` 패키지가 없어졌다.

## 검증 방법
`04_verify/10_test/09-test-cleanup.md`에 기록한다.
