package com.ltis.taswiki.framework.orm.sql.source;
import org.apache.ibatis.builder.SqlSourceBuilder;
import com.ltis.taswiki.framework.orm.sql.builder.StaticSqlBuilder;
import com.ltis.taswiki.framework.orm.sql.util.AnnotationUtil;
import com.ltis.taswiki.framework.orm.sql.util.ParserUtil;


/**
 * [옛 구조] 자체 ORM: 엔티티의 UPDATE SQL(모든 컬럼).
 */
public class UpdateSqlSource extends StaticSqlBuilder {

	public UpdateSqlSource(SqlSourceBuilder sqlSourceParser, Class<?> clazz) {
		super();
		String sql = String.format("UPDATE %1$s SET %2$s WHERE %3$s",
				AnnotationUtil.getTableName(clazz),
				ParserUtil.join(AnnotationUtil.getNonPrimaryKeyColumnNames(clazz),"%1$s = #{%1$s}",", "),
				ParserUtil.join(AnnotationUtil.getPrimaryKeyColumnNames(clazz),"%1$s = #{%1$s}"," AND "));
		parse(sqlSourceParser, sql, clazz);
	}

}
