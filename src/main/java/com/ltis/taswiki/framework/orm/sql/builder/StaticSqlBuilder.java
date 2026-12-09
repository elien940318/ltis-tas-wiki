package com.ltis.taswiki.framework.orm.sql.builder;
import org.apache.ibatis.builder.SqlSourceBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.SqlSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * [옛 구조] 자체 ORM: 모든 컬럼을 쓰는 SQL 생성기(INSERT·UPDATE)의 부모.
 */
public abstract class StaticSqlBuilder implements SqlSource {

	private static Logger logger = LoggerFactory.getLogger(StaticSqlBuilder.class);
	
	private SqlSource sqlSource;
	
	public StaticSqlBuilder() {
		this.sqlSource = null;
	}

	public BoundSql getBoundSql(Object parameterObject) {
		return this.sqlSource.getBoundSql(parameterObject);
	}

	protected void parse(SqlSourceBuilder sqlSourceParser, String sql, Class<?> clazz) {
		this.sqlSource = sqlSourceParser.parse(sql, clazz, new java.util.HashMap<String, Object>());
	}
}
 