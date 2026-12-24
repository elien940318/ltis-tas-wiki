/**
 * 공간 만들기·설정·로고·가입 관리: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 공간 만들기·설정(이름·설명·공개 범위·그룹·회원 권한)·로고, 가입 신청 승인·거절, 초대. 이 폴더는 그 업무 로직({@code XxxBIZ},
 * {@code @Component})이다. 화면 {@code pages/SpaceFormPage.tsx}·{@code SpaceMembersPage.tsx}, API
 * {@code POST /api/spaces}, {@code /api/spaces/{idx}/settings}·{@code logo}·{@code joins},
 * {@code /api/space-members/*}({@code SpaceSettingsApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 만들기는 등급 3 이상, 설정·가입 관리는 그
 * 공간의 관리 권한(개설자·등급 9). 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.space.settings.biz;
