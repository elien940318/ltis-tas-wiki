/**
 * @FileName  : CommonServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.common.service;

import java.util.Date;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import org.directwebremoting.annotations.RemoteMethod;
import org.directwebremoting.annotations.RemoteProxy;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.FavorityType;
import com.ltis.taswiki.web.domain.WeAddFriend;
import com.ltis.taswiki.web.domain.WeBbsComment;
import com.ltis.taswiki.web.domain.WeFavorite;
import com.ltis.taswiki.web.domain.WeFile;
import com.ltis.taswiki.web.domain.WeGroupInfo;
import com.ltis.taswiki.web.domain.WeMenu;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeTemplate;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.domain.WeWikiComment;
import com.ltis.taswiki.web.domain.WeWikiFile;
import com.ltis.taswiki.web.domain.WeWikiGraph;
import com.ltis.taswiki.web.domain.WeWikiLink;
import com.ltis.taswiki.web.domain.WeWikiNote;
import com.ltis.taswiki.web.domain.WeWikiSummary;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.vo.WikiVo;
import com.ltis.taswiki.web.wiki.common.dao.CommonDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;


/**
 * @author yion
 *
 */
@Service("commonService")
@RemoteProxy(name = "CommonService")
@Transactional(propagation = Propagation.REQUIRED, readOnly = true)
public class CommonServiceImpl implements CommonService {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private EntityService entityService;

	@Autowired
	private CommonDao commonDao;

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

	public WeUser getUserInfo(Integer weUserIdx) throws Throwable {
		WeUser weUser = new WeUser(weUserIdx, "Y");

		WeUser rtnObj = (WeUser) entityService.getRowEntity(weUser);

		return rtnObj;
	}

	/**
	 * 사용자 프로필 정보 조회
	 *
	 * @param weUserIdx
	 * @return WeProfile domain
	 * @throws Throwable
	 */
	public WeProfile getUserProfileInfo(Integer weUserIdx) throws Throwable {
		WeProfile weProfile = new WeProfile(null, null);
		weProfile.setWe_user_idx(weUserIdx);

		WeProfile rtnObj = (WeProfile) entityService.getRowEntity(weProfile);

		return rtnObj;
	}

	/**
	 * 공간 정보 조회
	 *
	 * @param weWikiSpaceIdx
	 * @return WeWikiSpace domain
	 * @throws Throwable
	 */
	@RemoteMethod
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
	@Override
	public WeWiki getWikiInfo(Integer weWikiIdx) throws Throwable {
		WeWiki weWiki = new WeWiki();

		weWiki.setWe_wiki_idx(weWikiIdx);
		weWiki.setWe_use_yn("Y");

		WeWiki rtnObj = (WeWiki) entityService.getRowEntity(weWiki);

		return rtnObj;
	}

