package com.ltis.taswiki.web.wiki.delete;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 위키 삭제 권한·하위 글 조회(WikiDelete.xml, 43-author-wiki-delete) */
@Repository("wikiDeleteDao")
public class WikiDeleteDao extends AutowiredSqlSessionDaoSupport {

	/** {wikiIdx, authorIdx, threadIdx, orderIdx, depthIdx}. 없거나 지운 문서면 null */
	public Map<String, Object> info(int wikiIdx) {
		return getSqlSession().selectOne("WikiDelete.info", wikiIdx);
	}

	public List<Map<String, Object>> threadRows(int threadIdx) {
		return getSqlSession().selectList("WikiDelete.threadRows", Collections.singletonMap("threadIdx", threadIdx));
	}
}
