# 09. 단위 테스트 정리 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-013 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/09-test-cleanup.md` |
| 날짜 | 2026-11-22 |
| 환경 | `07-maven`과 같음 (앱 이미지 `ltis-tas-wiki-dev-app`) |
| 배포 | **배포하지 않음** (DEV/PROD 환경 없음) |

## 회귀 범위
B1, B2, B3, B4. `src/main`은 바뀌지 않아 S·F·D는 제외했다.

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| B4 | `mvn test` | ✅ | `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`. 클래스 8개 모두 새 패키지에서 실행 |
| B4 | 실패 시 빌드 중단 | ✅ | `GliderWikiFunctionsTest`의 기대값을 일부러 `2026.11.23`으로 바꾸고 실행 → `Tests run: 16, Failures: 1`, `BUILD FAILURE`, exit 1. 다시 `2026.11.22`로 되돌림 |
| B3 | `src/test` 정리 상태 | ✅ | `void main` 0, `@Ignore` 0, 외부 접속(`Transport`, `DriverManager`, `Runtime.getRuntime`, `new URL(`) 0, `taswiki.mock` 참조 0 |
| B1 | `mvn -q package` (테스트 포함) | ✅ | exit 0 |
| B2 | 앱 재기동 | ✅ | `initialization completed` 3줄, `SEVERE` 0, `/` 200 |
| — | 줄바꿈 | ✅ | 이동한 테스트는 CRLF 유지. 다시 쓴 `SecretKeyPBECipherTest`도 CRLF로 저장 |

### 명령
```bash
docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test | grep -E "Tests run:|BUILD"
grep -rl 'void main' src/test; grep -rl '@Ignore' src/test; grep -rlE 'Transport|DriverManager|Runtime.getRuntime|new URL\(' src/test
```

## 남은 위험
- 테스트 수는 줄었지만(30 → 16) 지운 것은 assert가 없거나, 실행되지 않거나, 앱 코드를 검증하지 않는 것들이었다. 남은 테스트도 컨트롤러·서비스 일부의 Mockito 단위 테스트뿐이라 **자동 테스트가 보호하는 범위는 여전히 좁다.** 4·5단계(Spring 5, Boot)에서는 curl 시나리오(`04_verify/10_test/README.md`)가 주된 회귀 수단이다.
- 위키 파서(`GliderTagParser`)를 검증하는 테스트가 없다. 8단계(마크다운 변환기)를 시작할 때 기존 태그 27종의 특성 테스트를 먼저 만드는 것이 좋다.
- `SecretKeyPBECipherTest`는 `PBEWithMD5AndDES`를 쓰는 JDK에 의존한다(JDK 8에서 확인). 4단계에서 JDK 11로 올릴 때 이 테스트로 복호화 호환을 확인할 수 있다.
