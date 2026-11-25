/**
 * @FileName  : SpaceController.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 3.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.space.controller;

import javax.annotation.Resource;

import com.ltis.taswiki.web.domain.FavorityType;
import com.ltis.taswiki.web.domain.WebConstant;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;


/**
 * 옛 공간 화면 주소. 공간 화면은 React(/app/spaces/...)로 옮겼다(35 보기, 36 관리).
 * 메뉴(we_menu)·JSP 링크·위키 저장 뒤 이동 주소가 옛 주소를 쓰므로 옮긴 화면으로 보낸다.
 * 남은 AJAX 두 개는 대시보드 JSP가 쓴다(9-3에서 옮김).
 *
 * @author bluepoet
 */
@Controller
@RequestMapping(value = "/space")
public class SpaceController {

	@Resource(name = "commonService")
	private CommonService commonService;

	// R-043: 공간 권한의 서버 판정
	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;


	@RequestMapping(value = "", method = RequestMethod.GET)
	public String list() {
		return "redirect:/app/spaces";
	}

	@RequestMapping(value = "/main/{spaceIdx}", method = RequestMethod.GET)
	public String main(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx;
	}

	@RequestMapping(value = "/entryList", method = RequestMethod.GET)
	public String entryList() {
		return "redirect:/app/spaces?scope=joined";
	}

	@RequestMapping(value = "/openList", method = RequestMethod.GET)
	public String openList() {
		return "redirect:/app/spaces?scope=owned";
	}

	@RequestMapping(value = "/{spaceIdx}", method = RequestMethod.GET)
	public String show(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/info";
	}

	// 36-space-manage-screens: 공간 만들기·설정·가입 관리
	@RequestMapping(value = "/form", method = RequestMethod.GET)
	public String createForm() {
		return "redirect:/app/spaces/new";
	}

	@RequestMapping(value = "/{spaceIdx}/form", method = RequestMethod.GET)
	public String updateForm(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/settings";
	}

	@RequestMapping(value = "/joinManage/{spaceIdx}", method = RequestMethod.GET)
	public String joinManage(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/members";
	}

	/** 대시보드 JSP의 즐겨찾기 별 */
	@RequestMapping(value = "/addFavorite", method = RequestMethod.POST)
	@ResponseBody
	public int addFavorite(@LoginUser MemberSessionVo loginUser, @RequestParam(value = "favoriteType") FavorityType type,
			@RequestParam(value = "spaceIdx") int spaceIdx,@RequestParam(value = "wikiIdx", required=false) int wikiIdx) throws Throwable {
		if (type == FavorityType.WIKI && wikiIdx > 0) {
			spaceIdx = spacePermissionService.spaceOfWiki(wikiIdx);
		}
		spacePermissionService.requireView(loginUser, spaceIdx);
		int result = commonService.addFavorite(loginUser.getWeUserIdx(), type, spaceIdx, wikiIdx);

		return result;
	}

	/** 대시보드 JSP의 공간 링크 조회 권한 확인 */
	@RequestMapping(value = "/checkSearchSpaceInfo", method = RequestMethod.POST)
	@ResponseBody
	public WebConstant checkSearchSpaceInfo(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "spaceIdx") int spaceIdx) throws Throwable {
		// R-043: 화면이 보낸 공개 설정 값(authorityType)을 믿지 않고 공간의 실제 설정으로 판정한다
		return spacePermissionService.canView(loginUser, spacePermissionService.getSpace(spaceIdx)) ? WebConstant.SUCCESS : WebConstant.FAIL;
	}
}
