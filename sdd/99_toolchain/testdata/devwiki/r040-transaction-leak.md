<!--
title: [개선 보고서] R-040 트랜잭션 누수로 다른 사용자의 저장이 사라지던 문제
tags: 개선보고서, R-040, 3단계, 버그, 트랜잭션
by: admin
stage: s03
req: R-040
summary: 오류 경로에서 끝나지 않은 트랜잭션이 작업 스레드에 남아 다음 사용자의 저장이 커밋되지 않던 것을 try/finally와 감시 필터로
-->
# [개선 보고서] R-040 트랜잭션 누수로 다른 사용자의 저장이 사라지던 문제

| 항목 | 내용 |
|---|---|
| 요구사항 | R-040 (2026-11-23) |
| 단계 | 3단계 |
| 커밋 | `4c92e7a` |
| 작업 기록 | `sdd/*/03_architecture/17-transaction-leak.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
가끔 위키를 저장했는데 다시 열면 없었다. 같은 시간에 다른 사람이 내 정보 수정에서 현재 비밀번호를 틀렸을 때였다.
### 원인
- 서비스가 프로그램 방식 트랜잭션(`tx.getTransaction()`)을 열고, 일부 경로(비밀번호 오입력 `return`, NPE 등)에서 커밋·롤백 없이 빠져나갔다.
- 연결과 트랜잭션이 Tomcat 작업 스레드에 남았고, 그 스레드가 다음 요청(다른 사용자의 저장)을 받으면 그 트랜잭션 안에서 실행된 뒤 끝내 커밋되지 않았다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 다른 사람의 오류 때문에 내 저장이 사라지지 않길 원한다.
- 개발자로서, 누수가 생기면 로그로 바로 알고 싶다.

```mermaid
sequenceDiagram
  participant A as 사용자 A(내 정보)
  participant T as 작업 스레드 7
  participant B as 사용자 B(위키 저장)
  A->>T: 트랜잭션 시작
  T-->>A: 비밀번호 틀림 return(커밋·롤백 없음)
  Note over T: 트랜잭션이 스레드에 남음
  B->>T: 위키 저장(남은 트랜잭션 안)
  T-->>B: 성공 응답
  Note over B: 커밋되지 않아 저장이 사라짐
```

## 3. 수용 기준
- 트랜잭션을 여는 9개 메서드가 어떤 경로로 나가도 롤백·커밋된다.
- 요청이 끝났는데 트랜잭션이 남아 있으면 `트랜잭션 누수` ERROR 로그를 남기고 스레드에서 떼어 낸다.

## 4. 검증 시나리오
1. 계정 A로 내 정보에서 현재 비밀번호를 틀리게 저장 → 계정 B로 위키 저장 → 다시 열면 있다.
2. 앱 로그에 `트랜잭션 누수`가 없다.

## 5. 기능 명세 및 설계
**개선 전** (`UserProfileServiceImpl.updateUserProfile` 요지)
```java
TransactionStatus status = tx.getTransaction(new DefaultTransactionDefinition());
if (password.equals(weUser.getWe_user_pwd())) { ... } else {
    return rtnObject;          // 커밋·롤백 없이 빠져나감
}
```
**개선 후**
```java
try { // R-040: 본문을 try/finally로 감쌈
    ...
    TransactionUtil.commitIfActive(tx, status);
} finally {
    // 어떤 경로로 빠져나가든 끝나지 않은 트랜잭션은 롤백한다 (R-040)
    TransactionUtil.rollbackIfActive(tx, status);
}
```
- 안전망: `TransactionLeakGuardFilter`(필터 체인 맨 앞)가 요청 끝에 남은 자원을 검사한다.
- 규칙: 새 코드는 선언 방식(`@Transactional`), 프로그램 방식은 `try/finally`(CLAUDE.md).

## 6. 성능 목표 및 성공 지표
- 요청마다 남은 자원 검사(메모리 조회)만 더해짐. 지표: 누수 로그 0, 테스트 16 → 22건(`TransactionUtilTest` 3, `TransactionLeakGuardFilterTest` 3).

## 7. 관련 산출물
- `runtime-architecture.md` 트랜잭션 절, `CLAUDE.md`, 회귀 F13
