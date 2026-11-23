/**
 * @FileName  : CommonService.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.common.service;

import java.util.List;

import com.ltis.taswiki.web.domain.FavorityType;
import com.ltis.taswiki.web.domain.WeBbsComment;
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
import com.ltis.taswiki.web.vo.WikiVo;


/**
 * @author yion
 *
 */
public interface CommonService {

	/**
	 * 키 기반으로 임시 파일 정보를 조회한다.
	 * @param weFileIdx
	 * @return
	 * @throws Throwable
	 */
	public WeFile getUserFileInfo(Integer weFileIdx) throws Throwable;

	
	/**
	 * 위키 파일 정보를 조회한다. 
	 * @param weFileIdx
	 * @return
	 * @throws Throwable
	 */
	public WeWikiFile getWikiFileInfo(Integer weFileIdx) throws Throwable;
	
	/**
	 * 키 기반으로 사용자 기본 정보를 조회한다.
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	public WeUser getUserInfo(Integer weUserIdx) throws Throwable;

	/**
	 * 키 기반으로 사용자 프로필 정보를 조회한다.
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	public WeProfile getUserProfileInfo(Integer weUserIdx) throws Throwable;

	/**
	 * 키 기반으로 위키 공간 정보를 조회한다.
	 * @param weWikiSpaceIdx
	 * @return
	 * @throws Throwable
	 */
	public WeSpace getWikiSpaceInfoDWR(Integer weWikiSpaceIdx) throws Throwable;

	/**
	 * 키 기반으로 위키 기본 정보를 조회한다.
	 * @param weWikiIdx
	 * @return
	 * @throws Throwable
	 */
	public WeWiki getWikiInfo(Integer weWikiIdx) throws Throwable;

	/**
	 * 공간이나 위키를 즐겨찾기에 추가한다
	 * @param weUserIdx 로그인 사용자 idx
	 * @param type   즐겨찾기 타입(공간:SPACE, 위키:WIKI)
	 * @param addIdx 추가할 공간번호나 위키번호
	 *
	 */
	public int addFavorite(Integer weUserIdx, FavorityType type, int spaceIdx, int wikiIdx) throws Throwable;


	/**
	 * 삭제할 공간 및 위키 즐겨찾기
	 * @param weUserIdx
	 * @param type
	 * @param addIdx
	 * @return
	 * @throws Throwable
	 */
	public int delFavorite(Integer weUserIdx, FavorityType type, Integer addIdx) throws Throwable;

	/**
	 * 삭제할 공간 및 위키 즐겨찾기  DWR
	 * @param weUserIdx
	 * @param type
	 * @param addIdx
	 * @return
	 * @throws Throwable
	 */
	public int delFavoriteByType(Integer weUserIdx, String type, Integer addIdx) throws Throwable;


	/**
	 * 인맥 끊기
	 * @param weUserIdx
	 * @param targetUserIdx
	 * @return
	 * @throws Throwable
	 */
	public int delRelation(Integer weUserIdx, Integer targetUserIdx) throws Throwable;

	/**
	 * @param weWikiIdx
	 * @return
	 */
	public List<WeWikiTag> getWeWikiTagList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable;

	/**
	 * @param weWikiIdx
	 * @return
	 */
	public List<WeWikiNote> getWeWikiNoteList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable;

	/**
	 * @param weWikiIdx
	 * @return
	 */
	public List<WeWikiLink> getWeWikiLinkList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable;

	/**
	 * @param weWikiIdx
	 * @return
	 */
	public List<WeWikiFile> getWeWikiFileList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable;

	/**
	 * @param weWikiIdx
	 * @return
	 */
	public List<WeWikiSummary> getWeWikiSummaryList(Integer weWikiIdx, Integer weWikiRevision) throws Throwable;

	/**
	 * @param weWikiIdx
	 * @return
	 */
	public WeWikiGraph getWeWikiGraph(Integer weWikiIdx, Integer weWikiRevision) throws Throwable;
	
	/**
	 * @param weFile
	 * @return
	 */
	public int insertWeFile(WeFile weFile) throws Throwable;


	/**
	 * @param weFileIdx
	 */
	public void delWeFile(Integer weFileIdx) throws Throwable;
	
	/**
	 * 회원 정보 검색 (로그인 유저 제외한 리스트 라이크 검색)
	 * @param loginUserIdx
	 * @param userNick
	 * @param userEmail
	 * @param userName
	 * @return
	 * @throws Throwable
	 */
	public List<WeUser> getWeUserList(Integer loginUserIdx, String userNick, String userEmail, String userName) throws Throwable;

	/**
	 * 그룹 정보 목록을 조회한다. 
	 * @param loginUserIdx
	 * @return
	 * @throws Throwable
	 */
	public List<WeGroupInfo> getGroupList(Integer loginUserIdx) throws Throwable;
	/**
	 * 그룹 상세 정보를 조회한다. 
	 * @param groupIdx
	 * @return
	 */
	public WeGroupInfo getWeGroupInfo(Integer groupIdx) throws Throwable;

	/**
	 * 위키 템플릿 조회 
	 * @param weTemplateIdx
	 * @return
	 */
	public WeTemplate getTemplateByIdx(Integer weTemplateIdx) throws Throwable;

	/**
	 * 대상 사용자의 포인트를 추가한다. 
	 * @param we_ins_user
	 * @param point
	 */
	public void updateUserPoint(Integer we_ins_user, int point) throws Throwable;
	
	public WeMenu getMenuInfo(Integer we_menu_idx) throws Throwable;


	/**
	 * 위키 본문 검색 
	 * @param weWikiText
	 * @return
	 * @throws Throwable
	 */
	public List<WikiVo> getWikiSearchList(String wiki_text, Integer viewerIdx) throws Throwable;


	/**
	 * @param weBbsCommentIdx
	 * @return
	 */
	public WeBbsComment getWeBbsComment(String weBbsCommentIdx) throws Throwable;


	/**
	 * @param weWikiCommentIdx
	 * @return
	 */
	public WeWikiComment getWeWikiComment(String weWikiCommentIdx) throws Throwable;


	/**
	 * HTML 다운로드 서비스 
	 * @param we_wiki_idx
	 * @return
	 */
	public StringBuffer getHtmlSourceByWikiIdx(Integer we_wiki_idx) throws Throwable;
	
}
