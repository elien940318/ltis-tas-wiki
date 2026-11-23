/**
 * @FileName  : BoardController.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 14.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.space.controller;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;

import com.ltis.taswiki.framework.exception.GliderwikiException;
import com.ltis.taswiki.framework.exception.ResourceNotFoundException;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.util.PageNavigation;
import com.ltis.taswiki.util.RequestManager;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeBbs;
import com.ltis.taswiki.web.domain.WeBbsComment;
import com.ltis.taswiki.web.space.service.BoardService;
import com.ltis.taswiki.web.space.service.SpaceService;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.SpaceInfoVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;


/**
 * @author bluepoet
 *
 */
@Controller
@RequestMapping(value = "/space/{spaceIdx}/board")
public class BoardController {
	private static int BLOCK_LIST = 10;
	private static int BLOCK_PAGE = 10;

	Logger logger = LoggerFactory.getLogger(this.getClass());

	
	@Resource(name = "boardService")
	private BoardService boardService;

	@Resource(name = "spaceService")
	private SpaceService spaceService;
	
	@Autowired
	private EntityService entityService;
	
	@Autowired
	private CommonService commonService;
	
	@Autowired
	private RequestManager requestManager;

	// R-043: 공간 권한의 서버 판정
	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	/** 글·댓글의 수정·삭제: 작성자, 등급 9, 공간 개설자 */
	private void requireAuthorOrManager(MemberSessionVo loginUser, Integer insUser, int spaceIdx) throws Throwable {
		if (insUser != null && insUser.equals(loginUser.getWeUserIdx())) {
			return;
		}
		spacePermissionService.requireManage(loginUser, spaceIdx);
	}

	@RequestMapping(value = "", method = RequestMethod.GET)
	public String list(HttpServletRequest request, @PathVariable("spaceIdx") Integer spaceIdx, @LoginUser MemberSessionVo loginUser, ModelMap model) throws Throwable {
		spacePermissionService.requireView(loginUser, spaceIdx);
		int nowPage = 1;

		//현재 페이지값 세팅
		if(request.getParameter("page") != null) {
			nowPage = Integer.parseInt(request.getParameter("page"));

			if(nowPage < 1) {
				nowPage = 1;
			}
		}

		int totalCount = boardService.getArticleTotalCount(spaceIdx);
		PageNavigation pageNav = new PageNavigation(nowPage, totalCount, BLOCK_LIST, BLOCK_PAGE);

		// 메뉴에서 필요함 
		SpaceInfoVo spaceInfoVo = spaceService.getSpaceInfo(spaceIdx); 

		model.addAttribute("spaceInfo", spaceInfoVo);	
		model.addAttribute("spaceIdx", spaceIdx);
		// 페이징 관련 뷰에게 넘길 값을 지정한다
		model.addAttribute("pageIsPrev",	pageNav.isPrevPage());	// 이전페이지 블록의 존재유무
		model.addAttribute("pageIsNext",	pageNav.isNextPage());	// 다음페이지 블록의 존재유무
		model.addAttribute("pageStart",		pageNav.getStartPage());// 시작페이지 번호
		model.addAttribute("pageEnd",		pageNav.getEndPage());	// 종료페이지 번호
		model.addAttribute("nowPage",		nowPage);	// 현재페이지 번호
		model.addAttribute("list", boardService.getList(spaceIdx, pageNav.getStartRow(), pageNav.getBlockSize()));

		return "/space/board/list";
	}

	@RequestMapping(value = "/form", method = RequestMethod.GET)
	public String createForm(@PathVariable("spaceIdx") Integer spaceIdx, @LoginUser MemberSessionVo loginUser,
			ModelMap model) throws Throwable {
		spacePermissionService.requireView(loginUser, spaceIdx);

		if(loginUser.isGuest()) {
			throw new GliderwikiException("로그인 정보가 올바르지 않습니다");
		}
		
		
		String randomKey = StringUtil.getRandomKey();
		
		
		WeBbs weBbs = new WeBbs();
		weBbs.setWe_space_idx(spaceIdx);

		model.addAttribute("spaceIdx", spaceIdx);
		model.addAttribute("WeBbs", weBbs);
		model.addAttribute("randomKey", randomKey);		// 인증키 생성 

		return "/space/board/form";
	}

