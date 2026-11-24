/**
 * @FileName  : GroupController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 30. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 그룹관리, 사용자 관리, 메일 전송, 
 */
package com.ltis.taswiki.admin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.admin.service.AdminGroupService;
import com.ltis.taswiki.admin.service.AdminUserService;
import com.ltis.taswiki.framework.exception.GliderwikiException;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.util.SessionUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeGroupInfo;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MailSendUserVo;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;


/**
 * @author yion
 *
 */
@Controller
public class GroupController {


	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Autowired
	private EntityService entityService;
	
	@Autowired
	private AdminUserService adminUserService;
	
	@Autowired
	private AdminGroupService adminGroupService;
	
	@RequestMapping(value="/admin/group", method = RequestMethod.GET)
	public ModelAndView groupManage(@LoginUser MemberSessionVo loginUser, 
			HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### 그룹 관리 loginUser :" + loginUser.toString());
		
		// 그룹 리스트를 조회한다. 
		List<WeGroupInfo> groupList = adminGroupService.getGroupInfoList();
 		
		logger.debug("userList : " + groupList.toString());
		modelAndView.addObject("menu", "1");
		modelAndView.addObject("menuCode", "2");
		modelAndView.addObject("groupList" , groupList);
		modelAndView.addObject("groupListSize" , groupList.size());
		modelAndView.addObject("adminUserIdx" , loginUser.getWeUserIdx());
		modelAndView.setViewName("admin/group/groupMgr");
		return modelAndView;
	}
	
