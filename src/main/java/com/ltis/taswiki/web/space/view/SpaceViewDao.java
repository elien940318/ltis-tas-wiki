package com.ltis.taswiki.web.space.view;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.api.SpaceListItemVo;
import com.ltis.taswiki.api.WikiTreeNodeVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 공간 보기 쿼리(SpaceView.xml, 35-space-view-screens). viewerIdx는 로그인 세션의 회원 번호다 */
@Repository("spaceViewDao")
public class SpaceViewDao extends AutowiredSqlSessionDaoSupport {

	public List<SpaceListItemVo> spaces(int viewerIdx, String scope) {
		Map<String, Object> p = params(viewerIdx, null);
		p.put("scope", scope);
		return getSqlSession().selectList("SpaceView.spaces", p);
	}

	public Map<String, Object> space(int viewerIdx, int spaceIdx) {
		return getSqlSession().selectOne("SpaceView.space", params(viewerIdx, spaceIdx));
	}

	public List<Map<String, Object>> members(int spaceIdx, String kind) {
		Map<String, Object> p = params(0, spaceIdx);
		p.put("kind", kind);
		return getSqlSession().selectList("SpaceView.members", p);
	}

	public Map<String, Object> joinState(int viewerIdx, int spaceIdx) {
		return getSqlSession().selectOne("SpaceView.joinState", params(viewerIdx, spaceIdx));
	}

	public List<WikiTreeNodeVo> wikiTreeRows(int spaceIdx) {
		return getSqlSession().selectList("SpaceView.wikiTreeRows", params(0, spaceIdx));
	}

	private static Map<String, Object> params(int viewerIdx, Integer spaceIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("viewerIdx", viewerIdx);
		p.put("spaceIdx", spaceIdx);
		return p;
	}
}
