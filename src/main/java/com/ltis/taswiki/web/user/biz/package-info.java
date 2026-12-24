/**
 * 회원 활동·즐겨찾기·탈퇴: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 회원 활동: 내 즐겨찾기 목록, 공간 가입 신청·초대 상태 바꾸기(수락·취소), 회원 탈퇴 처리. 이 폴더는 그 업무 로직({@code XxxBIZ},
 * {@code @Component})이다. API {@code /api/me/favorites}({@code MeApiController}),
 * {@code /api/space-joins/{idx}}({@code UserApiController}). 탈퇴는 내 정보({@code MyInfoBIZ})가 부른다.</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 본인(회원 번호는 로그인 세션에서). 즐겨찾기
 * 목록은 볼 수 있는 공간 것만. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.user.biz;
