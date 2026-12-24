/**
 * [옛 구조] 자체 ORM의 엔티티 어노테이션(@Table·@Column).
 *
 * <p>하는 일: 엔티티 클래스와 테이블을 잇는 {@code @Table}, 필드와 컬럼을 잇는 {@code @Column}. 엔티티는 {@code web.common.biz.dao.vo}의
 * {@code We*} 클래스들이다.</p>
 *
 * <p>주의: 자체 ORM은 원본에서 온 장치로, {@code @Table}·{@code @Column} 엔티티의 모든 컬럼을 INSERT·UPDATE한다. 그래서 엔티티에 없는
 * 컬럼({@code WE_WIKI_FORMAT} 등)은 매퍼에서만 다룬다. 새 코드는 쓰지 않고 MyBatis 매퍼(DEM·DQM)를 쓴다.</p>
 */
package com.ltis.taswiki.framework.orm.sql.annotation;
