package com.ltis.taswiki.framework.orm.sql.builder;
import org.apache.ibatis.builder.SqlSourceBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.SqlSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * [옛 구조] 자체 ORM: 값이 있는 필드로만 조건을 만드는 SQL 생성기의 부모.
 */
public abstract class DynamicSqlBuilder implements SqlSource {

	private static Logger logger = LoggerFactory.getLogger(DynamicSqlBuilder.class);
	
	private SqlSourceBuilder sqlSourceParser;

	protected String staticSql;
	
	public DynamicSqlBuilder(SqlSourceBuilder sqlSourceParser) {
		this.sqlSourceParser = sqlSourceParser;
	}

	public abstract BoundSql getBoundSql(Object parameterObject);
	
	protected BoundSql getBoundSql(String sql, Object parameterObject) {
		SqlSource sqlSource = sqlSourceParser.parse(sql, parameterObject.getClass(), new java.util.HashMap<String, Object>());
		BoundSql boundSql = sqlSource.getBoundSql(parameterObject);
		return boundSql;
	}
	 
	protected void setStaticSql(String sql) {
		this.staticSql = sql;
	}
}
