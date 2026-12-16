/**
 * @FileName  : AuthorityType.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 2. 
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.common.biz.dao.vo;

import org.apache.commons.lang.StringUtils;

/**
 * 공간 공개 범위: ALLGROUP(로그인한 모두)·GROUP(지정 그룹)·USER(지정 회원).
 *
 * @author bluepoet
 * 
 */
public enum AuthorityType {
	ALLGROUP("전체사용자허용"), GROUP("그룹선택"), USER("구성원선택");

	private String name;

	AuthorityType(String name) {
		this.name = name;
	}

	public AuthorityType getAuthorityType(String name) {
		AuthorityType[] types = values();
		for (AuthorityType type : types) {
			if (StringUtils.equals(name, type.name)) {
				return type;
			}
		}

		return null;
	}
}
