package com.ltis.taswiki.web.login.dao;

import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 로그인 조회 매퍼(DQM): 아이디로 세션 정보, 비밀번호 저장 값(R-018).
 * SQL은 {@code sql/LoginDQM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface LoginDQM {

	MemberSessionVo getRowWeUserById(WeUser weUser);

	String getLoginPassword(String userId);
}
