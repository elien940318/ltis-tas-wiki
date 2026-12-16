/**
 * @FileName  : CommonBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.common.biz;

import java.util.Date;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.FavorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeAddFriend;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFavorite;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeGroupInfo;
import com.ltis.taswiki.web.common.biz.dao.vo.WeMenu;
import com.ltis.taswiki.web.common.biz.dao.vo.WeProfile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.common.biz.dao.vo.WeTemplate;
import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiComment;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiFile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiLink;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiNote;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiSummary;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiTag;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.common.biz.dao.WeAddFriendDEM;
import com.ltis.taswiki.web.common.biz.dao.WeFavoriteDEM;
import com.ltis.taswiki.web.common.biz.dao.WeProfileDEM;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ltis.taswiki.web.wiki.common.svc.CommonSVC;
import com.ltis.taswiki.web.wiki.common.svc.impl.CommonSVCImpl;


/**
 * [옛 구조] 즐겨찾기 추가·삭제, 인맥 삭제, 임시 첨부, 포인트 등 여러 기능이 함께 쓰는 업무 로직.
 *
 * R-091 90에서 옛 {@code CommonService}·{@code CommonServiceImpl}의 이름을 바꿨다. 트랜잭션은 {@code CommonSVCImpl}(컨트롤러 → CommonSVC → CommonSVCImpl → 이 클래스).
 * @author yion
 *
 */
@Component
public class CommonBIZ {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private EntityService entityService;

	@Autowired
	private WeFavoriteDEM weFavoriteDEM;

	@Autowired
	private WeAddFriendDEM weAddFriendDEM;

	@Autowired
	private WeProfileDEM weProfileDEM;

	/**
	 * 임시파일 조회
	 *
	 * @param weFileIdx
	 * @return WeFile domain
	 * @throws Throwable
	 */
	public WeFile getUserFileInfo(Integer weFileIdx) throws Throwable {
		WeFile weFile = new WeFile();
		weFile.setWe_file_idx(weFileIdx);

		WeFile rtnObj = (WeFile) entityService.getRowEntity(weFile);

		return rtnObj;
	}
	
	
	public WeWikiFile getWikiFileInfo(Integer weFileIdx) throws Throwable {
		WeWikiFile domain  = new WeWikiFile();
		domain.setWe_file_idx(weFileIdx);
		domain.setWe_use_yn("Y");
		
		WeWikiFile rtnObj = (WeWikiFile) entityService.getRowEntity(domain);

		return rtnObj;
	}
	
	

	/**
	 * 사용자 기본 정보 조회
	 *
	 * @param weUserIdx
	 * @return WeUser domain
	 * @throws Throwable
	 */

	/**
	 * 공간 정보 조회
	 *
	 * @param weWikiSpaceIdx
	 * @return WeWikiSpace domain
	 * @throws Throwable
	 */
	public WeSpace getWikiSpaceInfoDWR(Integer weWikiSpaceIdx) throws Throwable {
		WeSpace wikiSpace = new WeSpace();
		wikiSpace.setWe_space_idx(weWikiSpaceIdx);
		wikiSpace.setWe_use_yn("Y");

		WeSpace rtnObj = (WeSpace) entityService.getRowEntity(wikiSpace);

		return rtnObj;
	}

	/**
	 * 위키 정보 조회
	 */
	public WeWiki getWikiInfo(Integer weWikiIdx) throws Throwable {
		WeWiki weWiki = new WeWiki();

		weWiki.setWe_wiki_idx(weWikiIdx);
		weWiki.setWe_use_yn("Y");

		WeWiki rtnObj = (WeWiki) entityService.getRowEntity(weWiki);

		return rtnObj;
	}

	@SuppressWarnings("unchecked")
	public int addFavorite(Integer weUserIdx, FavorityType type, int spaceIdx, int wikiIdx) throws Throwable {
		WeFavorite searchFavorite = new WeFavorite();
		int cnt;

		if (StringUtils.equals("SPACE", type.name())) {
			searchFavorite.setWe_favorite_type(FavorityType.SPACE);
			searchFavorite.setWe_space_idx(spaceIdx);
			searchFavorite.setWe_user_idx(weUserIdx);
		} else {
			searchFavorite = new WeFavorite(weUserIdx, type, spaceIdx, wikiIdx, null);
		}
		
		WeFavorite result = (WeFavorite) entityService.getRowEntity(searchFavorite);
		WeFavorite weFavorite = null;

		if (result == null) {
			
			if (StringUtils.equals("SPACE", type.name())) {
				weFavorite = new WeFavorite(weUserIdx, type, spaceIdx, null);
			}else{
				weFavorite = new WeFavorite(weUserIdx, type, spaceIdx, wikiIdx);
			}

			cnt = entityService.insertEntity(weFavorite);
		} else {
			cnt = weFavoriteDEM.updateFavorite(result);
		}

		return cnt;
	}

