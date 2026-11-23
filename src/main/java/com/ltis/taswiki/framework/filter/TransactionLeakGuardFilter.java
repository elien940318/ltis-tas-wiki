package com.ltis.taswiki.framework.filter;

import java.io.IOException;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 요청이 끝났는데 작업 스레드에 트랜잭션 자원이 남아 있으면 정리하는 안전망 (R-040).
 *
 * 프로그램 방식 트랜잭션이 커밋·롤백 없이 끝나면 DB 연결이 스레드에 묶인 채 남고, 같은 스레드가 받은
 * 다음 요청들이 그 트랜잭션에 참여해서 커밋되지 않는다. 이 필터는 그런 자원을 발견하면 ERROR 로그를 남기고
 * 연결을 롤백·반환한 뒤 스레드에서 떼어 낸다. 정상 요청에서는 아무것도 하지 않는다.
 * 원인은 각 서비스에서 고친다(TransactionUtil). 이 필터는 놓친 곳이 다음 요청으로 번지지 않게 막는다.
 *
 * web.xml에서 DelegatingFilterProxy로 루트 컨텍스트의 빈(applicationContext-jdbc.xml)을 쓴다.
 */
public class TransactionLeakGuardFilter extends OncePerRequestFilter {

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private DataSource dataSource;

	public void setDataSource(DataSource dataSource) {
		this.dataSource = dataSource;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		try {
			filterChain.doFilter(request, response);
		} finally {
			cleanUp(request.getMethod() + " " + request.getRequestURI());
		}
	}

	/** 현재 스레드에 남은 트랜잭션 자원을 정리한다. 정리한 것이 있으면 true */
	boolean cleanUp(String requestLabel) {
		Map<Object, Object> resources = TransactionSynchronizationManager.getResourceMap();
		boolean synchronizationActive = TransactionSynchronizationManager.isSynchronizationActive();
		if (resources.isEmpty() && !synchronizationActive) {
			return false;
		}

		logger.error("트랜잭션 누수: 요청이 끝났는데 스레드에 트랜잭션 자원이 남아 정리합니다 ({}). 자원 {}개, 동기화 {}",
				new Object[] { requestLabel, resources.size(), synchronizationActive });

		List<Object> keys = new ArrayList<Object>(resources.keySet());
		for (Object key : keys) {
			Object value = TransactionSynchronizationManager.unbindResourceIfPossible(key);
			if (value instanceof ConnectionHolder) {
				releaseConnection((ConnectionHolder) value, key);
			}
		}
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
		TransactionSynchronizationManager.setCurrentTransactionName(null);
		TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
		TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(null);
		TransactionSynchronizationManager.setActualTransactionActive(false);
		return true;
	}

	private void releaseConnection(ConnectionHolder holder, Object key) {
		Connection con;
		try {
			con = holder.getConnection();
		} catch (IllegalStateException e) {
			return; // 연결이 없는 홀더
		}
		try {
			if (!con.getAutoCommit()) {
				con.rollback();
				con.setAutoCommit(true);
			}
		} catch (Exception e) {
			logger.error("트랜잭션 누수 정리: 롤백 실패", e);
		} finally {
			DataSource ds = (key instanceof DataSource) ? (DataSource) key : dataSource;
			DataSourceUtils.releaseConnection(con, ds);
		}
	}
}
