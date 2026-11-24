package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.user.service.UserFavorService;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * 로그인한 회원 자신의 정보 (R-019 7단계, React 화면용).
 * 새 API라서 속성 이름은 camelCase이고 전용 VO로만 내보낸다(api-conventions.md).
 * 회원 번호는 로그인 세션에서 가져온다.
 */
@Controller
public class MeApiController {

	@Resource(name = "userFavorService")
	private UserFavorService userFavorService;

	/** 로그인 회원 요약(공통 레이아웃의 닉네임·관리자 메뉴) */
	@RequestMapping(value = "/api/me", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> me(@LoginUser MemberSessionVo loginUser) {
		return ApiResponses.ok(MeVo.of(ApiResponses.requireLogin(loginUser)));
	}

	/** 내 즐겨찾기(공간·위키). 지금 볼 수 있는 공간의 것만(R-043, 매퍼의 SpaceManage.viewableSpace) */
	@RequestMapping(value = "/api/me/favorites", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> favorites(@LoginUser MemberSessionVo loginUser) throws Throwable {
		Integer userIdx = ApiResponses.requireLogin(loginUser).getWeUserIdx();
		return ApiResponses.ok(FavoritesVo.of(userFavorService.getMyFavoriteSpaceList(userIdx),
				userFavorService.getMyFavoriteWikiList(userIdx)));
	}
}
