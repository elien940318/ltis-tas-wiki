package com.ltis.taswiki.framework.util;

import static org.mockito.Mockito.*;

import org.junit.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

/**
 * R-040: 끝나지 않은 트랜잭션만 롤백·커밋한다.
 */
public class TransactionUtilTest {

	@Test
	public void 끝나지_않은_트랜잭션은_롤백한다() {
		PlatformTransactionManager tx = mock(PlatformTransactionManager.class);
		TransactionStatus status = mock(TransactionStatus.class);
		when(status.isCompleted()).thenReturn(false);

		TransactionUtil.rollbackIfActive(tx, status);

		verify(tx).rollback(status);
	}

	@Test
	public void 이미_끝난_트랜잭션은_다시_롤백하지_않는다() {
		PlatformTransactionManager tx = mock(PlatformTransactionManager.class);
		TransactionStatus status = mock(TransactionStatus.class);
		when(status.isCompleted()).thenReturn(true);

		TransactionUtil.rollbackIfActive(tx, status);
		TransactionUtil.commitIfActive(tx, status);

		verify(tx, never()).rollback(status);
		verify(tx, never()).commit(status);
	}

	@Test
	public void 상태가_없으면_아무것도_하지_않는다() {
		PlatformTransactionManager tx = mock(PlatformTransactionManager.class);

		TransactionUtil.rollbackIfActive(tx, null);
		TransactionUtil.commitIfActive(tx, null);

		verifyZeroInteractions(tx);
	}
}
