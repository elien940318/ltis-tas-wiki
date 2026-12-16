package com.ltis.taswiki.web.login.biz.dao;

import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 로그인 조회 매퍼(DQM): 아이디로 세션 정보, 비밀번호 저장 값(R-018).
 * SQL은 {@code LoginDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface LoginDQM {

	MemberSessionVo getRowWeUserById(WeUser weUser);

	String getLoginPassword(String userId);
}
