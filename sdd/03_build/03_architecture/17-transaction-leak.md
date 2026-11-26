# 17. 끝나지 않은 트랜잭션 정리 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-040 |
| 이후 변경 | `24-spring-boot`(안전망 필터 등록을 `web.xml`에서 `TasWikiWebConfig`로), `45-admin-member-screens`(엑셀 일괄 등록과 옛 회원·그룹 서비스 삭제) |
| 계획 | `02_plan/03_architecture/17-transaction-leak.md` |
| 검증 | `04_verify/03_architecture/17-transaction-leak.md` |
| 구현일 | 2026-11-23 |

## 추가한 것
| 파일 | 내용 |
|---|---|
| `framework/util/TransactionUtil` | `rollbackIfActive(tx, status)`, `commitIfActive(tx, status)`: 트랜잭션이 끝나지 않았을 때만 롤백·커밋 |
| `framework/filter/TransactionLeakGuardFilter` | `OncePerRequestFilter`. 요청이 끝난 뒤(`finally`) `TransactionSynchronizationManager`에 자원이나 동기화가 남아 있으면 ERROR 로그(`트랜잭션 누수: ... (POST /경로)`)를 남기고 모든 자원을 스레드에서 떼어 낸다. 연결(`ConnectionHolder`)은 `autoCommit`이 꺼져 있으면 롤백 후 켜고 `DataSourceUtils.releaseConnection`으로 풀에 돌려준다. 동기화, 트랜잭션 이름·읽기 전용·격리 수준·활성 표시를 초기화한다. 정상 요청에서는 아무것도 하지 않는다 |
| `applicationContext-jdbc.xml` | `transactionLeakGuardFilter` 빈(`dataSource` 주입) |
| `web.xml` | 같은 이름의 `DelegatingFilterProxy`를 **필터 체인 맨 앞**(`/*`)에. 인코딩·보안·SiteMesh 필터와 서블릿을 모두 감싼다 |
| 테스트 | `TransactionUtilTest`(3), `TransactionLeakGuardFilterTest`(3: 남은 트랜잭션 정리 후 다음 트랜잭션이 새 트랜잭션인지, 정상 요청은 그대로, 예외가 나도 정리). 실제 `DataSourceTransactionManager`와 Mockito `DataSource`·`Connection` |

## 고친 서비스
트랜잭션을 여는 9개 메서드의 본문을 `try { ... } finally { TransactionUtil.rollbackIfActive(tx, status); }`로 감쌌다. 본문은 다시 들여쓰지 않았다(`try { // R-040: ...` 주석). 메서드 안의 `tx.rollback(status)`는 모두 `TransactionUtil.rollbackIfActive(tx, status)`로 바꿨다.

| 클래스 | 메서드 | 고친 경로 |
|---|---|---|
| `WikiServiceImpl` | `addWikiAllContents`(위키 저장), `addSubWikiAllContents`(하위 위키), `modifiedWikiAndSaveRevision`(위키 수정) | `DBHandleException`이 아닌 예외(NPE 등)로 빠져나가는 경로. 안쪽 롤백 뒤 바깥 `catch`의 두 번째 롤백이 `IllegalTransactionStateException`을 내던 것 |
| `UserProfileServiceImpl` | `updateUserProfile`(내 정보 수정) | **현재 비밀번호 오입력 `return`**, `try` 앞의 예외. 결과 0일 때 롤백 뒤 커밋을 또 부르던 것 → `commitIfActive` |
| `UserProfileServiceImpl` | `updateAwayUser`(탈퇴) | `Exception`이 아닌 `Throwable` |
| `AdminGroupServiceImpl` | `insertGroupInfo`, `insertGroupUser`(엑셀 일괄 등록) | 같음 |
| `AdminUserServiceImpl` | `insertUser`(엑셀 일괄 등록) | 같음. `approveUser`는 이미 처리되어 있어 감싸지 않음(롤백 호출만 `rollbackIfActive`로) |
| `AdminWikiServiceImpl` | `entityDeleteWiki`(위키 삭제) | 같음 |

`LoginServiceImpl.registUser`는 R-033에서 이미 `Throwable`과 `isCompleted()`로 처리해서 그대로 뒀다. 서비스의 응답·메시지는 바뀌지 않는다.

## 문서
`runtime-architecture.md`(트랜잭션 절), `CLAUDE.md`(꼭 지킬 것, 테스트 기준선 22건), `sdd/README.md`(기준선), 회귀 기준(F13), 검증 시나리오(F13, B4 판정 22건)
