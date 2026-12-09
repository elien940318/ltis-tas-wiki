/**
 * @FileName  : MetanetUserDetailService.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import java.util.ArrayList;
import java.util.Collection;

import com.ltis.taswiki.framework.exception.MetanetException;
import com.ltis.taswiki.web.domain.AuthorityType;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;


/**
 * 아이디로 회원을 읽어 등급별 보안 역할을 붙인 로그인 정보를 만든다.
 *
 * @author bluepoet
 *
 */
public class MetanetUserDetailService implements UserDetailsService {
	private LoginService loginService;

	public void setLoginService(LoginService loginService) {
		this.loginService = loginService;
	}

	@Override
	public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException, DataAccessException {
		MemberSessionVo result;
		String storedPassword;

		try {
			result = loginService.getRowWeUserById(userId);
			// R-018: 비밀번호 칸에 저장 값({bcrypt}…)을 넣는다. 자동 로그인 쿠키 서명에 들어가서 비밀번호를 바꾸면 쿠키가 무효가 된다.
			// 전에는 모든 회원이 상수 "PASSWORD"라 키만 알면 쿠키를 위조할 수 있었다. 로그인 뒤 세션의 인증 객체에서는 Spring Security가 지운다
			storedPassword = (result == null) ? null : loginService.getLoginPassword(result.getWeUserId());
		} catch (Throwable e) {
			throw new MetanetException("로그인한 회원정보 가져오는 도중 오류발생!", e);
		}

		if(result != null) {
			//최종방문일 업데이트 추가
			loginService.updateLastVisitDate(result.getWeUserIdx());

			return new MetanetUserDetails(result.getWeUserId(), storedPassword == null ? "" : storedPassword,
					true, true, true, true, createAuthorities(result), result);
		}

		// 자동 로그인 쿠키의 회원이 없어진 경우 등. null을 돌려주면 remember-me 처리에서 NPE가 난다
		throw new UsernameNotFoundException("회원 정보가 없습니다");
	}

	/**
	 * 조회한 사용자 데이터를 활용해 권한을 정의한다.
	 *
	 * @param user
	 * @return
	 */
	public Collection<GrantedAuthority> createAuthorities(MemberSessionVo loginUser) {
		Collection<GrantedAuthority> authorities = new ArrayList<GrantedAuthority>();

		//로그인한 경우에 ROLE_USER권한 기본적으로 부여
		authorities.add(new SimpleGrantedAuthority(MetanetAuthorityType.ROLE_USER.name()));

		//공간관리자 권한 부여
		if(loginUser.getWeGrade() == 3) {
			authorities.add(new SimpleGrantedAuthority(MetanetAuthorityType.ROLE_SPACE_ADMIN.name()));
		}

		//운영관리자 권한 부여
		if(loginUser.getWeGrade() == 8) {
			authorities.add(new SimpleGrantedAuthority(MetanetAuthorityType.ROLE_MANAGER.name()));
		}

		//슈퍼관리자 권한 부여
		if(loginUser.getWeGrade() == 9) {
			authorities.add(new SimpleGrantedAuthority(MetanetAuthorityType.ROLE_SUPER_ADMIN.name()));
		}

		return authorities;
	}

}
