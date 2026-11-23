/**
 * @FileName  : TagController.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 19.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 태그 클라우드 목록을 출력한다.
 */
package com.ltis.taswiki.web.wiki.keyword.controller;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiTagVo;
import com.ltis.taswiki.web.vo.WikiVo;
import com.ltis.taswiki.web.wiki.keyword.service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;


/**
 * @author yion
 *
 */
@Controller
public class TagController {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private TagService tagService;

	// R-043: 볼 수 없는 공간의 위키는 태그 결과에서 뺀다
	@Autowired
	private SpacePermissionService spacePermissionService;

	/**
	 * 태그 목록을 조회한다.
	 *
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/space/tag", method = RequestMethod.GET)
	public ModelAndView tagCloud(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView)
			throws Throwable {
		// 최근 한달간의 Tag Cloud 목록을 조회한다.
		List<WikiTagVo> tagVoList = tagService.getTagList();

		modelAndView.addObject("tagVoList", tagVoList);
		modelAndView.setViewName("tag/Tag");

		return modelAndView;
	}

	/**
	 * 태그 클릭시 상세 wiki 내역까지 조회한다.
	 *
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/space/tag/{tagName}", method = RequestMethod.GET)
	public ModelAndView tagCloud(@PathVariable("tagName") String tagName, @LoginUser MemberSessionVo loginUser, HttpServletRequest request,
			HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		
		//String queryTagName = new String( tagName.getBytes("ISO-8859-1"),"UTF-8");
		String queryTagName = tagName;
	 	 
	 	logger.debug("#### queryTagName : " +queryTagName);
	 			
		List<WikiVo> wikiList = null;
		List<WeSpace> weSpaceList = null;

		// 최근 한달간의 Tag Cloud 목록을 조회한다.
		List<WikiTagVo> tagVoList = tagService.getTagList();

		wikiList = tagService.createWikiListWithTag(queryTagName);
		Map<Integer, Boolean> viewable = new HashMap<Integer, Boolean>();
		for (Iterator<WikiVo> it = wikiList.iterator(); it.hasNext();) {
			Integer spaceIdx = it.next().getWeSpaceIdx();
			if (!viewable.containsKey(spaceIdx)) {
				viewable.put(spaceIdx, spacePermissionService.canViewSpace(loginUser, spaceIdx));
			}
			if (!viewable.get(spaceIdx)) {
				it.remove();
			}
		}

		weSpaceList = tagService.createSpaceListWithTag(wikiList);

		modelAndView.addObject("tagVoList", tagVoList);
		modelAndView.addObject("wikiList", wikiList);
		modelAndView.addObject("weSpaceList", weSpaceList);
		modelAndView.setViewName("tag/Tag");
		return modelAndView;
	}
}