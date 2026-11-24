/**
 * @FileName  : LoginController.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 2.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 회원 가입(관리자 승인), 아이디·닉네임 중복 확인, 로그아웃
 */
package com.ltis.taswiki.web.login.controller;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.system.SessionService;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.vo.JsonResponse;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.JsonResponse.ResponseStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;


/**
 * @author yion
 *
 */
@Controller
public class LoginController {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private LoginService loginService;

	@Autowired
	private PasswordService passwordService;

	@Resource(name = "sessionService")
	private SessionService sessionService;
	
	@SuppressWarnings("rawtypes")
	@Autowired
	private EntityService entityService;

		
	/**
	 * 현재 사용안함 - 추후 레이어로 변경 
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/join", method = RequestMethod.GET)
	public ModelAndView join(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### 회원가입 폼 ");
		modelAndView.setViewName("user/login/join");
		return modelAndView;
	}
	
	
	@RequestMapping(value="/checkUesrId", method = RequestMethod.POST)
	@ResponseBody
	public JsonResponse checkUesrId(@RequestParam("userId") String userId) {
		JsonResponse response = new JsonResponse();
		logger.debug("### 중복체크 ");
		logger.debug("### userId :  " + userId);

		// R-034: 허용 문자·길이가 아니면 중복 확인 없이 FAIL(result -1). 아이디는 소문자로 저장·조회한다
		String normalizedId = PasswordService.normalizeUserId(userId);
		if (!PasswordService.isValidUserId(normalizedId)) {
			response.setStatus(ResponseStatus.FAIL);
			response.setResult(-1);
			return response;
		}

		WeUser domain = new WeUser();
		domain.setWe_user_id(normalizedId);

		int checkDupId = 0;
		try {
			checkDupId = entityService.getCountEntity(domain);
		} catch (Throwable e) {
			e.printStackTrace();
		}		
		
		if(checkDupId == 0) {
			response.setStatus(ResponseStatus.SUCCESS);
			response.setResult(checkDupId);
		} else {
			response.setStatus(ResponseStatus.FAIL);
			response.setResult(checkDupId);
		}		
		logger.debug("#### checkDupId response : " + response.toString());
		
		return response;
	}
	
	
	@RequestMapping(value="/checkUesrNick", method = RequestMethod.POST)
	@ResponseBody
	public JsonResponse checkUesrNick(@RequestParam("userNickName") String userNickName) {
		JsonResponse response = new JsonResponse();
		logger.debug("### 중복체크 ");
		logger.debug("### userNickName :  " + userNickName);
		
		WeUser domain = new WeUser();
		domain.setWe_user_nick(userNickName);
		
		int checkDupNick = 0;
		try {
			checkDupNick = entityService.getCountEntity(domain);
		} catch (Throwable e) {
			e.printStackTrace();
		}		
		
		if(checkDupNick == 0) {
			response.setStatus(ResponseStatus.SUCCESS);
			response.setResult(checkDupNick);
		} else {
			response.setStatus(ResponseStatus.FAIL);
			response.setResult(checkDupNick);
		}		
		logger.debug("#### checkDupNick response : " + response.toString());
		
		return response;
	}
	
	


	@RequestMapping(value="/registUser", method = RequestMethod.POST)
	public ModelAndView registUser(@RequestParam(value = "we_user_id") String we_user_id,
			@RequestParam(value = "we_user_name") String we_user_name,
			@RequestParam(value = "we_user_nick") String we_user_nick,
			@RequestParam(value = "we_user_pwd") String we_user_pwd,
			HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### 회원가입 넘어온값 we_user_id: " + we_user_id);
		logger.debug("### 회원가입 넘어온값 we_user_name: " + we_user_name);
		logger.debug("### 회원가입 넘어온값 we_user_nick: " + we_user_nick);
		int rtnResult = 0;
		Map<String, Object> param = new HashMap<String, Object>();

		// R-034: 아이디는 허용 문자(영문·숫자·. _ - @)·4~50자만 검사하고 소문자로 저장한다(형식은 강제하지 않음)
		String userId = PasswordService.normalizeUserId(we_user_id);
		if (!PasswordService.isValidUserId(userId) || !PasswordService.isValidNewPassword(we_user_pwd)) {
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
			param.put("rtnResult", -1);
			return new ModelAndView("json_").addObject("param", param);
		}

		WeUser weUser = new WeUser();
		// 회원 가입 저장. R-018: 비밀번호는 BCrypt 저장 값(전에는 회원별 키 we_user_key로 암호화)
		weUser.setWe_user_pwd(passwordService.encode(we_user_pwd));
		weUser.setWe_user_join_date(new Date());		// 기본값 세팅
		weUser.setWe_user_auth_yn("N");				// 관리자 승인 전 (R-033)
		weUser.setWe_user_id(userId);
		weUser.setWe_user_name(we_user_name);
		weUser.setWe_user_nick(we_user_nick);

		try {
			rtnResult = loginService.registUser(weUser);
			
			param.put("result", "SUCCESS");
			param.put("status", SystemConst.CALL_SUCCESS);
			
		} catch (Exception e) {
			
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
			
			logger.debug("======회원가입 에러", e.getCause());
			e.printStackTrace();
		}

		logger.debug("### 최종 : " + rtnResult);
		param.put("rtnResult", rtnResult);
		
		logger.debug("param : "  +param.toString());
		return new ModelAndView("json_").addObject("param", param);
	}

	
	
}
