/**
 * 위키 목록·검색·키워드: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 여러 공간을 가로지르는 위키 목록: 내 위키, 검색, 키워드(태그)와 태그로 찾기. 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면
 * {@code pages/MyWikisPage.tsx}·{@code SearchPage.tsx}·{@code TagsPage.tsx}, API {@code /api/me/wikis},
 * {@code /api/search/wikis}, {@code /api/tags}, {@code /api/tags/wikis}({@code WikiListApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 로그인. 쿼리마다 볼 수 있는
 * 공간만({@code CommonSQL.viewableSpace}). 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.wiki.list.biz;
