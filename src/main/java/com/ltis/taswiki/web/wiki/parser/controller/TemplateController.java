/**
 * @FileName  : TemplateController.java
 * @Project   : NightHawk
 * @Date      : 2012. 10. 26. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.parser.controller;

import java.io.FileOutputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;


import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.framework.exception.ResourceNotFoundException;
import com.ltis.taswiki.framework.exception.SpaceAccessDeniedException;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.util.GliderTagParser;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WePoint;
import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeTemplate;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.JsonResponse;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.JsonResponse.ResponseStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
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
public class TemplateController {

	
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@SuppressWarnings("rawtypes")
	@Autowired
	private EntityService entityService;

	// R-043: 등급 판정(isAdmin)
	@Autowired
	private SpacePermissionService spacePermissionService;
	
	
	/**
	 * 템플릿 화면은 React(34-wiki-list-screens, R-019 9-1). 옛 주소는 메뉴(we_menu)가 쓰므로 남겨 이동시킨다.
	 * 옛 템플릿(GLIDER)은 사내 구축 때 변환기가 마크다운으로 바꾼다(R-017).
	 */
	@RequestMapping(value = "/template", method = RequestMethod.GET)
	public String newForm() {
		return "redirect:/app/templates/new";
	}

	@RequestMapping(value = "/template/list", method = RequestMethod.GET)
	public String templateList() {
		return "redirect:/app/templates";
	}

	@RequestMapping(value = "/template/view/{weTemplateIdx}", method = RequestMethod.GET)
	public String view(@PathVariable("weTemplateIdx") Integer weTemplateIdx) {
		return "redirect:/app/templates/" + weTemplateIdx;
	}

	
	/**
	 * 템플릿을 저장한다. 
	 * @param loginUser
	 * @param weTag
	 * @param wikiForm
	 * @param request
	 * @return
	 * @throws Throwable
	 */
	@ResponseBody
	@SuppressWarnings("unchecked")
	@RequestMapping(value = "/template/new/save", method = RequestMethod.POST)
	public JsonResponse save(@LoginUser MemberSessionVo loginUser, @ModelAttribute WeWiki wikiForm, HttpServletRequest request) throws Throwable {
		JsonResponse res = new JsonResponse();
		JsonResponse.ResultStatusInfo result = new JsonResponse.ResultStatusInfo();
		
		
		GliderTagParser gtp = new GliderTagParser();

		logger.debug("####### getWe_wiki_text() : {}", wikiForm.getWe_wiki_text());

		Map<String, Object> resultMap = null;
		try {
			resultMap = gtp.getHtml(wikiForm.getWe_wiki_text());
		} catch (Exception e) {
			e.printStackTrace();
		}	
		
		WeTemplate domain = new WeTemplate();
		
		domain.setWe_ins_date(new Date());
		domain.setWe_ins_user(loginUser.getWeUserIdx());
		domain.setWe_template_name(wikiForm.getWe_wiki_title());
		domain.setWe_template_type("MARKUP");
		domain.setWe_template_text(wikiForm.getWe_wiki_text());
		//domain.setWe_template_markup(resultMap.get("htmltag").toString().replaceAll("\r\n", "\r\n<br class=\"br\"/>\r\n"));
		domain.setWe_template_markup(resultMap.get("htmltag").toString());
		domain.setWe_use_yn("Y");
		
		logger.debug("#####################################");
		logger.debug("htmltag : {}", resultMap.get("htmltag").toString());
		logger.debug("#####################################");
		
		try {
			entityService.insertEntity(domain);
			
			result.setMessage("템플릿이 저장되었습니다.");
			result.setRedirectUrl("/template/list");
			res.setStatus(ResponseStatus.SUCCESS);

		} catch (DBHandleException e) {
			// TODOLIST Exception 발생시 에러로그 저장

			logger.debug("### DBHandleException : " + e.getCause());
			logger.debug("### DBHandleException : " + e.getMessage());
			logger.debug("### DBHandleException : " + e.getStatus());

			result.setErrorMsg(e.getMessage());
			result.setMessage("에러가 발생 하였습니다.");
			res.setStatus(ResponseStatus.FAIL);
		}

		res.setResponse(result);

		return res;
	}
	
	
	
	@SuppressWarnings("unchecked")
	@RequestMapping(value = "/template/delete/{weTemplateIdx}", method = RequestMethod.POST)
	@ResponseBody
	public JsonResponse deleteTemplate(@LoginUser MemberSessionVo loginUser, @PathVariable("weTemplateIdx") Integer weTemplateIdx, Model model) throws Throwable {
		
		// 템플릿 정보 조회
		WeTemplate temp = new WeTemplate();
		temp.setWe_use_yn("Y");
		temp.setWe_template_idx(weTemplateIdx);
		
		WeTemplate domain = (WeTemplate) entityService.getRowEntity(temp);
		// R-043: 템플릿은 작성자와 등급 9만 지운다(전에는 번호만 알면 누구나)
		if (domain == null) {
			throw new ResourceNotFoundException(WeTemplate.class, weTemplateIdx);
		}
		if (!spacePermissionService.isAdmin(loginUser) && (domain.getWe_ins_user() == null || !domain.getWe_ins_user().equals(loginUser.getWeUserIdx()))) {
			throw new SpaceAccessDeniedException("템플릿 작성자가 아님: template=" + weTemplateIdx + ", user=" + loginUser.getWeUserIdx());
		}
		domain.setWe_use_yn("N");

		JsonResponse res = new JsonResponse();
		
		
		try {
			entityService.updateEntity(domain);
			res.setResult(1);
		} catch (Exception e) {
			res.setResult(-1);
			e.printStackTrace();
		}
		
		return res;
	}
	
	/**
	 * 위키 페이지 작성시 템플릿을 불러온다. 
	 * @param weTemplateIdx
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/template/call/{weTemplateIdx}", method = RequestMethod.GET)
	@ResponseBody
	public JsonResponse callTemplate(@PathVariable("weTemplateIdx") Integer weTemplateIdx 
			                       , HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		JsonResponse res = new JsonResponse();
		
		WeTemplate domain = new WeTemplate();
		domain.setWe_template_idx(weTemplateIdx);
		domain.setWe_use_yn("Y");
		
		WeTemplate rtnObj = (WeTemplate) entityService.getRowEntity(domain);

		try {
					    
		    res.setResult(rtnObj.getWe_template_text());
			res.setStatus(ResponseStatus.SUCCESS);
		} catch (Exception e) {
			res.setResult("");
			res.setStatus(ResponseStatus.FAIL);
			e.printStackTrace();
		}
		
		logger.debug("#### res : " + res.getResult().toString());
		return res;
		
	}

}
