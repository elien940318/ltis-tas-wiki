/**
 * @FileName  : UserProfileController.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 2.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 내 정보 옛 주소
 */
package com.ltis.taswiki.web.user.controller;

import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.user.service.UserConnectionService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;


/**
 * 옛 내 정보 화면 주소. 내 정보는 React(/app/my/...)로 옮겼다(34 즐겨찾기·내 위키, 40 프로필·비밀번호·공간 가입·인맥).
 * 메뉴(we_menu "내 정보")·JSP 링크가 옛 주소를 쓰므로 옮긴 화면으로 보낸다. 활동 내역은 내 위키로 합쳤다(9-3 사용자 결정).
 * 남은 POST /user/addfriend는 JSP 공통 레이아웃의 "인맥추가" 메뉴(default.jsp·tooltip.js)가 쓴다(9-5에서 지움).
 *
 * @author yion
 */
@Controller
public class MyInfoController {

	@Autowired
	private UserConnectionService userConnectionService;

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


	@RequestMapping(value="/user/addfriend", method = RequestMethod.POST)
	public ModelAndView addFiend(@LoginUser MemberSessionVo loginUser,
			HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {


		//TODO 중복된 사용자는 제외하고 저장한다.
		String arrayCheckId = request.getParameter("arrayCheckId");
		Integer weUserIdx = loginUser.getWeUserIdx();


		Map<String, Object> param = new HashMap<String, Object>();

		int result = 0;
		try {

			result = userConnectionService.addWeFriends(arrayCheckId, weUserIdx);

			if(result > 0) {
				param.put("result", "SUCCESS");
				param.put("status", SystemConst.CALL_SUCCESS);
				param.put("rtnResult", result);
				param.put("rtnMsg", "저장되었습니다.");

			} else if(result == -2) {
				//TODOLIST 중복 처리 메시지 변경해야 함 
				param.put("result", "ALREADY");
				param.put("status", SystemConst.CALL_FAIL);
				param.put("rtnResult", -1);
				param.put("rtnMsg", "저장이 되지 않았습니다. 다시 시도 하세요");
			}else {
				param.put("result", "FAIL");
				param.put("status", SystemConst.CALL_FAIL);
				param.put("rtnResult", -1);
				param.put("rtnMsg", "저장이 되지 않았습니다. 다시 시도 하세요");
			}
		} catch (Exception e) {
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
			param.put("rtnResult", -2);
			param.put("rtnMsg", "에러가 발생하였습니다.");
		}

		return new ModelAndView("json_").addObject("param", param);
	}

}