	@RequestMapping(value = "/{boardIdx}/form", method = RequestMethod.GET)
	public String updateForm(@PathVariable("spaceIdx") Integer spaceIdx, @PathVariable("boardIdx") Integer boardIdx, @LoginUser MemberSessionVo loginUser,
			ModelMap model) throws Throwable {
		spacePermissionService.requireBoardInSpace(spaceIdx, boardIdx);
		spacePermissionService.requireView(loginUser, spaceIdx);

		if(loginUser.isGuest()) {
			throw new GliderwikiException("로그인 정보가 올바르지 않습니다");
		}
		
		WeBbs board = boardService.show(boardIdx);
		
		// R-043: 수정 저장(PUT)과 같은 기준: 작성자, 공간 개설자, 등급 9
		requireAuthorOrManager(loginUser, board.getWe_ins_user(), spaceIdx);
		
		String randomKey = StringUtil.getRandomKey();
		
		
		model.addAttribute("WeBbs", board);
		model.addAttribute("spaceIdx", spaceIdx);
		model.addAttribute("randomKey", randomKey);		// 인증키 생성
		
		return "/space/board/form";
	}

	@RequestMapping(value = "/{boardIdx}", method = RequestMethod.GET)
	public String show(@PathVariable("spaceIdx") Integer spaceIdx, @PathVariable("boardIdx") Integer boardIdx, @LoginUser MemberSessionVo loginUser, ModelMap model) throws Throwable {
		// R-043: 경로의 공간과 글의 공간이 같아야 하고(다른 공간 경로로 비공개 글을 열지 못하게), 그 공간을 볼 수 있어야 한다
		spacePermissionService.requireBoardInSpace(spaceIdx, boardIdx);
		spacePermissionService.requireView(loginUser, spaceIdx);
		boardService.updateHitCount(boardIdx);

		String randomKey = StringUtil.getRandomKey();
		
		WeBbsComment weBbsComment = new WeBbsComment();
		weBbsComment.setWe_bbs_idx(boardIdx);
		weBbsComment.setWe_use_yn("Y");
		List commentList = null;
		try {
			commentList = (List)entityService.getListEntity(weBbsComment);
		} catch (Throwable e) {
			e.printStackTrace();
		}
		
		model.addAttribute("bbs", boardService.show(boardIdx));
		model.addAttribute("WeBbsComment", weBbsComment);
		model.addAttribute("boardIdx", boardIdx);
		model.addAttribute("spaceIdx", spaceIdx);
		model.addAttribute("randomKey", randomKey);		// 인증키 생성
		model.addAttribute("commentList", commentList);	
		
		return "/space/board/show";
	}


	@RequestMapping(value = "/create", method = RequestMethod.POST)
	public String create(HttpServletRequest request, @LoginUser MemberSessionVo loginUser, @Valid WeBbs weBbs) throws Throwable {
		spacePermissionService.requireView(loginUser, weBbs.getWe_space_idx());
		
		if(loginUser.isGuest()) {
			throw new GliderwikiException("로그인 정보가 올바르지 않습니다");
		}

		weBbs.setWe_user_ip(requestManager.getRemoteAddress(request));
		weBbs.setWe_ins_user(loginUser.getWeUserIdx());
		weBbs.setWe_ins_name(loginUser.getWeUserNick());
		boardService.create(weBbs);

		return "redirect:/space/"+weBbs.getWe_space_idx()+"/board";
	}

	@RequestMapping(value = "/create", method = RequestMethod.PUT)
	public String update(@LoginUser MemberSessionVo loginUser, @Valid WeBbs weBbs) throws Throwable {
		// R-043: 전에는 누구나 남의 글을 고칠 수 있었다. 원래 글의 공간을 쓴다(폼의 공간 번호를 믿지 않음)
		WeBbs origin = boardService.show(weBbs.getWe_bbs_idx());
		if (origin == null) {
			throw new ResourceNotFoundException(WeBbs.class, weBbs.getWe_bbs_idx());
		}
		requireAuthorOrManager(loginUser, origin.getWe_ins_user(), origin.getWe_space_idx());
		weBbs.setWe_space_idx(origin.getWe_space_idx());

		if(loginUser.isGuest()) {
			throw new GliderwikiException("로그인 정보가 올바르지 않습니다");
		}

		
		boardService.update(weBbs);

		return "redirect:/space/"+weBbs.getWe_space_idx()+"/board";
	}

