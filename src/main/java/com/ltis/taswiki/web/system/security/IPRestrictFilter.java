/**
 * @FileName  : IPRestrictFilter.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 27.
 * @작성자      : @author bluepoet

 * @변경이력    : 46-admin-system-screens(2026-11-26) 판정 주소를 X-Forwarded-For 헤더가 아니라 서버의 접속 주소(request.getRemoteAddr())로.
 *               프록시 뒤라면 Spring Boot 설정(server.forward-headers-strategy=native, 환경 변수 TASWIKI_FORWARD_HEADERS)으로
 *               믿을 프록시에서 온 헤더만 Tomcat이 접속 주소에 반영한다. 차단 목록은 RestrictIpService가 메모리에 둔다
 * @프로그램 설명 : 특정 IP의 사용자의 접근을 금지하는 필터
 */
package com.ltis.taswiki.web.system.security;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ltis.taswiki.web.wiki.common.service.RestrictIpService;

/**
 * 접근 제어(IP 차단) 목록에 있는 주소의 요청을 막는 필터.
 *
 * 특정 IP의 사용자의 접근을 금지하는 필터임
 *
 * @author bluepoet
 */
public class IPRestrictFilter extends OncePerRequestFilter {
	private static final Logger logger = LoggerFactory.getLogger(IPRestrictFilter.class);

	private RestrictIpService restrictIpService;
	private String targetRole;

	public void setRestrictIpService(RestrictIpService restrictIpService) {
		this.restrictIpService = restrictIpService;
	}

	public void setTargetRole(String targetRole) {
		this.targetRole = targetRole;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		// 사용자의 역할을 가져온다.
		final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication != null && targetRole != null) {
			boolean isAllowedRole = false;

			// 로그인유저인지를 확인한다.
			for (GrantedAuthority authority : authentication.getAuthorities()) {
				if (authority.getAuthority().equals(targetRole)) {
					isAllowedRole = true;
					break;
				}
			}

			// 46: 서버가 아는 접속 주소만 본다(요청 헤더는 누구나 바꿔 보낼 수 있다)
			if (isAllowedRole && restrictIpService.isBlocked(request.getRemoteAddr())) {
				logger.info("차단한 IP의 요청을 막음: {}", request.getRemoteAddr());
				throw new AccessDeniedException("접근이 허용되지 않는 IP 주소입니다.");
			}
		} else {
			throw new AccessDeniedException("인증되지 않은 사용자입니다.");
		}

		chain.doFilter(request, response);
	}
}
