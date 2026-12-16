/**
 * @FileName  : WikiFunctionBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 14.
 * @작성자      : @author ganji

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.parser.biz;

import java.util.Date;

import org.apache.commons.lang.StringUtils;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.FavorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFavorite;
import com.ltis.taswiki.web.common.biz.dao.vo.WePoint;
import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiAgree;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import com.ltis.taswiki.web.common.biz.dao.WeWikiAgreeDEM;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ltis.taswiki.web.wiki.parser.svc.WikiFunctionSVC;
import com.ltis.taswiki.web.wiki.parser.svc.impl.WikiFunctionSVCImpl;


/**
 * [옛 구조] 위키 공감·신고 업무 로직. 위키 기능 API가 쓴다.
 *
 * R-091 90에서 옛 {@code WikiFunctionService}·{@code WikiFunctionServiceImpl}의 이름을 바꿨다. 트랜잭션은 {@code WikiFunctionSVCImpl}(컨트롤러 → WikiFunctionSVC → WikiFunctionSVCImpl → 이 클래스).
 * @author ganji
 *
 */
@Component
public class WikiFunctionBIZ {

	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private EntityService entityService;

	@Autowired
	private CommonBIZ commonBIZ;

	@Autowired
	private WeWikiAgreeDEM weWikiAgreeDEM;

	@SuppressWarnings("unchecked")
	public int updateAgreeUserInsert(Integer weWikiIdx, Integer weUserIdx) throws Exception {
		int result = 0; // SQL 처리 결과
		int agreeCount = 0; // 공감한 갯수 가져오기

		WeWiki wewiki = null;

		WeWikiAgree wewikiagree = null;
		try {
			// 1. 위키번호로 현재 위치한 위키를 찾은후 공감수를 확인한다.
			// 2. 위키번호로 위키공감사용자에 해당 회원이 이미 공감을 하였는지 확인한다.
			wewiki = commonBIZ.getWikiInfo(weWikiIdx);

			wewikiagree = new WeWikiAgree();
			wewikiagree.setWe_wiki_idx(weWikiIdx);
			wewikiagree.setWe_user_idx(weUserIdx);

			wewikiagree = (WeWikiAgree) entityService.getRowEntity(wewikiagree);
			logger.debug("공감 추가전 wewiki : " + wewiki.toString());

			// 현재 위치한 위키에 회원이 공감을 하지 않았다면 공감을 카운터 하고 공감사용자에 저장한다.
			if (wewikiagree == null) {
				
				// 본인 글에는 공감하기를 클릭할 수 없다. 
				if(wewiki.getWe_ins_user() == weUserIdx) {
					result = -3; 
				} else {
					// 가져온 위키에 공감수 +1 를 한후 수정한다.
					agreeCount = wewiki.getWe_wiki_agree() + 1;
					wewiki.setWe_wiki_agree(agreeCount);
					result = entityService.updateEntity(wewiki);

					// 공감사용자에 저장한다.
					wewikiagree = new WeWikiAgree();
					wewikiagree.setWe_wiki_idx(weWikiIdx);
					wewikiagree.setWe_user_idx(weUserIdx);
					wewikiagree.setWe_view_Date(new Date());

					logger.debug("###  wewikiagree ### : " + wewikiagree.toString());

					result = weWikiAgreeDEM.insertWeAgree(wewikiagree);
					logger.debug("#공감하기 result : " + result);
					
					
					
					if (result == 1) {
						result = agreeCount;
						// 회원 포인트 추가 - 공감 
						commonBIZ.updateUserPoint(wewiki.getWe_ins_user(), WePoint.AGREE_WIKI.point);
					}
				}
				
			} else {
				logger.debug("# else # ");

				result = -1; // 이미 공감한 사용자이다.
			}
		} catch (Throwable e) {
			result = -2;
			logger.debug("#공감하기 에러 : " + e.getMessage());
		}

		return result;
	}

	@SuppressWarnings("unchecked")
	public String addWikiFavorite(Integer weUserIdx, Integer WikiId, Integer SpaceId) throws Exception {
		String result = "";

		WeFavorite weFavorite = new WeFavorite();
		weFavorite.setWe_user_idx(weUserIdx);
		weFavorite.setWe_favorite_type(FavorityType.WIKI);
		weFavorite.setWe_space_idx(SpaceId);
		weFavorite.setWe_wiki_idx(WikiId);

		try {
			// 즐겨찾기를 하기전에 해당 유저가 공간과 위키에 해당하는 정보를 이미 즐겨찾기는 확인한다.
			weFavorite = (WeFavorite) entityService.getRowEntity(weFavorite);

			// 즐겨찾기에 등록되어 있지않으면 추가한다.
			if (weFavorite == null) {
				weFavorite = new WeFavorite();
				weFavorite.setWe_user_idx(weUserIdx);
				weFavorite.setWe_favorite_type(FavorityType.WIKI);
				weFavorite.setWe_space_idx(SpaceId);
				weFavorite.setWe_wiki_idx(WikiId);
				weFavorite.setWe_use_yn("Y");
				weFavorite.setWe_add_date(new Date());

				logger.debug("###  weAddFriend ### : " + weFavorite.toString());
				entityService.insertEntity(weFavorite);
				
				result = "즐겨찾기를 추가했습니다.";
				
				
				WeWiki weWiki = commonBIZ.getWikiInfo(WikiId);

				// 회원 포인트 추가 - 즐겨찾기
				commonBIZ.updateUserPoint(weWiki.getWe_ins_user(), WePoint.ADD_FAVORITE.point);
			} else {
				return "이미 즐겨찾기가 된 위키입니다.";
			}

		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.getCause();
			result = "관리자에게 문의하세요.";
		}

		return result;
	}

	@SuppressWarnings("unchecked")
	public String addWikiQuota(Integer WikiId) throws Exception {
		// TODO Auto-generated method stub
		String result = "";

		WeWiki wewiki = new WeWiki();
		wewiki.setWe_wiki_idx(WikiId);

		try {

			wewiki = (WeWiki) entityService.getRowEntity(wewiki);
			wewiki.setWe_wiki_quota(StringUtil.intNull(wewiki.getWe_wiki_quota()) + 1);
			entityService.updateEntity(wewiki);
			
			// 회원 포인트 추가 - 위키 신고  
			commonBIZ.updateUserPoint(wewiki.getWe_ins_user(), WePoint.REPORT_WIKI.point);
			

			result = "위키 신고가 접수되었습니다.";
		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.getCause();
			result = "관리자에게 문의하세요.";
		}
		return result;
	}

}