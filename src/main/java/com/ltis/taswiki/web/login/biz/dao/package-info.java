/**
 * 로그인 회원 조회·가입 저장·비밀번호 변경: 매퍼 인터페이스(DQM·DEM). SQL은 resources 같은 경로의 같은 이름 XML (R-092).
 *
 * <p>하는 일: 로그인할 때 회원 읽기(Spring Security의 {@code MetanetUserDetailService}가 부름), 가입 저장, 비밀번호 저장 값 읽기·변경, 마지막 방문 시각.
 * 이 폴더는 그 기능의 MyBatis 매퍼 인터페이스({@code @Mapper})다. 업무 이름 {@code XxxDQM}은 조회만, 테이블 이름 {@code WeXxxDEM}은 테이블 하나의
 * 등록·수정·삭제와 키 조회다.</p>
 *
 * <p>규칙: BIZ만 부른다. SQL은 {@code src/main/resources}의 같은 경로·같은 이름 XML(namespace = 인터페이스 전체 이름, id = 메서드 이름)에 두고
 * {@code mybatis-config.xml}에 등록한다. 여러 기능이 쓰는 테이블 DEM은 {@code web.common.biz.dao}에 둔다. 여러 공간을 가로지르는 목록에는
 * {@code CommonSQL.viewableSpace} 조각을 넣고, 결과를 HashMap으로 받으면 파생 테이블 컬럼에 별칭을 붙인다.</p>
 */
package com.ltis.taswiki.web.login.biz.dao;
