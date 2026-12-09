package com.ltis.taswiki.framework.orm.sql.source;
import org.apache.ibatis.builder.SqlSourceBuilder;
import com.ltis.taswiki.framework.orm.sql.builder.DynamicSqlBuilder;
import com.ltis.taswiki.framework.orm.sql.util.AnnotationUtil;
import com.ltis.taswiki.framework.orm.sql.util.ParserUtil;


/**
 * [옛 구조] 자체 ORM: SELECT SQL 생성기의 부모.
 */
public abstract class SelectSqlSource extends DynamicSqlBuilder {

	public SelectSqlSource(SqlSourceBuilder sqlSourceParser, Class<?> clazz) {
		super(sqlSourceParser);
		staticSql = String.format("SELECT %1$s FROM %2$s ",
				ParserUtil.join(AnnotationUtil.getColumnNames(clazz),", "),
				AnnotationUtil.getTableName(clazz));
	}

}
