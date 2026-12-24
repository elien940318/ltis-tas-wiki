/**
 * 공간 게시판: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 공간 게시판: 글 목록·읽기·쓰기·고치기·지우기와 댓글. 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면
 * {@code pages/BoardPages.tsx}·{@code components/CommentThread.tsx}, API
 * {@code /api/spaces/{idx}/posts/**}({@code SpaceBoardApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 읽기·쓰기는 그 공간의 조회 권한,
 * 고치기·지우기는 작성자·공간 개설자·등급 9. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.space.board.biz;
