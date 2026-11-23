package com.ltis.taswiki.framework.mybatis;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

/**
 * DATETIME 컬럼을 예전처럼 java.sql.Timestamp(java.util.Date)로 돌려준다 (R-015 5단계).
 *
 * MySQL 커넥터 8(8.0.23+)은 DATETIME을 java.time.LocalDateTime으로 알려 주고, MyBatis는 결과를 HashMap으로 받는 쿼리에서
 * 그 타입 그대로 담는다. 화면(JSP fmt:formatDate)과 코드는 java.util.Date를 기대해서 변환 오류가 났다
 * (커넥터 5.1은 Timestamp였다). mybatis-config.xml에서 javaType LocalDateTime에 등록한다.
 * 도메인 클래스에는 LocalDateTime 필드가 없다(Date·String).
 */
public class LegacyDateTimeTypeHandler extends BaseTypeHandler<Object> {

	@Override
	public void setNonNullParameter(PreparedStatement ps, int i, Object parameter, JdbcType jdbcType) throws SQLException {
		if (parameter instanceof LocalDateTime) {
			ps.setTimestamp(i, Timestamp.valueOf((LocalDateTime) parameter));
		} else {
			ps.setObject(i, parameter);
		}
	}

	@Override
	public Object getNullableResult(ResultSet rs, String columnName) throws SQLException {
		return rs.getTimestamp(columnName);
	}

	@Override
	public Object getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
		return rs.getTimestamp(columnIndex);
	}

	@Override
	public Object getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
		return cs.getTimestamp(columnIndex);
	}
}
