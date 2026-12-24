/**
 * [옛 구조] 자체 ORM 엔티티 공통 서비스(엔티티 하나 읽기 getRowEntity 등).
 *
 * <p>하는 일: 자체 ORM 엔티티 공통 서비스({@code EntityService}: 엔티티 하나 읽기 {@code getRowEntity}, 넣기·고치기 등). 옛 방식이 남은 BIZ가 부른다.</p>
 *
 * <p>주의: 자체 ORM은 원본에서 온 장치로, {@code @Table}·{@code @Column} 엔티티의 모든 컬럼을 INSERT·UPDATE한다. 그래서 엔티티에 없는
 * 컬럼({@code WE_WIKI_FORMAT} 등)은 매퍼에서만 다룬다. 새 코드는 쓰지 않고 MyBatis 매퍼(DEM·DQM)를 쓴다.</p>
 */
package com.ltis.taswiki.web.common.service;
