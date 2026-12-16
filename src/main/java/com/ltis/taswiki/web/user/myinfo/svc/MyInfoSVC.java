package com.ltis.taswiki.web.user.myinfo.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.io.IOException;
import java.util.Map;
import com.ltis.taswiki.web.user.myinfo.svc.impl.MyInfoSVCImpl;

/**
 * 내 정보 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 MyInfoSVCImpl, 업무 로직은 MyInfoBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface MyInfoSVC {

	Map<String, Object> profile(int userIdx);

	/** 이름·닉네임(1~30자)·사이트(100자). 다른 회원의 닉네임이면 409. 세션의 이름·닉네임도 바꾼다 */
	void updateProfile(MemberSessionVo user, String name, String nick, String site);

	/** 사진 저장: real/profile/{회원}/{새 이름}. 원본·작은 그림 칸을 같은 파일로 */
	String savePhoto(int userIdx, String fileName, byte[] bytes) throws IOException;

	/** 기본 그림으로(파일은 남는다) */
	void deletePhoto(int userIdx);

	/** 옛 POST /user/password와 같은 규칙. 틀리면 400. 바꾸면 세션의 초기화 표시를 지운다(R-034) */
	void changePassword(MemberSessionVo user, String currentPassword, String newPassword) throws Throwable;

	/** 비밀번호가 맞으면 탈퇴 처리(옛 /user/awayUser와 같은 처리). 틀리면 400. 로그아웃은 컨트롤러가 한다 */
	void away(MemberSessionVo user, String password) throws Throwable;

	Map<String, Object> spaceJoins(int userIdx);

	/**
	 * 인맥 추가(POST /api/friends, 옛 WikiFunctionBIZ.addUserFriend를 옮김). 결과 문장을 돌려준다(옛 응답과 같은 200 + 문장).
	 * 지운 인맥(N)이면 그 행을 다시 켠다(옛 로직은 다시 추가할 수 없었다, 40 검증에서 찾음). 포인트는 처음 추가할 때만(옛 동작).
	 */
	String addFriend(int userIdx, Integer targetIdx) throws Throwable;

	Map<String, Object> friends(int userIdx);
}
