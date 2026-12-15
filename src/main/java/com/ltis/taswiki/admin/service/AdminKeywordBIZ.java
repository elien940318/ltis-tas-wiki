/**
 * @FileName  : AdminKeywordBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 12. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.List;

import com.ltis.taswiki.web.domain.WeWikiTagDEM;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.vo.KeywordVo;
import com.ltis.taswiki.web.wiki.common.service.CommonBIZ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


/**
 * [옛 구조] 키워드(태그) 삭제 업무 로직. 관리자 콘텐츠와 위키 삭제가 쓴다.
 *
 * R-091 90에서 옛 {@code AdminKeywordService}·{@code AdminKeywordServiceImpl}의 이름을 바꿨다. 다른 BIZ가 부르며 트랜잭션은 부른 쪽 SVCImpl의 것을 쓴다.
 * @author yion
 *
 */
@Component
public class AdminKeywordBIZ {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Autowired
	private EntityService entityService;
		
	@Autowired
	private WeWikiTagDEM weWikiTagDEM;
	
	public int deleteKeyword(Integer weWikiTagIdx, Integer weUserIdx) throws Throwable {
		WeWikiTag domain = new WeWikiTag();
		domain.setWe_wiki_tag_idx(weWikiTagIdx);
		WeWikiTag tag = (WeWikiTag) entityService.getRowEntity(domain);	
		tag.setWe_use_yn("N");
		int result = entityService.updateEntity(tag);
		return result;
	}

	public int deleteKeywordWiki(Integer wikiIdx, Integer weWikiRevisionIdx, Integer weUserIdx) throws Throwable {
		WeWikiTag tag = new WeWikiTag();
		tag.setWe_wiki_idx(wikiIdx);
		tag.setWe_wiki_revision(weWikiRevisionIdx);
		tag.setWe_use_yn("N");

		int result = weWikiTagDEM.updateKeywordWiki(tag);
		return result;
	}
	
	
}