	@SuppressWarnings("unchecked")
	@Override
	@Transactional(readOnly = false)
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
			cnt = commonDao.updateFavorite(result);
		}

		return cnt;
	}

	@Override
	@RemoteMethod
	@Transactional(readOnly = false)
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

		return commonDao.delFavorite(weFavorite);
	}

	@Override
	@RemoteMethod
	@Transactional(readOnly = false)
	public int delFavoriteDWR(Integer weUserIdx, String type, Integer addIdx) throws Throwable {
		logger.debug("###FavorityType.SPACE : " + FavorityType.SPACE);
		logger.debug("###type : " + type);

		if (FavorityType.SPACE == FavorityType.valueOf(type)) {
			return this.delFavorite(weUserIdx, FavorityType.SPACE, addIdx);
		} else {
			return this.delFavorite(weUserIdx, FavorityType.WIKI, addIdx);
		}

	}

	@Override
	@RemoteMethod
	@Transactional(readOnly = false)
	public int delRelationDWR(Integer weUserIdx, Integer targetUserIdx) throws Throwable {
		WeAddFriend weAddFriend = new WeAddFriend();
		weAddFriend.setWe_user_idx(weUserIdx);
		weAddFriend.setWe_target_user_idx(targetUserIdx);

		return commonDao.delRelationDWR(weAddFriend);
	}

	@Override
	public List<WeWikiTag> getWeWikiTagList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiTag domain = new WeWikiTag();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_WIKI_TAG_IDX");
	}

	@Override
	public List<WeWikiNote> getWeWikiNoteList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiNote domain = new WeWikiNote();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_WIKI_NOTE_NUM");
	}

	@Override
	public List<WeWikiLink> getWeWikiLinkList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiLink domain = new WeWikiLink();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_LINK_IDX");
	}

	@Override
	public List<WeWikiFile> getWeWikiFileList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiFile domain = new WeWikiFile();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_FILE_IDX");
	}

	@Override
	public List<WeWikiSummary> getWeWikiSummaryList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		WeWikiSummary domain = new WeWikiSummary();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_use_yn("Y");
		domain.setWe_wiki_revision(weWikiRevision);

		return entityService.getListEntityOrdered(domain, "WE_SUMMARY_IDX");
	}

	@Override
	public WeWikiGraph getWeWikiGraph(Integer weWikiIdx, Integer weWikiRevision) throws Throwable {
		// TODO Auto-generated method stub
		WeWikiGraph domain = new WeWikiGraph();
		domain.setWe_wiki_idx(weWikiIdx);
		domain.setWe_wiki_revision(weWikiRevision);
		domain.setWe_use_yn("Y");

		return (WeWikiGraph) entityService.getRowEntity(domain);
	}

	@Override
	@Transactional(readOnly = false)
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

	@Override
	@Transactional(readOnly = false)
	public void delWeFile(Integer weFileIdx) throws Throwable {
		WeFile domain = new WeFile();
		domain.setWe_file_idx(weFileIdx);
		try {
			entityService.deleteEntity(domain);
		} catch (Exception e) {
			logger.error("We_File 삭제 중  에러 발생 : " + e.getMessage());

		}
	}

	/**
	 * 회원 정보 리스트를 가입일 역순으로 정렬하여 리턴한다.
	 */
	@Override
	@RemoteMethod
	public List<WeUser> getWeUserList(Integer loginUserIdx, String userNick, String userEmail, String userName)
			throws Throwable {
		WeUser domain = new WeUser();
		domain.setWe_user_auth_yn("Y");
		if (userNick != null && !"".equals(userNick)) {
			domain.setWe_user_nick(userNick);
		} else if (userEmail != null && !"".equals(userEmail)) {
			domain.setWe_user_id(userEmail);
		} else if (userName != null && !"".equals(userName)) {
			domain.setWe_user_name(userName);
		}

		// TODOLIST 추후 사용자 닉네임, 이메일 등으로 like 검색 한다. loginUserIdx 제외한다.
		return entityService.getListEntityOrdered(domain, "WE_USER_JOIN_DATE");
	}

	/**
	 * 그룹 정보 리스트를 생성일 역순으로 정렬하여 리턴한다. 
	 */
	@RemoteMethod
	public List<WeGroupInfo> getGroupList(Integer loginUserIdx) throws Throwable {
		WeGroupInfo domain = new WeGroupInfo();
		domain.setWe_use_yn("Y");
		return commonDao.getGroupList(domain);
	}
	
	@Override
	public WeGroupInfo getWeGroupInfo(Integer groupIdx) throws Throwable {
		WeGroupInfo domain = new WeGroupInfo();
		domain.setWe_group_idx(groupIdx);
		domain.setWe_use_yn("Y");

		return (WeGroupInfo) entityService.getRowEntity(domain);
	}

	@Override
	public WeTemplate getTemplateByIdx(Integer weTemplateIdx) throws Throwable {
		WeTemplate domain = new WeTemplate();
		domain.setWe_template_idx(weTemplateIdx);
		domain.setWe_use_yn("Y");
		return (WeTemplate) entityService.getRowEntity(domain);
	}

	@Override
	@Transactional(readOnly = false)
	public void updateUserPoint(Integer we_ins_user, int point) throws Throwable {
		WeProfile domain = new WeProfile();
		domain.setWe_user_idx(we_ins_user);
		domain.setWe_point(point);
		commonDao.updateUserPoint(domain);
	}

	@Override
	public WeMenu getMenuInfo(Integer we_menu_idx) throws Throwable {
		WeMenu domain = new WeMenu();
		domain.setWe_menu_idx(we_menu_idx);
		domain.setWe_use_yn("Y");
		
		return (WeMenu) entityService.getRowEntity(domain);
	}


	@Override
	public List<WikiVo> getWikiSearchList(String wiki_text) throws Throwable {
		return commonDao.getWikiSearchList(wiki_text);
	}

	@Override
	public WeBbsComment getWeBbsComment(String weBbsCommentIdx) throws Throwable {
		WeBbsComment domain = new WeBbsComment();
		domain.setWe_bbs_comment_idx(Integer.parseInt(weBbsCommentIdx));
		domain.setWe_use_yn("Y");
		
		return (WeBbsComment) entityService.getRowEntity(domain);
	}


	@Override
	public WeWikiComment getWeWikiComment(String weWikiCommentIdx) throws Throwable {
		WeWikiComment domain = new WeWikiComment();
		domain.setWe_wiki_comment_idx(Integer.parseInt(weWikiCommentIdx));
		domain.setWe_use_yn("Y");
		
		return (WeWikiComment) entityService.getRowEntity(domain);
	}


	
	@Override
	public StringBuffer getHtmlSourceByWikiIdx(Integer we_wiki_idx) throws Throwable {
		WeWiki domain = new WeWiki();
		domain.setWe_wiki_idx(we_wiki_idx);
		domain.setWe_use_yn("Y");
		// wiki body 조회 
		WeWiki wikiHtml = (WeWiki) entityService.getRowEntity(domain);
		
		logger.debug("### wikiHtml : "  +wikiHtml.getWe_wiki_markup());
		
		StringBuffer html = new StringBuffer();

		html.append("<!DOCTYPE html>\n");
		html.append("<html lang=\"ko\" xmlns=\"http://www.w3.org/1999/xhtml\" xml:lang=\"ko\">\n");
		html.append("<head>\n");
		html.append("<title>::Enterprise OpenSource Wiki – GLiDER™ </title>\n");
		html.append("<meta charset=\"utf-8\">\n");
		html.append("<meta http-equiv=\"X-UA-Compatible\" content=\"IE=edge\" />\n");
		html.append("<meta http-equiv=\"Expires\" content=\"0\"/>\n");
		html.append("<meta http-equiv=\"Pragma\" content=\"no-cache\"/>\n");
		html.append("<link rel=\"stylesheet\" href=\"/resource/glider/front/css/wiki.css\" />\n");
		html.append("<script type=\"text/javascript\" src=\"/resource/glider/code/js/shCore.js\"></script>\n");
		html.append("<script type=\"text/javascript\" src=\"/resource/glider/code/js/shBrushJScript.js\"></script>\n");
		html.append("<link href=\"/resource/glider/code/css/shCore.css\" rel=\"stylesheet\" type=\"text/css\" />\n");
		html.append("<link href=\"/resource/glider/code/css/shThemeDefault.css\" rel=\"stylesheet\" type=\"text/css\" />\n");
		html.append("</head>\n");
		html.append("<body>\n");
		html.append("<section class=\"contents\" role=\"main\">\n");
		html.append("    <div class=\"wrap-cont\">\n");
		html.append("	 <h2 class=\"tit-cont\">"+wikiHtml.getWe_wiki_title()+"</h2>\n");
		html.append("	 <div class=\"body-cont wiki\" id=\"wikiViewArea\">\n");
		html.append("	 <article class=\"viewer\" style=\"word-wrap :break-word\">\n");
		html.append(wikiHtml.getWe_wiki_markup());
		html.append("	 </article>\n");
		html.append("	 </div>\n");
		html.append("	 </div>\n");
		html.append("</section>\n");
		html.append("</body>\n");
		html.append("</html>\n");
		
		return html;
	}

}
