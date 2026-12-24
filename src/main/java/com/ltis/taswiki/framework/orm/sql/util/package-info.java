/**
 * [옛 구조] 자체 ORM 도우미(어노테이션 읽기, SQL 조각 잇기, 조회 조건).
 *
 * <p>하는 일: 자체 ORM 도우미: 엔티티의 {@code @Table}·{@code @Column} 정보 읽기({@code AnnotationUtil}), SQL 조각
 * 잇기({@code ParserUtil}), 목록 조회의 조건·정렬 값({@code Search}).</p>
 *
 * <p>주의: 자체 ORM은 원본에서 온 장치로, {@code @Table}·{@code @Column} 엔티티의 모든 컬럼을 INSERT·UPDATE한다. 그래서 엔티티에 없는
 * 컬럼({@code WE_WIKI_FORMAT} 등)은 매퍼에서만 다룬다. 새 코드는 쓰지 않고 MyBatis 매퍼(DEM·DQM)를 쓴다.</p>
 */
package com.ltis.taswiki.framework.orm.sql.util;
