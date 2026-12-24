/**
 * 컨트롤러 인자 @LoginUser에 로그인 회원을 넣는 부품.
 *
 * <p>하는 일: 컨트롤러 인자에 {@code @LoginUser}를 붙이면 로그인 회원({@code MemberSessionVo})을 넣어
 * 준다({@code LoginUserWebArgumentResolver}). 비로그인이면 손님 값({@code isGuest()})이다.</p>
 *
 * <p>규칙: REST API는 회원 번호를 요청 값으로 받지 않고 이것으로 받는다(R-022).</p>
 */
package com.ltis.taswiki.web.system.argumentresolver;
