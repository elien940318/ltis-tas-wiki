package com.ltis.taswiki.framework.mybatis;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.support.SqlSessionDaoSupport;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * [옛 구조] 자체 ORM DAO({@code EntityDaoImpl})의 부모. {@code SqlSessionFactory}를 자동 주입한다.
 * mybatis-spring 1.0은 {@link SqlSessionDaoSupport}가 스스로 자동 주입했지만 1.2부터는 하지 않는다(R-015).
 * 다른 DAO는 R-091 89에서 모두 {@code @Mapper} 인터페이스(DEM·DQM)로 바뀌었다. 새 코드는 이 클래스를 상속하지 않고 매퍼를 만든다.
 */
public abstract class AutowiredSqlSessionDaoSupport extends SqlSessionDaoSupport {

	@Override
	@Autowired
	public void setSqlSessionFactory(SqlSessionFactory sqlSessionFactory) {
		super.setSqlSessionFactory(sqlSessionFactory);
	}
}
