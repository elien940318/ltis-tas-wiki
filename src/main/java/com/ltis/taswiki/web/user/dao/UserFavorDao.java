/**
 * @FileName  : UserFavorDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 12. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.dao;

import java.util.List;

import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiFavoriteVo;


/**
 * [옛 구조] 내 즐겨찾기(공간·위키) 목록 쿼리 인터페이스(MemberManage.xml).
 *
 * @author yion
 *
 */
public interface UserFavorDao {

	/**
	 * 내 즐겨찾기 목록 공간
	 * @param memberSessionVo
	 * @return
	 * @throws Throwable
	 */
	List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx) throws Throwable;
	
	
	/**
	 * 내 즐겨찾기 목록 위키 
	 * @param memberSessionVo
	 * @return
	 * @throws Throwable
	 */
	List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx) throws Throwable;

}
