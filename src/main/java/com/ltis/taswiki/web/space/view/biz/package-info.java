/**
 * 공간 목록·공간 메인·위키 트리: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 공간 목록, 공간 메인(위키 트리, 맨 위 문서 단위로 페이지 나눔), 공간 정보, 가입 신청. 이 폴더는 그 업무 로직({@code XxxBIZ},
 * {@code @Component})이다. 화면 {@code pages/SpacesPage.tsx}·{@code SpaceMainPage.tsx}·{@code SpaceInfoPage.tsx},
 * API {@code /api/spaces}, {@code /api/spaces/{idx}}, {@code /wiki-tree},
 * {@code /join-requests}({@code SpaceApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 그 공간의 조회 권한. 목록은 볼 수 있는
 * 공간만. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.space.view.biz;
