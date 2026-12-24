/**
 * [옛 구조] 자체 ORM 엔티티 공통 DAO.
 *
 * <p>하는 일: 자체 ORM 엔티티의 넣기·고치기·지우기·조회 DAO({@code EntityDao}·{@code EntityDaoImpl}).
 * {@code framework.orm.sql.EntityManager}로 SQL을 만들어 실행한다.</p>
 *
 * <p>주의: 자체 ORM은 원본에서 온 장치로, {@code @Table}·{@code @Column} 엔티티의 모든 컬럼을 INSERT·UPDATE한다. 그래서 엔티티에 없는
 * 컬럼({@code WE_WIKI_FORMAT} 등)은 매퍼에서만 다룬다. 새 코드는 쓰지 않고 MyBatis 매퍼(DEM·DQM)를 쓴다.</p>
 */
package com.ltis.taswiki.web.common.dao;
