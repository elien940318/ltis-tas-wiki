/**
 * @FileName  : TagDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 19.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.keyword.dao;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.vo.WikiTagVo;
import com.ltis.taswiki.web.vo.WikiVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [지울 후보] TagDao 구현. 쓰는 곳이 없다.
 *
 * @author yion
 *
 */
@Repository("tagDao")
public class TagDaoImpl extends AutowiredSqlSessionDaoSupport implements TagDao {


	@Override
	public List<WikiTagVo> getTagList(Date month, Integer maxLimit) throws Throwable {

		Map<String, Object> mapper = new HashMap<String, Object>();
		mapper.put("month", month);
		mapper.put("maxLimit", maxLimit);

		List<WikiTagVo> tagList = null;

		tagList = getSqlSession().selectList("CommonManage.getTagList", mapper);
		return tagList;
	}


	@Override
	public List<Integer> getTagNameList(String tagName) throws Throwable {
		List<Integer> tagList = null;
		tagList = getSqlSession().selectList("CommonManage.getTagNameList", tagName);
		return tagList;
	}


	@Override
	public List<WikiVo> getWikiListByTagIdx(List<Integer> wikiListIdx) throws Throwable {
		List<WikiVo> wikiList = null;
		wikiList = getSqlSession().selectList("CommonManage.getWikiListByTagIdx" , wikiListIdx);
		return wikiList;
	}

	@Override
	public List<WeSpace> getSpaceIdxByWikiIdx(List<Integer> wikiListIdx) throws Throwable {
		List<WeSpace> spaceList = null;

		spaceList = getSqlSession().selectList("CommonManage.getSpaceIdxByWikiIdx" , wikiListIdx);
		return spaceList;
	}

	@Override
	public List<WeSpace> getSpaceInfoBySpaceIdx(List<Integer> spaceListIdx) throws Throwable {
		List<WeSpace> spaceList = null;

		spaceList = getSqlSession().selectList("CommonManage.getSpaceInfoByTagIdx" , spaceListIdx);
		return spaceList;
	}




}
