/**
 * 첫 화면 통계와 방문 수: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 로그인 화면·관리자 첫 화면에 보이는 통계(위키 수·태그 수 등)와 방문 수(오늘·전체, {@code VisitCounter}). 이 폴더는 그 업무 로직({@code XxxBIZ},
 * {@code @Component})이다. {@code AccountBIZ}(로그인 화면 통계)와 {@code AdminContentBIZ}(관리자 첫 화면)가 부른다. 이 기능만의 화면·API는
 * 없다.</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 부르는 쪽의 권한을 따른다. 트랜잭션은 직접 열지
 * 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.main.biz;
