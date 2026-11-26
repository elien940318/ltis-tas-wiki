# 17. 끝나지 않은 트랜잭션 정리 (위키 저장·회원 정보 수정 등) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-040 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계. 다음은 R-041(비로그인 조회 차단) |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `24-spring-boot`(안전망 필터 등록을 `web.xml`에서 `TasWikiWebConfig`로), `45-admin-member-screens`(엑셀 일괄 등록과 옛 회원·그룹 서비스 삭제) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/03_architecture/17-transaction-leak.md` |
| 검증 기록 | `04_verify/03_architecture/17-transaction-leak.md` |

## 배경
`DataSourceTransactionManager`는 트랜잭션을 시작할 때 DB 연결을 Tomcat 작업 스레드에 묶는다. 커밋이나 롤백 없이 메서드를 빠져나가면 연결이 그 스레드에 계속 묶이고, 같은 스레드가 받은 다음 요청들의 트랜잭션이 거기에 참여한다. 그 요청들은 "성공"을 받지만 커밋되지 않고, 쌓인 쓰기가 행 잠금을 쥔다(R-036 검증 중 확인: 저장한 위키가 재시작 때 사라짐, 다른 스레드의 저장은 `Lock wait timeout`).

## 조사 결과 (2026-11-23)
프로그램 방식(`tx.getTransaction()`)으로 트랜잭션을 여는 곳은 11곳이다.

| 위치 | 커밋·롤백 없이 빠져나가는 경로 | 그 밖의 문제 |
|---|---|---|
| `WikiServiceImpl.addWikiAllContents`(위키 저장) | `DBHandleException`만 잡음. 본문이 없으면 위키 문법 변환 예외를 삼킨 뒤 NPE(131행) | 안쪽에서 롤백하고 `DBHandleException`을 던지면 바깥 `catch`가 **한 번 더 롤백** → `IllegalTransactionStateException`(이미 끝난 트랜잭션)으로 원래 예외가 가려짐 |
| `WikiServiceImpl.addSubWikiAllContents`(하위 위키 저장) | 같음 | 같음 |
| `WikiServiceImpl.modifiedWikiAndSaveRevision`(위키 수정) | 같음 | 같음 |
| `UserProfileServiceImpl.updateUserProfile`(내 정보 수정) | **현재 비밀번호가 틀리면 `return`**, `try` 앞의 조회·NPE(파라미터 누락 등) | 결과가 0이면 롤백한 뒤 커밋을 또 부름 → 예외 → `catch`에서 다시 롤백 |
| `UserProfileServiceImpl.updateAwayUser`, `AdminGroupServiceImpl.insertGroupInfo`·`insertGroupUser`, `AdminUserServiceImpl.insertUser`, `AdminWikiServiceImpl.entityDeleteWiki` | `catch (Exception)`이라 `Exception`이 아닌 `Throwable`(서비스 메서드들이 `throws Throwable`)만 샌다 | — |
| `LoginServiceImpl.registUser`, `AdminUserServiceImpl.approveUser` | 없음(R-033·R-038에서 `Throwable`과 `isCompleted()`로 처리) | — |

- 선언 방식(`@Transactional`)을 쓰는 서비스(공간·게시판·메인)는 프록시가 트랜잭션을 끝내므로 이 유형의 누수가 없다. 다만 스레드에 남은 트랜잭션이 있으면 거기에 참여해서 함께 커밋되지 않는다.
- 내 정보 수정은 사용자가 흔히 하는 동작(비밀번호 오입력)으로 누수가 생긴다. 위키 저장보다 자주 일어날 수 있다.

## 결정
- **원인 수정**: 트랜잭션을 여는 9개 메서드의 본문을 `try { ... } finally { TransactionUtil.rollbackIfActive(tx, status); }`로 감싼다. 어떤 경로로 빠져나가든 끝나지 않은 트랜잭션은 롤백된다. 메서드 안의 `tx.rollback(status)`도 `rollbackIfActive`로 바꿔 두 번 롤백하지 않게 한다. `updateUserProfile`의 커밋은 끝나지 않았을 때만 한다.
  - 본문을 다시 들여쓰지 않는다(바뀐 줄을 줄여 검토하기 쉽게). 감싼 곳에 주석을 단다. 이 서비스들은 5단계 이후 선언 방식으로 옮길 때 정리한다.
