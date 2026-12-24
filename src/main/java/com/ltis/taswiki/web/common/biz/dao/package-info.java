/**
 * 여러 기능이 함께 쓰는 테이블 매퍼(DEM, 테이블 하나의 등록·수정·삭제·키 조회). SQL은 resources 같은 경로의 같은 이름 XML, 공통 조각은 CommonSQL.xml (R-092).
 *
 * <p>하는 일: 여러 기능이 함께 쓰는 테이블 매퍼({@code WeXxxDEM}, 테이블 하나의 등록·수정·삭제·키 조회. 예:
 * {@code WeWikiDEM}·{@code WeSpaceDEM}·{@code WeUserDEM})와 여러 매퍼가 쓰는 SQL 조각 {@code CommonSQL.xml}(볼 수 있는 공간 조건
 * {@code CommonSQL.viewableSpace}).</p>
 *
 * <p>규칙: BIZ만 부른다. SQL은 resources의 같은 경로·같은 이름 XML이다. 문서 형식·삭제 기록
 * 컬럼({@code WE_WIKI_FORMAT}·{@code WE_DEL_USER}·{@code WE_DEL_DATE})과 템플릿 형식은 자체 ORM 엔티티가 아니라 이
 * 매퍼({@code WeWikiDEM}·{@code WeTemplateDEM})에서만 다룬다(R-016). 그룹 행으로 권한을 볼 때는 {@code WE_USE_YN = 'Y'}도 본다(R-068).</p>
 */
package com.ltis.taswiki.web.common.biz.dao;
