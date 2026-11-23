/**
 * @FileName  : SystemController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 30.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 메일 계정설정 ,  로그 조회, 접근 제어, 분류관리, 메뉴 관리
 */
package com.ltis.taswiki.admin;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.framework.util.Base64Coder;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.util.PropertyUtil;
import com.ltis.taswiki.util.SessionUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeAccess;
import com.ltis.taswiki.web.domain.WeMenu;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;


/**
 * @author yion
 *
 */
@Controller
public class SystemController {

	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	
	@Autowired
	private EntityService entityService;

	@RequestMapping(value="/admin/menu", method = RequestMethod.GET)
	public ModelAndView menuManage(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("###TODOLIST 메뉴 관리 추후 다운로드 버전에서 삭제 할 예정 (menuMgr.jsp");

		// 최상단 메뉴 목록을 조회한다.
		WeMenu menuEntity = new WeMenu();
		menuEntity.setWe_use_yn("Y");
		menuEntity.setWe_menu_depth(1);				// 1뎁스
		menuEntity.setWe_menu_type("S");			// 시스템 메뉴만 조회

		List<WeMenu> menuList = entityService.getListEntityOrdered(menuEntity, "we_menu_order_idx");

		logger.debug("menuList : " + menuList.toString());

		modelAndView.addObject("menu", "3");
		modelAndView.addObject("menuCode", "9");
		modelAndView.addObject("menuList" , menuList);
		modelAndView.setViewName("admin/system/menuMgr");
		return modelAndView;
	}


	/**
	 * 사용자 접근 제어
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/filter", method = RequestMethod.GET)
	public String adminFilter(HttpServletRequest request, HttpServletResponse response, ModelMap model) throws Throwable {
		model.addAttribute("menu", "3");
		model.addAttribute("menuCode", "8");
		model.addAttribute("restrictList", entityService.getListEntity(new WeAccess()));

		return "/admin/system/filterMgr";
	}

	@RequestMapping(value="/admin/filter/create", method = RequestMethod.POST)
	public String createFilter(@LoginUser MemberSessionVo loginUser, @RequestParam("targetIp") String targetIp) throws Throwable {
		WeAccess weAccess = new WeAccess(targetIp, loginUser.getWeUserIdx());
		weAccess.setWe_use_yn("Y");
		entityService.insertEntity(weAccess);

		return "redirect:/admin/filter";
	}

	@RequestMapping(value="/admin/filter/delete", method = RequestMethod.POST)
	public String deleteFilter(@LoginUser MemberSessionVo loginUser, @RequestParam("targetIdx") Integer targetIdx) throws Throwable {
		WeAccess weAccess = new WeAccess(targetIdx);
		entityService.deleteEntity(weAccess);

		return "redirect:/admin/filter";
	}
}
