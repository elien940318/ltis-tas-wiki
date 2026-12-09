/**
 * @FileName  : TagDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 19.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.keyword.dao;

import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.vo.WikiTagVo;
import com.ltis.taswiki.web.vo.WikiVo;


/**
 * [지울 후보] 옛 태그 목록 쿼리 인터페이스. 구현과 TagServiceImpl 밖에서 쓰지 않는다.
 *
 * @author yion
 *
 */
public interface TagDao {

	/**
	 * 태그 클라우드 목록을 출력한다.
	 * @return
	 * @throws Throwable
	 */
	List<WikiTagVo> getTagList(Date month, Integer maxLimit) throws Throwable;

	/**
	 * @param tagName
	 * @return
	 */
	List<Integer> getTagNameList(String tagName) throws Throwable;

	/**
	 * @param wikiListIdx
	 * @return
	 */
	List<WikiVo> getWikiListByTagIdx(List<Integer> wikiListIdx) throws Throwable;

	/**
	 * @param wikiListIdx
	 * @return
	 */
	List<WeSpace> getSpaceIdxByWikiIdx(List<Integer> wikiListIdx) throws Throwable;

	/**
	 * @param wikiListIdx
	 * @return
	 */
	List<WeSpace> getSpaceInfoBySpaceIdx(List<Integer> spaceListIdx) throws Throwable;


}
