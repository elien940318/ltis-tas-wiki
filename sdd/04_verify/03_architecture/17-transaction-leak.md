# 17. 끝나지 않은 트랜잭션 정리 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-040 |
| 계획 | `02_plan/03_architecture/17-transaction-leak.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 변경 전 상태 (R-036 검증 중, 2026-11-23)
본문 없는 `POST /wiki/new` 두 번 뒤 `information_schema.innodb_trx`에 끝나지 않은 트랜잭션 2개(그중 하나는 행 4개 변경)가 남았다. 이어서 저장한 위키 `r036test`는 SUCCESS를 받았지만 재시작 때 사라졌고, 다른 스레드의 위키 저장은 `Lock wait timeout`으로 실패했다(`04_verify/09_security/16-default-deny.md`).

## 결과
| ID | 방법 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` | ✅ BUILD SUCCESS, **22건**(기존 16 + 새 6) 실패 0 |
| B2 | `docker compose restart app` | ✅ 기동 오류 없음(필터 빈을 찾지 못하면 기동이 실패한다) |
| B3 | 서비스에서 `tx.rollback(status)` 직접 호출 | ✅ 0건(9개 메서드 모두 `rollbackIfActive`와 `finally`) |
| 누수 재현 1 | 일반 사용자로 본문 없는 `POST /wiki/new` 8번(여러 작업 스레드에 걸치도록) | ✅ 404(기존 오류 응답), 열린 트랜잭션 0 |
| 누수 재현 2 | 현재 비밀번호를 틀린 `POST /user/updateUserProfile` 8번 | ✅ `"result":"-3"`(기존 응답), 열린 트랜잭션 0 |
| 누수 재현 3 | 파라미터 없는 `POST /user/updateUserProfile` 8번 | ✅ 열린 트랜잭션 0 |
| 저장 유지 | 위 24번 뒤 관리자·사용자 번갈아 위키 10건 저장 → 앱 재시작 | ✅ SUCCESS 10번, 재시작 전 10건·**재시작 뒤 10건**(커밋됨) |
| 원래 예외 | 실패한 위키 저장의 로그 | ✅ `Caused by: NullPointerException` 8건, `IllegalTransactionStateException` 0건 |
| 안전망 | 앱 로그의 `트랜잭션 누수` | ✅ 0건(원인 수정으로 남는 트랜잭션이 없음). 정리 동작은 단위 테스트로 확인 |
| F1 | 관리자·사용자 로그인 | ✅ 302 |
| F2 | 위키 수정(사용자), 하위 위키 저장(양식의 `we_wiki_depth_idx`·`we_wiki_order_idx` 포함) | ✅ SUCCESS, SUCCESS(1건). 처음 하위 위키 요청은 깊이 값을 빠뜨려 NPE(기존 동작, 열린 트랜잭션은 남지 않음) |
| F5 | 비밀번호 변경·원복, 원복한 비밀번호로 로그인, 내 정보 화면 | ✅ `result:1` 두 번, 302, 200 |
| F7 | 관리자 화면 4개, 위키 삭제 API | ✅ 200, `flag:success` |
| F9 | 가입 → 승인 → 로그인 | ✅ 시험 계정은 삭제 |
| F10 | 시나리오 중 앱 로그 | ✅ 비밀번호·키·SQL 0건 |
| 최종 | 열린 트랜잭션 | ✅ 0 |
| 줄바꿈 | CR 수 = LF 수 | ✅ |

시험 데이터: 위키 `r040save1`~`10`(1은 삭제 상태), 하위 위키 `r040sub`. 개발 DB라 그대로 두었다.

## 남은 위험
- 프로그램 방식 트랜잭션은 그대로다. 새 경로가 생기면 같은 규칙(`try/finally`)을 지켜야 한다. 놓치면 안전망 필터가 다음 요청으로 번지는 것은 막지만, **그 요청 안에서 한 쓰기는 롤백된다**(ERROR 로그로 드러남). 5단계 이후 선언 방식으로 옮긴다.
- 선언 방식(`@Transactional`) 서비스는 검사 예외(`throws Throwable`)에서 롤백하지 않고 커밋한다(`rollbackFor` 미지정). 이번 범위 밖, 5단계.
- 위키 문법 변환 실패를 삼키는 코드, 파라미터가 빠진 요청이 400 대신 404·500을 내는 것은 그대로다.
- 안전망 필터는 한 요청 안에서 생긴 누수만 정리한다. 요청 밖(스케줄러 등)의 스레드는 대상이 아니다(지금 그런 코드는 없음, `@Async`도 동작하지 않음).
