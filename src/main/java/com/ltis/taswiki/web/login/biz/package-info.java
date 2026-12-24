/**
 * 로그인 회원 조회·가입 저장·비밀번호 변경: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 로그인할 때 회원 읽기(Spring Security의 {@code MetanetUserDetailService}가 부름), 가입 저장, 비밀번호 저장 값 읽기·변경, 마지막 방문 시각.
 * 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 로그인 폼 {@code POST /user/login}(Spring Security), 비밀번호 변경
 * {@code /api/me/password}({@code MyInfoApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 로그인 처리는 비로그인, 비밀번호 변경은 본인.
 * 비밀번호는 {@code PasswordService}로만 만들고 비교하며, 저장 값은 {@code LoginBIZ.getLoginPassword}로 따로 읽고
 * 세션({@code MemberSessionVo})에 담지 않는다(R-018). 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.login.biz;
