package com.ltis.taswiki.framework.mybatis;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.support.SqlSessionDaoSupport;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * DAO 공통 부모. {@code SqlSessionFactory}를 자동 주입한다.
 * mybatis-spring 1.0은 {@link SqlSessionDaoSupport}가 스스로 자동 주입했지만 1.2부터는 하지 않는다(R-015).
 * DAO는 이 클래스를 상속하고 {@code getSqlSession()}을 그대로 쓴다.
 */
public abstract class AutowiredSqlSessionDaoSupport extends SqlSessionDaoSupport {

	@Override
	@Autowired
	public void setSqlSessionFactory(SqlSessionFactory sqlSessionFactory) {
		super.setSqlSessionFactory(sqlSessionFactory);
	}
}