	@RequestMapping(value = "/delete", method = RequestMethod.POST)
	public String delete(@LoginUser MemberSessionVo loginUser, @RequestParam("boardIdx") int boardIdx, @RequestParam("spaceIdx") int spaceIdx) throws Throwable {
		// R-043: 전에는 누구나 남의 글을 지울 수 있었다
		WeBbs origin = boardService.show(boardIdx);
		if (origin == null) {
			throw new ResourceNotFoundException(WeBbs.class, boardIdx);
		}
		requireAuthorOrManager(loginUser, origin.getWe_ins_user(), origin.getWe_space_idx());
		spaceIdx = origin.getWe_space_idx();

		if(loginUser.isGuest()) {
			throw new GliderwikiException("로그인 정보가 올바르지 않습니다");
		}

		
		boardService.delete(boardIdx);

		return "redirect:/space/"+spaceIdx+"/board";
	}
	
	/**
	 * 댓글 저장 
	 * @param boardIdx
	 * @param loginUser
	 * @param model
	 * @return
	 */
	@RequestMapping(value = "/{boardIdx}/insertComment", method = RequestMethod.POST)
	public String insertComment(HttpServletRequest request, @PathVariable("spaceIdx") Integer spaceIdx, 
			@PathVariable("boardIdx") Integer boardIdx, @LoginUser MemberSessionVo loginUser, @Valid WeBbsComment weBbsComment) throws Throwable {
		spacePermissionService.requireBoardInSpace(spaceIdx, boardIdx);
		spacePermissionService.requireView(loginUser, spaceIdx);
		
		String noSpam = StringUtil.strNull(request.getParameter("noSpam"));
		String randomKey = StringUtil.strNull(request.getParameter("randomKey"));
		
		if(!noSpam.equals(randomKey)) {
			throw new GliderwikiException("인증값이 올바르지 않습니다");
		}
		
		
		WeBbsComment domain = new WeBbsComment();
		domain.setWe_bbs_idx(boardIdx);
		domain.setWe_ins_date(new Date());
		domain.setWe_ins_user(loginUser.getWeUserIdx());
		domain.setWe_user_ip(requestManager.getRemoteAddress(request));
		domain.setWe_bbs_text(weBbsComment.getWe_bbs_text());
		domain.setWe_ins_name(weBbsComment.getWe_ins_name());
		domain.setWe_use_yn("Y");
		
		logger.debug("### domain : " + domain.toString());
		
		int result = boardService.insertBbsComment(domain);
		
		return "redirect:/space/"+spaceIdx+"/board/"+boardIdx;
	}
	
