/**
 * [옛 구조] 자체 ORM: @Table·@Column 엔티티로 SQL을 만들어 MyBatis로 실행한다. 새 코드는 MyBatis 매퍼를 쓴다.
 *
 * <p>하는 일: 자체 ORM의 입구({@code EntityManager}): 엔티티 클래스를 받아 넣기·고치기·지우기·조회 SQL을 만들고 MyBatis로 실행한다. 하위 패키지에 어노테이션·SQL
 * 생성기·도우미가 있다.</p>
 *
 * <p>주의: 자체 ORM은 원본에서 온 장치로, {@code @Table}·{@code @Column} 엔티티의 모든 컬럼을 INSERT·UPDATE한다. 그래서 엔티티에 없는
 * 컬럼({@code WE_WIKI_FORMAT} 등)은 매퍼에서만 다룬다. 새 코드는 쓰지 않고 MyBatis 매퍼(DEM·DQM)를 쓴다.</p>
 */
package com.ltis.taswiki.framework.orm.sql;
