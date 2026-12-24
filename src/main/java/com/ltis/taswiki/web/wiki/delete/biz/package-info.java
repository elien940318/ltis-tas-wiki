/**
 * 위키 삭제: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 위키 삭제: 삭제 표시({@code WE_USE_YN = 'N'}, 보호 코드 9, 지운 회원·시각 {@code WE_DEL_USER}·{@code WE_DEL_DATE}), 하위 글 수
 * 확인. 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면 {@code pages/WikiViewPage.tsx}의 삭제 단추, API
 * {@code DELETE /api/wikis/{idx}}({@code WikiApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 그 공간의 수정 권한 + (처음 쓴 사람 또는
 * 등급 3·8·9). 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.wiki.delete.biz;