	@RequestMapping(value="/admin/user", method = { RequestMethod.POST,RequestMethod.GET } )
	public ModelAndView userManage(@ModelAttribute("weUser") WeUser weUser, HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### weUser :  " + weUser.toString());
		
		String awayYn = StringUtil.strNull(request.getParameter("awayYn"));
		String authYn = StringUtil.strNull(request.getParameter("authYn"));
		
		logger.debug("### awayYn :  " + awayYn);
		
		MailSendUserVo mailUserVo = new MailSendUserVo();
		List<MailSendUserVo> mailUserList = null;
		
		
		// 조회 파라미터가 없을 경우는 조회하지 않는다. 
		if(!isParamUser(weUser)) {
			mailUserList = adminUserService.getUserListMailInfo(weUser); 			
		} else {
			weUser.setWe_user_auth_yn(authYn);
			mailUserList = adminUserService.getUserAwayList(weUser, awayYn);
		}
		
		
				
		// 그룹 리스트를 조회한다. 
		List<WeGroupInfo> groupList = adminGroupService.getGroupInfoList();
		
		int mailListSize = 0;
		if(mailUserList != null) {
			mailListSize = mailUserList.size();
		}
		
		int groupListSize = 0;
		
		if(groupList != null) {
			groupListSize = groupList.size();
		}
 				
		modelAndView.addObject("menu", "1");
		modelAndView.addObject("menuCode", "1");
		modelAndView.addObject("groupList" , groupList);
		modelAndView.addObject("groupListSize" , groupListSize);
		modelAndView.addObject("mailUserList" , mailUserList);
		modelAndView.addObject("mailListSize" , mailListSize);
		modelAndView.addObject("weUser" , weUser);
		
		modelAndView.setViewName("admin/group/userMgr");
		return modelAndView;
	}

	
	@RequestMapping(value="/admin/group/adduser", method = RequestMethod.POST)
	public ModelAndView adduser(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		//TODO 중복된 사용자는 제외하고 저장한다. 
		String arrayCheckId = request.getParameter("arrayCheckId");
		String checkGroupIdx = request.getParameter("checkGroupIdx");
		
		if(checkGroupIdx ==  null) {
			throw new GliderwikiException("그룹 사용자를 추가할 수 없습니다. 그룹 순번이 존재 하지 않습니다.");
		}
		
		Map<String, Object> param = new HashMap<String, Object>();
		
		int result = 0;
		try {
			
			result = adminGroupService.arrayInsertGroupUser(arrayCheckId, checkGroupIdx);
			
			if(result > 0) {
				param.put("result", "SUCCESS");
				param.put("status", SystemConst.CALL_SUCCESS);
				param.put("rtnResult", result);
				param.put("rtnMsg", "저장되었습니다.");
				
			} else {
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
	
	/**
	 * 승인 대기 회원을 승인한다. (R-033: 메일 인증 대신 관리자 승인)
	 * 보안 설정(leastLevel(9))과 별도로 여기서도 관리자 등급을 확인한다.
	 * @param loginUser
	 * @param weUserIdx 승인할 회원 번호
	 * @return json_ (result: SUCCESS | FAIL | FORBIDDEN, rtnResult: 바뀐 행 수)
	 */
	@RequestMapping(value="/admin/user/approve", method = RequestMethod.POST)
	public ModelAndView approveUser(@LoginUser MemberSessionVo loginUser, @RequestParam("weUserIdx") Integer weUserIdx,
			HttpServletResponse response) throws Throwable {
		Map<String, Object> param = new HashMap<String, Object>();

		if(loginUser == null || loginUser.getWeGrade() == null || loginUser.getWeGrade() < 9) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			param.put("result", "FORBIDDEN");
			param.put("status", SystemConst.CALL_FAIL);
			param.put("rtnResult", -1);
			param.put("rtnMsg", "권한이 없습니다.");
			return new ModelAndView("json_").addObject("param", param);
		}

		int result = adminUserService.approveUser(weUserIdx, loginUser.getWeUserIdx());
		logger.info("회원 승인 : weUserIdx=" + weUserIdx + ", result=" + result + ", 처리자=" + loginUser.getWeUserIdx());

		if(result == 1) {
			param.put("result", "SUCCESS");
			param.put("status", SystemConst.CALL_SUCCESS);
			param.put("rtnMsg", "승인되었습니다.");
		} else {
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
			param.put("rtnMsg", "승인 대기 중인 회원이 아닙니다.");
		}
		param.put("rtnResult", result);

		return new ModelAndView("json_").addObject("param", param);
	}

	/**
	 * 회원 비밀번호 초기화 (R-034: 비밀번호 찾기(메일) 대신 관리자 초기화). 임시 비밀번호를 응답으로 한 번만 돌려주고
	 * 저장·로그하지 않는다. 회원은 다음 로그인 때 비밀번호를 바꿔야 한다(PasswordChangeRequiredInterceptor).
	 * 보안 설정(/admin/** 등급 9)과 별도로 여기서도 관리자 등급을 확인한다.
	 * @return json_ (result: SUCCESS | FAIL | FORBIDDEN, tempPassword)
	 */
	@RequestMapping(value="/admin/user/resetPassword", method = RequestMethod.POST)
	public ModelAndView resetUserPassword(@LoginUser MemberSessionVo loginUser, @RequestParam("weUserIdx") Integer weUserIdx,
			HttpServletResponse response) throws Throwable {
		Map<String, Object> param = new HashMap<String, Object>();

		if(loginUser == null || loginUser.getWeGrade() == null || loginUser.getWeGrade() < 9) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			param.put("result", "FORBIDDEN");
			param.put("rtnMsg", "권한이 없습니다.");
			return new ModelAndView("json_").addObject("param", param);
		}

		String temporary = adminUserService.resetPassword(weUserIdx);
		// 비밀번호 값은 남기지 않는다(R-024)
		logger.info("비밀번호 초기화 : weUserIdx=" + weUserIdx + ", 결과=" + (temporary != null) + ", 처리자=" + loginUser.getWeUserIdx());

		if(temporary != null) {
			param.put("result", "SUCCESS");
			param.put("tempPassword", temporary);
			param.put("rtnMsg", "비밀번호를 초기화했습니다. 회원은 다음 로그인 때 비밀번호를 바꿔야 합니다.");
		} else {
			param.put("result", "FAIL");
			param.put("rtnMsg", "승인된 회원이 아닙니다.");
		}

		return new ModelAndView("json_").addObject("param", param);
	}

	/**
	 * @param weUser
	 * @return
	 */
	private boolean isParamUser(WeUser weUser) {
		if(StringUtil.strNull(weUser.getWe_user_id()).equals("") 
				&& StringUtil.strNull(weUser.getWe_user_name()).equals("") 
				&& StringUtil.strNull(weUser.getWe_user_nick()).equals("")) {
			return true;
		} else {
			return false;
		}
	}
}
