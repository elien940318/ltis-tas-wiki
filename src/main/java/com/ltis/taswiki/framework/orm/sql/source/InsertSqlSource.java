package com.ltis.taswiki.framework.orm.sql.source;
import java.util.List;

import org.apache.ibatis.builder.SqlSourceBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ltis.taswiki.framework.orm.sql.builder.StaticSqlBuilder;
import com.ltis.taswiki.framework.orm.sql.util.AnnotationUtil;
import com.ltis.taswiki.framework.orm.sql.util.ParserUtil;

/**
 * [옛 구조] 자체 ORM: 엔티티의 INSERT SQL(모든 컬럼).
 */
public class InsertSqlSource extends StaticSqlBuilder {

	private static Logger logger = LoggerFactory.getLogger(InsertSqlSource.class);
	
	public InsertSqlSource(SqlSourceBuilder sqlSourceParser, Class<?> clazz) {
		super();
		List<String> columnNames = AnnotationUtil.getNonAutoIncrementColumnNames(clazz);
		String sql = String.format("INSERT INTO %1$s ( %2$s ) VALUES ( %3$s ) ",
				AnnotationUtil.getTableName(clazz),
				ParserUtil.join(columnNames, ","),
				ParserUtil.join(columnNames, "#{%1$s}",","));
		logger.debug(sql);
		
		parse(sqlSourceParser, sql, clazz);
	}

}
