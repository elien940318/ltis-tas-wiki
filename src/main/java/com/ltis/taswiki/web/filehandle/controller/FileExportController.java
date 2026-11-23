/**
 * @FileName  : FileExportController.java
 * @Project   : NightHawk
 * @Date      : 2012. 2. 2.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.filehandle.controller;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.framework.util.GliderFileUtils;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;


/**
 * @author bluepoet
 *
 */

@Controller
@RequestMapping("/exp")
public class FileExportController {
	Logger logger = LoggerFactory.getLogger(FileExportController.class);

	// R-043: 공간 권한의 서버 판정
	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@RequestMapping(value = "/pdf/{wikiIdx}", method = RequestMethod.GET)
	public void exportToPdf(@LoginUser MemberSessionVo loginUser, HttpServletRequest request, HttpServletResponse response,
			@PathVariable("wikiIdx") String wikiIdx) throws Throwable {
		spacePermissionService.requireViewWiki(loginUser, Integer.parseInt(wikiIdx));
		GliderFileUtils fileUtil = new GliderFileUtils();

		fileUtil.htmlToPdfExport(request, response, wikiIdx);
	}

}
