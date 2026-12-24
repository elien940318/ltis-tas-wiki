/**
 * 위키 이동: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 위키 이동: 다른 문서 아래나 공간 맨 위로, 하위 글을 함께 옮기고 즐겨찾기·알림 행의 공간도 바꾼다. 이 폴더는 그 업무 로직({@code XxxBIZ},
 * {@code @Component})이다. 화면 {@code components/WikiMoveDialog.tsx}, API
 * {@code /api/wikis/{idx}/move/**}({@code WikiMoveApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 원래 공간과 옮길 공간의 수정 권한 + (처음 쓴
 * 사람, 등급 9, 또는 원래 공간이 자기가 관리하는 그룹의 공간인 등급 3·8). 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.wiki.move.biz;