	public int delFavorite(Integer weUserIdx, FavorityType type, Integer addIdx) throws Throwable {
		logger.debug("###FavorityType.SPACE : " + FavorityType.SPACE);
		logger.debug("###type : " + type);
		WeFavorite weFavorite = null;

		if (FavorityType.SPACE == type) {
			weFavorite = new WeFavorite(weUserIdx, type, addIdx, null);
		} else {
			weFavorite = new WeFavorite(weUserIdx, type, null, addIdx);
		}
		weFavorite.setWe_del_date(new Date());
		weFavorite.setWe_use_yn("N");

		return weFavoriteDEM.delFavorite(weFavorite);
	}

	public int delFavoriteByType(Integer weUserIdx, String type, Integer addIdx) throws Throwable {
		logger.debug("###FavorityType.SPACE : " + FavorityType.SPACE);
		logger.debug("###type : " + type);

		if (FavorityType.SPACE == FavorityType.valueOf(type)) {
			return this.delFavorite(weUserIdx, FavorityType.SPACE, addIdx);
		} else {
			return this.delFavorite(weUserIdx, FavorityType.WIKI, addIdx);
		}

	}

	public int delRelation(Integer weUserIdx, Integer targetUserIdx) throws Throwable {
		WeAddFriend weAddFriend = new WeAddFriend();
		weAddFriend.setWe_user_idx(weUserIdx);
		weAddFriend.setWe_target_user_idx(targetUserIdx);

		return weAddFriendDEM.delRelationDWR(weAddFriend);
	}

	public List<WeWikiTag> getWeWikiTagList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiTag domain = new WeWikiTag();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_WIKI_TAG_IDX");
	}

	public List<WeWikiNote> getWeWikiNoteList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiNote domain = new WeWikiNote();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_WIKI_NOTE_NUM");
	}

	public List<WeWikiLink> getWeWikiLinkList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiLink domain = new WeWikiLink();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_LINK_IDX");
	}

	public List<WeWikiFile> getWeWikiFileList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiFile domain = new WeWikiFile();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_FILE_IDX");
	}

	public List<WeWikiSummary> getWeWikiSummaryList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiSummary domain = new WeWikiSummary();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_SUMMARY_IDX");
	}

	public int insertWeFile(WeFile weFile) throws Throwable {
		int result = 0;

		try {
			result = entityService.insertEntity(weFile);

		} catch (Exception e) {
			logger.error("이미지 파일 업로드 중 에러 발생 : " + e.getMessage());
			result = -1;
		}

		return result;
	}

	public void delWeFile(Integer weFileIdx) throws Throwable {
		WeFile domain = new WeFile();
		domain.setWe_file_idx(weFileIdx);
		try {
			entityService.deleteEntity(domain);
		} catch (Exception e) {
			logger.error("We_File 삭제 중  에러 발생 : " + e.getMessage());

		}
	}

	public WeGroupInfo getWeGroupInfo(Integer groupIdx) throws Throwable {
		WeGroupInfo domain = new WeGroupInfo();
		domain.setWe_group_idx(groupIdx);
		domain.setWe_use_yn("Y");

		return (WeGroupInfo) entityService.getRowEntity(domain);
	}

	public WeTemplate getTemplateByIdx(Integer weTemplateIdx) throws Throwable {
		WeTemplate domain = new WeTemplate();
		domain.setWe_template_idx(weTemplateIdx);
		domain.setWe_use_yn("Y");
		return (WeTemplate) entityService.getRowEntity(domain);
	}

	public void updateUserPoint(Integer we_ins_user, int point) throws Throwable {
		WeProfile domain = new WeProfile();
		domain.setWe_user_idx(we_ins_user);
		domain.setWe_point(point);
		weProfileDEM.updateUserPoint(domain);
	}

	public WeMenu getMenuInfo(Integer we_menu_idx) throws Throwable {
		WeMenu domain = new WeMenu();
		domain.setWe_menu_idx(we_menu_idx);
		domain.setWe_use_yn("Y");
		
		return (WeMenu) entityService.getRowEntity(domain);
	}



	public WeWikiComment getWeWikiComment(String weWikiCommentIdx) throws Throwable {
		WeWikiComment domain = new WeWikiComment();
		domain.setWe_wiki_comment_idx(Integer.parseInt(weWikiCommentIdx));
		domain.setWe_use_yn("Y");
		
		return (WeWikiComment) entityService.getRowEntity(domain);
	}


	
}
