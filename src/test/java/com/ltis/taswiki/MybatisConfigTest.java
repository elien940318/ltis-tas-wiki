package com.ltis.taswiki;

import static org.junit.Assert.assertTrue;

import java.io.InputStream;

import org.apache.ibatis.builder.xml.XMLConfigBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.Test;

/**
 * MyBatis 설정(mybatis-config.xml)과 거기 등록한 매퍼 XML이 DB 없이 모두 읽히는지 검사한다(R-091 91).
 *
 * 별칭·resultType·네임스페이스 오류는 원래 앱을 띄울 때(sqlSessionFactory)에만 드러났다. 별칭은 대소문자를 가리지 않고 찾는다.
 */
public class MybatisConfigTest {

	@Test
	public void 설정과_매퍼_XML이_모두_읽힌다() throws Exception {
		try (InputStream in = Resources.getResourceAsStream("spring/mybatis/mybatis-config.xml")) {
			Configuration config = new XMLConfigBuilder(in).parse();
			assertTrue("매퍼 문장이 없다", config.getMappedStatementNames().size() > 100);
			assertTrue("viewableSpace 조각이 없다", config.getSqlFragments().containsKey("CommonSQL.viewableSpace"));
		}
	}
}
