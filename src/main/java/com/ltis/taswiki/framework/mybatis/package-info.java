/**
 * MyBatis 공통 부품(자체 ORM DAO의 부모 클래스, 날짜 타입 처리기).
 *
 * <p>하는 일: MyBatis 공통 부품: 자체 ORM DAO({@code EntityDaoImpl})의 부모
 * {@code AutowiredSqlSessionDaoSupport}(mybatis-spring 2는 {@code SqlSessionFactory}를 스스로 주입하지 않는다)와 DATETIME 컬럼을
 * 예전처럼 {@code java.util.Date}로 돌려주는 타입 처리기({@code LegacyDateTimeTypeHandler}).</p>
 *
 * <p>주의: 업무 SQL은 {@code @Mapper} 인터페이스(DEM·DQM)를 쓰고 이 부모 클래스를 새로 상속하지 않는다(R-091).</p>
 */
package com.ltis.taswiki.framework.mybatis;
