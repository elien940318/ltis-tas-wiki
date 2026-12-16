/**
 * @FileName  : WikiRegistServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author yion

 * @변경이력    : 47-legacy-wiki-removal(2026-11-26) 옛 위키 저장·조회(옛 태그 파서)를 지우고 위키 즐겨찾기만 남김
 * @프로그램 설명 : 위키 즐겨찾기
 */
package com.ltis.taswiki.web.wiki.parser.biz;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.framework.exception.MetanetException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.FavorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFavorite;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import com.ltis.taswiki.web.wiki.parser.svc.WikiSVC;
import com.ltis.taswiki.web.wiki.parser.svc.impl.WikiSVCImpl;

/**
 * [옛 구조] 위키 즐겨찾기 추가 업무 로직. 위키 보기 API가 쓴다.
 * R-091 90에서 옛 {@code WikiService}·{@code WikiServiceImpl}의 이름을 바꿨다. 트랜잭션은 {@code WikiSVCImpl}(컨트롤러 → WikiSVC → WikiSVCImpl → 이 클래스).
 */
@Component
public class WikiBIZ {

	@Autowired
	private EntityService entityService;

	@Autowired
	private CommonBIZ commonBIZ;

	public int addFavorite(int loginUserIdx, int spaceIdx, int wikiIdx) {
		WeFavorite searchFavorite = new WeFavorite();
		searchFavorite.setWe_favorite_type(FavorityType.WIKI);
		searchFavorite.setWe_space_idx(spaceIdx);
		searchFavorite.setWe_user_idx(loginUserIdx);
		searchFavorite.setWe_wiki_idx(wikiIdx);
		searchFavorite.setWe_use_yn("Y");
		try {
			WeFavorite weFavorite = (WeFavorite) entityService.getRowEntity(searchFavorite);
			if (weFavorite != null) {
				return -1;
			}
			return commonBIZ.addFavorite(loginUserIdx, FavorityType.WIKI, spaceIdx, wikiIdx);
		} catch (Throwable e) {
			throw new MetanetException(e);
		}
	}
}
