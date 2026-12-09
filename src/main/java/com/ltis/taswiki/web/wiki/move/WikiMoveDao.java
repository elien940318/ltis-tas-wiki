package com.ltis.taswiki.web.wiki.move;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 위키 이동 쿼리(WikiMove.xml, 65-wiki-move, R-066) */
@Repository("wikiMoveDao")
public class WikiMoveDao extends AutowiredSqlSessionDaoSupport {

	/** {wikiIdx, spaceIdx, authorIdx, threadIdx, orderIdx, depthIdx}. 없거나 지운 문서면 null */
	public Map<String, Object> info(int wikiIdx) {
		return getSqlSession().selectOne("WikiMove.info", wikiIdx);
	}

	public void lock(int wikiIdx) {
		getSqlSession().selectList("WikiMove.lock", wikiIdx);
	}

	/** 사용 중인 문서 {wikiIdx, orderIdx, depthIdx}(순서대로) */
	public List<Map<String, Object>> threadRows(int threadIdx) {
		return getSqlSession().selectList("WikiMove.threadRows", threadIdx);
	}

	public Integer maxOrderExcept(int threadIdx, List<Integer> wikiIdxs) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("threadIdx", threadIdx);
		p.put("wikiIdxs", wikiIdxs);
		return getSqlSession().selectOne("WikiMove.maxOrderExcept", p);
	}

	public void shiftOrders(int threadIdx, int fromOrder, int count) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("threadIdx", threadIdx);
		p.put("fromOrder", fromOrder);
		p.put("count", count);
		getSqlSession().update("WikiMove.shiftOrders", p);
	}

	public void updatePosition(int wikiIdx, int spaceIdx, int threadIdx, int orderIdx, int depthIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("wikiIdx", wikiIdx);
		p.put("spaceIdx", spaceIdx);
		p.put("threadIdx", threadIdx);
		p.put("orderIdx", orderIdx);
		p.put("depthIdx", depthIdx);
		getSqlSession().update("WikiMove.updatePosition", p);
	}

	/** 위키 즐겨찾기·알림 행의 공간 번호 */
	public void moveSpaceRows(List<Integer> wikiIdxs, int spaceIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("wikiIdxs", wikiIdxs);
		p.put("spaceIdx", spaceIdx);
		getSqlSession().update("WikiMove.moveFavorites", p);
		getSqlSession().update("WikiMove.moveAlarms", p);
	}

	/** 내가 관리하는 사용 중 그룹이 그 공간의 지금 공개 범위에 맞는 그룹 권한 행에 있는지(66, R-067) */
	public boolean managesSpaceGroup(int userIdx, int spaceIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("userIdx", userIdx);
		p.put("spaceIdx", spaceIdx);
		Integer count = getSqlSession().selectOne("WikiMove.managesSpaceGroup", p);
		return count != null && count.intValue() > 0;
	}

	/** 사용 중인 공간 {spaceIdx, name}(이름순) */
	public List<Map<String, Object>> spaces() {
		return getSqlSession().selectList("WikiMove.spaces");
	}
}