- **안전망**: 요청이 끝날 때 스레드에 남은 트랜잭션 자원이 있으면 ERROR 로그(요청 경로 포함)를 남기고 연결을 롤백·반환한 뒤 스레드에서 떼어 내는 필터(`TransactionLeakGuardFilter`)를 둔다. 남은 레거시 코드 어디서 새더라도 다음 요청으로 번지지 않는다. 필터 체인 맨 앞(`web.xml`, `DelegatingFilterProxy`로 루트 컨텍스트의 빈)에 둔다.
- 서비스 동작(성공·실패 응답, 메시지)은 바꾸지 않는다. 위키 문법 변환 예외를 삼키는 코드도 이번에는 두고(실패하면 NPE → 롤백 → 오류 응답), 고치지 않는다.

## 범위
**포함**
- 추가: `framework/util/TransactionUtil`, `framework/filter/TransactionLeakGuardFilter`, 단위 테스트 2개
- 수정: `WikiServiceImpl`(3), `UserProfileServiceImpl`(2), `AdminGroupServiceImpl`(2), `AdminUserServiceImpl.insertUser`, `AdminWikiServiceImpl.entityDeleteWiki`, `web.xml`, `applicationContext-jdbc.xml`(필터 빈)
- 문서: `runtime-architecture.md`(트랜잭션 규칙), `CLAUDE.md`(꼭 지킬 것), 회귀 기준·시나리오

**제외**
- 프로그램 방식을 선언 방식(`@Transactional`)으로 바꾸기 → 5단계(Boot) 이후
- 선언 방식 서비스가 검사 예외(`throws Throwable`)에서 롤백하지 않고 커밋하는 문제(`rollbackFor` 미지정) → 남은 위험으로 기록, 5단계
- 위키 문법 변환 실패를 삼키는 코드, 파라미터 없는 요청의 오류 응답(400 대신 500)

## 완료 기준
- [x] 본문 없는 `POST /wiki/new`, 현재 비밀번호를 틀린 내 정보 수정, 파라미터 없는 내 정보 수정 뒤 `information_schema.innodb_trx`가 비어 있음
- [x] 그 뒤 위키 저장이 성공하고, 앱을 재시작해도 남아 있음(커밋됨)
- [x] 위키 저장 실패의 원래 예외가 `IllegalTransactionStateException`으로 가려지지 않음
- [x] 안전망 필터: 단위 테스트에서 남은 연결을 롤백·반환·분리, 정상 요청에서는 아무것도 하지 않음. 앱 로그에 누수 ERROR 없음(원인 수정 뒤)
- [x] B1, B2, B4(기존 16건 + 새 테스트 실패 0), F2, F5, F7, F9, F10
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B3·B4 | 공통 필터 추가, 서비스 수정 |
| ✅ | F1 | 필터 체인 맨 앞에 필터 추가 |
| ✅ | F2 | 위키 저장·수정·하위 위키 |
| ✅ | F5 | 내 정보 수정·탈퇴 |
| ✅ | F7 | 관리자 회원·그룹 일괄 등록, 위키 삭제 |
| ✅ | F9 | 가입·승인(트랜잭션 서비스) |
| ✅ | F10 | 로그 |
| ⛔ | F3·F4·F6·F8·F11·F12·D | 선언 방식 서비스·업로드·초기 관리자·API·보안 설정·스키마는 바뀌지 않음 |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-040 진행)
- [x] 2. `TransactionUtil`, 서비스 9개 수정
- [x] 3. 안전망 필터, 단위 테스트
- [x] 4. 재현 시나리오로 검증
- [x] 5. sdd 기록, 커밋·푸시

## 검증 방법
`04_verify/03_architecture/17-transaction-leak.md`에 기록한다.
