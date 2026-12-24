/**
 * 관리자 첫 화면·공간·위키·키워드·게시판 관리: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 관리자 첫 화면(현황 수)과 공간·위키·키워드·게시판 관리: 공간 정보 고치기·지우기, 위키 찾기·상태 바꾸기·여러 개 지우기·삭제 이력, 태그 지우기, 모든 공간의 게시글 보기. 이
 * 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면 {@code pages/AdminPages.tsx}, API
 * {@code /api/admin/overview}·{@code spaces}·{@code wikis}·{@code keywords}·{@code posts}({@code AdminContentApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 등급 9만(보안 설정과 컨트롤러 양쪽에서 검사).
 * 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.admin.content.biz;
