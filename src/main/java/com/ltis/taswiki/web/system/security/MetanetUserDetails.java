/**
 * @FileName  : MetanetUserDetails.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import java.util.Collection;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;


/**
 * Spring Security 로그인 정보에 로그인 회원(MemberSessionVo)을 담는다.
 *
 * @author bluepoet
 *
 */
public class MetanetUserDetails extends User {

	private static final long serialVersionUID = 1L;
	private MemberSessionVo memberSessionVo;

	public MetanetUserDetails(String username, String password, boolean enabled, boolean accountNonExpired,
			boolean credentialsNonExpired, boolean accountNonLocked, Collection<GrantedAuthority> authorities,
			MemberSessionVo memberSessionVo) {
		super(username, password, enabled, accountNonExpired, credentialsNonExpired, accountNonLocked, authorities);
		this.memberSessionVo = memberSessionVo;
	}

	public MemberSessionVo getMemberSessionVo() {
		return memberSessionVo;
	}
}
