/**
 * @FileName  : AdminWikiBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.biz;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import com.ltis.taswiki.web.common.biz.dao.WeWikiDEM;
import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.WeGroupUser;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiTag;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.interceptor.TransactionAspectSupport;


/**
 * [옛 구조] 위키 삭제(여러 개·한 개)와 상태 변경 업무 로직. 관리자 콘텐츠와 위키 삭제가 쓴다.
 *
 * R-091 90에서 옛 {@code AdminWikiService}·{@code AdminWikiServiceImpl}의 이름을 바꿨다. 다른 BIZ가 부르며 트랜잭션은 부른 쪽 SVCImpl의 것을 쓴다.
 * @author yion
 *
 */
@Component
public class AdminWikiBIZ {
	
Logger logger = LoggerFactory.getLogger(this.getClass());
	

	@Autowired
	private EntityService entityService;
	
	@Autowired
	private WeWikiDEM weWikiDEM;
	
	@Autowired
	private CommonBIZ commonBIZ;
	
	@Autowired
	private AdminKeywordBIZ adminKeywordBIZ;


	

	public int arrayDeleteWiki(String wikiIdx, Integer weUserIdx) throws Throwable {
		String[] arrayIdx = wikiIdx.split(",");
		
		int size = arrayIdx.length;
		int result = 0;
		for(int i = 0; i < size; i++ ) {
			WeWiki domain = new WeWiki();
			domain.setWe_wiki_idx(Integer.parseInt(arrayIdx[i].trim()));
			domain.setWe_use_yn("N");
			domain.setWe_upd_user(weUserIdx);
			domain.setWe_wiki_protect("9");		// 관리자 삭제 

			try {
				result = weWikiDEM.updateWeWikiByAdmin(domain);
			} catch (Exception e) {
				e.printStackTrace();
			}
			
		}
		
		return result;
	}

	@SuppressWarnings("unchecked")
	public Map<String, Object> entityDeleteWiki(Integer wikiIdx, Integer wikiRevision, Integer weUserIdx) throws Throwable {
		// TODO Auto-generated method stub
		// 위키 태그(키워드) 삭제
		Map<String, Object> result = new HashMap<String, Object>();
		WeWiki domain = new WeWiki();
		domain.setWe_wiki_idx( wikiIdx );
		domain.setWe_use_yn("N");
		domain.setWe_upd_user(weUserIdx);
		domain.setWe_wiki_protect("9");		// 관리자 삭제 
		
		// 트랜잭션은 부르는 쪽 SVCImpl이 연다. 실패하면 예외 대신 실패 Map을 돌려주므로 롤백만 표시한다
		// (R-091 90: 전에는 프로그램 방식 트랜잭션, R-040)
		try {
			//위키 삭제
			weWikiDEM.updateWeWikiByAdmin( domain );
			//태그(키워드)삭제
			adminKeywordBIZ.deleteKeywordWiki(wikiIdx, wikiRevision, weUserIdx);
		} catch (Exception e) {
			e.printStackTrace();
			result.put("msg", "실패했습니다. 관리자에게 문의하세요.");
			result.put("flag", "fail");
			logger.error("***위키삭제 처리중  Error " + e.getCause());
			TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
			return result;	// 실패 메시지를 성공으로 덮어쓰던 문제 수정 (R-022)
		}
		result.put("msg", "처리 되었습니다.");
		result.put("flag", "success");

		return result;
	}

	
	public int updateWikiStatus(Integer wikiIdx, Integer weUserIdx, String status) throws Throwable {
		WeWiki wiki = commonBIZ.getWikiInfo(wikiIdx);
		
		wiki.setWe_wiki_protect(status);
		wiki.setWe_upd_user(weUserIdx);
		wiki.setWe_upd_date(new Date());
		
		int result = 0;
		
		result = entityService.updateEntity(wiki);
		return result;
	}


}