	/**
	 * 댓글 수정 	
	 * @param boardIdx
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/{boardIdx}/updateComment", method = RequestMethod.POST)
	public ModelAndView updateComment(@PathVariable("boardIdx") Integer boardIdx, @LoginUser MemberSessionVo loginUser, HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("##updateComment");
		String weBbsCommentIdx = request.getParameter("weBbsCommentIdx");
		String weBbsText = request.getParameter("weBbsText");
		
		WeBbsComment domain = new WeBbsComment();
		domain = commonService.getWeBbsComment(weBbsCommentIdx);
		// R-043: 전에는 누구나 남의 댓글을 고칠 수 있었다. 댓글이 이 글의 것이고 작성자(또는 개설자·등급 9)여야 한다
		if (domain == null || !boardIdx.equals(domain.getWe_bbs_idx())) {
			throw new ResourceNotFoundException(WeBbsComment.class, weBbsCommentIdx);
		}
		requireAuthorOrManager(loginUser, domain.getWe_ins_user(), spacePermissionService.spaceOfBoard(boardIdx));
		
		domain.setWe_ins_date(new Date());
		domain.setWe_bbs_idx(boardIdx);
		domain.setWe_bbs_text(weBbsText);
		
		int result = entityService.updateEntity(domain);
		
		Map<String, Object> param = new HashMap<String, Object>();
		if(result == 1) {
			param.put("result", "SUCCESS");
			param.put("status", SystemConst.CALL_SUCCESS);
		} else {
			param.put("result", "FAIL");
			param.put("status", SystemConst.CALL_FAIL);
		}	
		
		return new ModelAndView("json_").addObject("param", param);
	}
	
	/**
	 * 댓글 삭제 
	 * @param boardIdx
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/{boardIdx}/deleteComment", method = RequestMethod.POST)
	public ModelAndView deleteComment(@PathVariable("boardIdx") Integer boardIdx, @LoginUser MemberSessionVo loginUser,  
			HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("##deleteComment");
		String weBbsCommentIdx = request.getParameter("weBbsCommentIdx");
		String weUserIdx = request.getParameter("weUserIdx");
		
		WeBbsComment domain = new WeBbsComment();
		domain = commonService.getWeBbsComment(weBbsCommentIdx);
		
		int result = 0;
		Map<String, Object> param = new HashMap<String, Object>();
		// R-043: 화면이 보낸 회원 번호(weUserIdx)가 아니라 로그인 사용자로 판정한다(전에는 값을 바꾸면 남의 댓글을 지울 수 있었다)
		if (domain == null || !boardIdx.equals(domain.getWe_bbs_idx())) {
			throw new ResourceNotFoundException(WeBbsComment.class, weBbsCommentIdx);
		}
		requireAuthorOrManager(loginUser, domain.getWe_ins_user(), spacePermissionService.spaceOfBoard(boardIdx));
		{
			domain.setWe_use_yn("N");
			domain.setWe_ins_user(loginUser.getWeUserIdx());
			domain.setWe_ins_date(new Date());
			
			result = entityService.updateEntity(domain);
			
			if(result == 1) {
				param.put("result", "SUCCESS");
				param.put("status", SystemConst.CALL_SUCCESS);
			} else {
				param.put("result", "FAIL");
				param.put("status", SystemConst.CALL_FAIL);
			}	
		}
		
		return new ModelAndView("json_").addObject("param", param);
	}
	
	
	
	@RequestMapping(value = "/getComment", method = RequestMethod.GET)
	public ModelAndView getComment(@LoginUser MemberSessionVo loginUser, HttpServletRequest request, 
			HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		String weBbsCommentIdx = StringUtil.strNull(request.getParameter("weBbsCommentIdx"));
		String weUserIdx = StringUtil.strNull(request.getParameter("weUserIdx"));
		String weBbsIdx = StringUtil.strNull(request.getParameter("weBbsIdx"));
		spacePermissionService.requireView(loginUser, spacePermissionService.spaceOfBoard(Integer.parseInt(weBbsIdx)));
		

		if(loginUser.isGuest()) {
			throw new GliderwikiException("로그인 정보가 올바르지 않습니다");
		}
		
		// 보안문자열 값 
		// String randomKey = StringUtil.getRandomKey();
		
		Map<String, String> param = new HashMap<String, String>();
		
		WeBbsComment domain = new WeBbsComment();
		domain.setWe_bbs_comment_idx(Integer.parseInt(weBbsCommentIdx));
		domain.setWe_ins_user(Integer.parseInt(weUserIdx));
		domain.setWe_bbs_idx(Integer.parseInt(weBbsIdx));
		domain.setWe_use_yn("Y");
		WeBbsComment bbsComment = null;
		
		try {
			bbsComment = (WeBbsComment) entityService.getRowEntity(domain);
		} catch (Throwable e) {
			e.printStackTrace();
		}
		
		if(bbsComment != null) {
			param.put("contents", bbsComment.getWe_bbs_text());
			param.put("result", "1");
			//param.put("randomKey", randomKey);
		} else {
			param.put("contents", "");
			param.put("result", "-1");
			throw new GliderwikiException("정보가 올바르지 않습니다");
		}
		
		return new ModelAndView("json_").addObject("param", param);
	}
	
}