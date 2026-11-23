package com.ltis.taswiki.framework.util;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

/**
 * 프로그램 방식 트랜잭션(tx.getTransaction()) 도우미 (R-040).
 *
 * 프로그램 방식으로 트랜잭션을 연 메서드는 본문을 try/finally로 감싸고 finally에서 rollbackIfActive를 부른다.
 * 커밋이나 롤백 없이 빠져나가면 DB 연결이 Tomcat 작업 스레드에 묶인 채 남고, 같은 스레드의 다음 요청들이
 * 그 트랜잭션에 참여해서 커밋되지 않는다(저장 유실, 행 잠금).
 */
public final class TransactionUtil {

	private TransactionUtil() {
	}

	/**
	 * 트랜잭션이 아직 끝나지 않았을 때만 롤백한다. 이미 커밋·롤백한 트랜잭션을 다시 롤백하면
	 * IllegalTransactionStateException이 나서 원래 예외가 가려진다.
	 */
	public static void rollbackIfActive(PlatformTransactionManager tx, TransactionStatus status) {
		if (status != null && !status.isCompleted()) {
			tx.rollback(status);
		}
	}

	/** 트랜잭션이 아직 끝나지 않았을 때만 커밋한다 */
	public static void commitIfActive(PlatformTransactionManager tx, TransactionStatus status) {
		if (status != null && !status.isCompleted()) {
			tx.commit(status);
		}
	}
}
