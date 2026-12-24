/**
 * Spring Security 부품: 로그인 인증, 등급별 역할과 leastLevel 표현식, 로그인 성공·실패·로그아웃 처리, 401·403 응답, IP 차단 필터, 자동 로그인 키.
 *
 * <p>하는 일: Spring Security 부품: 로그인
 * 인증({@code MetanetAuthenticationProvider}·{@code UserIdPasswordAuthenticationService}·{@code MetanetUserDetailService}),
 * 등급별 역할({@code MetanetAuthorityType})과 {@code leastLevel(n)} 표현식, 로그인 성공·실패·로그아웃 처리,
 * 401({@code ApiAwareAuthenticationEntryPoint})·403({@code MetanetAccessDeniedHandler}) 응답, IP 차단
 * 필터({@code IPRestrictFilter}), 자동 로그인 키({@code RememberMeKey}).</p>
 *
 * <p>규칙: 경로별 권한은 {@code src/main/resources/spring/security/applicationContext-web-security.xml}에 있고 기본 거부다(R-036).
 * 비로그인으로 열 경로는 {@code /**} 규칙 위에 좁은 규칙부터 적는다. CSRF 보호가 켜져 있다(R-026). 보안 체인 안에서 쓰는 필터는 서블릿 필터 자동 등록을 끈다.</p>
 */
package com.ltis.taswiki.web.system.security;
