package com.ltis.taswiki.web.login.account.biz.dao;

import org.apache.ibatis.annotations.Mapper;

/**
 * 회원 가입 조회 매퍼(DQM): 아이디·별명 중복 확인.
 * SQL은 {@code AccountDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface AccountDQM {

	int idTaken(String userId);

	int nickTaken(String nick);
}
