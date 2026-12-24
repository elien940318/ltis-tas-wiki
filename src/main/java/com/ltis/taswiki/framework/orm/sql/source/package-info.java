/**
 * [옛 구조] 자체 ORM의 SQL 종류별 생성기(INSERT·UPDATE·DELETE·SELECT·COUNT).
 *
 * <p>하는 일: SQL 종류별 생성기: INSERT·UPDATE(모든 컬럼)·DELETE·SELECT 하나·SELECT 목록·COUNT.</p>
 *
 * <p>주의: 자체 ORM은 원본에서 온 장치로, {@code @Table}·{@code @Column} 엔티티의 모든 컬럼을 INSERT·UPDATE한다. 그래서 엔티티에 없는
 * 컬럼({@code WE_WIKI_FORMAT} 등)은 매퍼에서만 다룬다. 새 코드는 쓰지 않고 MyBatis 매퍼(DEM·DQM)를 쓴다.</p>
 */
package com.ltis.taswiki.framework.orm.sql.source;
