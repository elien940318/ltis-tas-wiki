package com.ltis.taswiki.web.wiki.common.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.framework.exception.GliderwikiException;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.user.service.UserConnectionService;
import com.ltis.taswiki.web.vo.AddFriendVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;


/*
 * 컨트롤러 메소드 prefix 명명규칙
 * 단일건 오브젝트 조회 : getRow + 테이블명 (업무명) +  키조건
 *                   : select + 테이블명 (업무명) +  키조건
 *                   : selectOne + 테이블명 (업무명) +  키조건
 * ex : userInfoVo = loginService.getRowUserInfoById();
 *      userInfoVo = loginService.selectUserInfoById();
 *      userInfoVo = loginService.selectOneUserInfoById();
 *
 * 다건 오브젝트 조회 : getList + 테이블명 (업무명) +  키조건
 * ex : userInfoBeanList = loginService.getListUserInfoById();
 *
 * update, delete, insert 구문은 prefix + 테이블명(업무명) + 키조건으로 작성한다.
 * ex : int result = loginService.insertNewMember();
 *      int result = loginService.updateUserInfoByCustNo()
 *
 * Transaction 처리를 해야 할 경우 prefix 를 tx 로 주고 처리하면 된다.
 *
 * Service 명명 규칙 : 업무명 + Service,  업무명 + ServiceImpl 의 형태로 작성한다.
 * Dao 명명 규칙 : 업무명 + Dao,  업무명 + DaoImpl 의 형태로 작성한다.
 * target = new String( target.getBytes("ISO-8859-1"),"UTF-8");
 */

@Controller
public class CommonController {

	Logger logger = LoggerFactory.getLogger(CommonController.class);


	// 사용자 프로필 조회용
	@Autowired
	private UserConnectionService userConnectionService;


	@Autowired
	private CommonService commonService;



	@RequestMapping(value = "/common/userinfo", method = RequestMethod.GET )
	public ModelAndView userinfo(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		Integer weUserIdx = Integer.parseInt(StringUtil.strNullToSpace(request.getParameter("userIdx"), "0"));
		logger.debug("#### weUserIdx : " + weUserIdx);

		if(weUserIdx == 0) {
			throw new GliderwikiException("사용자 전달값이 올바르지  않습니다.");
		}

		Map<String, Object> param = new HashMap<String, Object>();


		try {
			WeUser userInfo = commonService.getUserInfo(weUserIdx);

			param.put("result", "SUCCESS");
			param.put("status", SystemConst.CALL_SUCCESS);
			param.put("userId", userInfo.getWe_user_id());
			param.put("nick", userInfo.getWe_user_nick());
			param.put("weUserIdx", weUserIdx+"");

		} catch (Exception e) {
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
			param.put("userId", "");
			param.put("nick", "");
			param.put("weUserIdx", weUserIdx+"");
		}

		logger.debug("## param : " + param.toString());

		return new ModelAndView("json_").addObject("param", param);

	}

	@RequestMapping(value="/user/viewProfile", method = RequestMethod.GET)
	public ModelAndView userProfile(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		Integer weUserIdx = Integer.parseInt(StringUtil.strNullToSpace(request.getParameter("weUserIdx"), "0"));

		logger.debug("### weUserIdx : " + weUserIdx);

		Map<String, Object> param = new HashMap<String, Object>();

		// 해당 사용자의 프로필 정보 조회
		List<AddFriendVo> myConnectionList = null;


		try {
			myConnectionList = userConnectionService.getConnectionToMe(weUserIdx);

			WeUser weUser = null;			// 타겟 사용자 기본정보
			WeProfile weProfile = null;		// 타겟 사용자 프로필 정보

			weUser = commonService.getUserInfo(weUserIdx);					// 회원 기본 정보 조회
			weProfile = commonService.getUserProfileInfo(weUserIdx);		// 회원 프로파일 정보 조회
			String lastVisitDate = weProfile.getWe_visit_date().toString();
			
			logger.debug("### lastVisitDate : " + lastVisitDate);
			
			
			param.put("result", "SUCCESS");
			param.put("status", SystemConst.CALL_SUCCESS);
			param.put("connectionListSize", myConnectionList.size()+"");
			param.put("weProfile", weProfile);
			param.put("weUser", weUser);
			param.put("lastVisitDate", lastVisitDate);
			param.put("weUserIdx", weUserIdx+"");

		} catch (Exception e) {
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
			param.put("connectionListSize", "");
			param.put("weProfile", null);
			param.put("weUser", null);
			param.put("weUserIdx", weUserIdx+"");
		}

		return new ModelAndView("json_").addObject("param", param);
	}


} 