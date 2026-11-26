/**
 * @FileName  : UserProfileController.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 2.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 내 정보 옛 주소
 */
package com.ltis.taswiki.web.user.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;


/**
 * 옛 내 정보 화면 주소. 내 정보는 React(/app/my/...)로 옮겼다(34 즐겨찾기·내 위키, 40 프로필·비밀번호·공간 가입·인맥).
 * 메뉴(we_menu "내 정보")·JSP 링크가 옛 주소를 쓰므로 옮긴 화면으로 보낸다. 활동 내역은 내 위키로 합쳤다(9-3 사용자 결정).
 * JSP 공통 레이아웃의 "인맥추가" 메뉴가 쓰던 POST /user/addfriend는 48에서 지웠다(인맥은 /api/me/friends).
 *
 * @author yion
 */
@Controller
public class MyInfoController {

	@RequestMapping(value = "/user/profile", method = RequestMethod.GET)
	public String profile() {
		return "redirect:/app/my/profile";
	}

	/** 비밀번호 강제 변경 중에도 열린다(PasswordChangeRequiredInterceptor, R-034) */
	@RequestMapping(value = "/user/password", method = RequestMethod.GET)
	public String passwordForm() {
		return "redirect:/app/my/password";
	}

	@RequestMapping(value = "/user/action", method = RequestMethod.GET)
	public String userAction() {
		return "redirect:/app/my/wikis";
	}

	@RequestMapping(value = "/user/favorite", method = RequestMethod.GET)
	public String userFavorite() {
		return "redirect:/app/favorites";
	}

	@RequestMapping(value = "/user/connection", method = RequestMethod.GET)
	public String userConnection() {
		return "redirect:/app/my/friends";
	}

	@RequestMapping(value = "/user/myspace", method = RequestMethod.GET)
	public String userSpace() {
		return "redirect:/app/my/spaces";
	}


}
