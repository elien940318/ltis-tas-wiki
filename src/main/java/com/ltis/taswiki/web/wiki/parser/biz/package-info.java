/**
 * 위키 공감·신고·즐겨찾기: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 위키 공감·신고(포인트 반영)와 위키 즐겨찾기 추가. 패키지 이름({@code parser})은 원본 구조에서 온 것이다(옛 위키 문법 해석기는 없어졌다). 이 폴더는 그 업무
 * 로직({@code XxxBIZ}, {@code @Component})이다. 화면 {@code pages/WikiViewPage.tsx}, API
 * {@code /api/wikis/{idx}/agree}·{@code report}({@code WikiApiController}),
 * {@code /api/wikis/{idx}/favorite}({@code WikiPageApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 그 위키의 조회 권한. 트랜잭션은 직접 열지
 * 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.wiki.parser.biz;
