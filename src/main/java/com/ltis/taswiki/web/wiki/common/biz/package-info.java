/**
 * 즐겨찾기·인맥·임시 첨부·포인트 등 공통 업무: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 여러 기능이 함께 쓰는 업무: 공간·위키 즐겨찾기 추가·삭제, 인맥 삭제, 저장 전 임시 첨부, 활동 포인트. 이 폴더는 그 업무 로직({@code XxxBIZ},
 * {@code @Component})이다. API {@code /api/favorites/**}·{@code /api/friends}({@code UserApiController}) 등. 다른
 * BIZ도 부른다.</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 즐겨찾기는 그 공간·위키의 조회 권한, 인맥은
 * 본인. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.wiki.common.biz;
