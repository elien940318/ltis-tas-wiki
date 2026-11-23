package com.ltis.taswiki.framework.filter;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import java.sql.Connection;

import javax.sql.DataSource;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * R-040: 요청이 끝났는데 스레드에 남은 트랜잭션을 정리하는 안전망.
 */
public class TransactionLeakGuardFilterTest {

	private DataSource dataSource;
	private Connection connection;
	private DataSourceTransactionManager tx;
	private TransactionLeakGuardFilter filter;

	@Before
	public void setUp() throws Exception {
		dataSource = mock(DataSource.class);
		connection = mock(Connection.class);
		when(dataSource.getConnection()).thenReturn(connection);
		// 트랜잭션 시작 때는 autoCommit=true(→ false로 바꿈), 정리할 때는 false
		when(connection.getAutoCommit()).thenReturn(true, false);

		tx = new DataSourceTransactionManager(dataSource);
		filter = new TransactionLeakGuardFilter();
		filter.setDataSource(dataSource);
	}

	@After
	public void tearDown() {
		// 다른 테스트에 영향이 없도록
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clear();
		}
		for (Object key : TransactionSynchronizationManager.getResourceMap().keySet().toArray()) {
			TransactionSynchronizationManager.unbindResource(key);
		}
	}

	@Test
	public void 커밋_롤백_없이_끝난_트랜잭션을_정리한다() throws Exception {
		// 서비스가 트랜잭션을 열고 끝내지 않은 상황을 흉내 낸다
		MockFilterChain leakingChain = new MockFilterChain() {
			@Override
			public void doFilter(javax.servlet.ServletRequest request, javax.servlet.ServletResponse response) {
				tx.getTransaction(new DefaultTransactionDefinition());
			}
		};

		filter.doFilter(new MockHttpServletRequest("POST", "/wiki/new"), new MockHttpServletResponse(), leakingChain);

		assertTrue("스레드에서 자원을 떼어 냄", TransactionSynchronizationManager.getResourceMap().isEmpty());
		assertFalse("동기화 정리", TransactionSynchronizationManager.isSynchronizationActive());
		verify(connection).rollback();
		verify(connection).setAutoCommit(true);
		verify(connection).close();

		// 정리한 뒤 같은 스레드의 다음 트랜잭션은 새 트랜잭션이어야 한다(남은 것에 참여하지 않음)
		when(connection.getAutoCommit()).thenReturn(true);
		TransactionStatus next = tx.getTransaction(new DefaultTransactionDefinition());
		assertTrue(next.isNewTransaction());
		tx.rollback(next);
	}

	@Test
	public void 정상_요청에서는_아무것도_하지_않는다() throws Exception {
		MockFilterChain chain = new MockFilterChain();

		filter.doFilter(new MockHttpServletRequest("GET", "/"), new MockHttpServletResponse(), chain);

		assertNotNull("다음 필터로 넘김", chain.getRequest());
		assertFalse(filter.cleanUp("확인"));
		verifyZeroInteractions(dataSource);
	}

	@Test
	public void 요청_처리_중_예외가_나도_정리한다() throws Exception {
		MockFilterChain failingChain = new MockFilterChain() {
			@Override
			public void doFilter(javax.servlet.ServletRequest request, javax.servlet.ServletResponse response) {
				tx.getTransaction(new DefaultTransactionDefinition());
				throw new IllegalStateException("서비스 오류");
			}
		};

		try {
			filter.doFilter(new MockHttpServletRequest("POST", "/user/updateUserProfile"), new MockHttpServletResponse(),
					failingChain);
			fail("예외는 그대로 전달되어야 한다");
		} catch (IllegalStateException expected) {
			// 기대한 예외
		}

		assertTrue(TransactionSynchronizationManager.getResourceMap().isEmpty());
		verify(connection).rollback();
		verify(connection).close();
	}
}
