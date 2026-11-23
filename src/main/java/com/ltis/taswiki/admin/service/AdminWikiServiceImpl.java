/**
 * @FileName  : AdminWikiServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import com.ltis.taswiki.framework.util.TransactionUtil;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import com.ltis.taswiki.admin.dao.AdminSpaceDao;
import com.ltis.taswiki.admin.dao.AdminWikiDao;
import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeGroupUser;
import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;


/**
 * @author yion
 *
 */
@Service("adminWikiService")
public class AdminWikiServiceImpl implements AdminWikiService {
	
Logger logger = LoggerFactory.getLogger(this.getClass());
	
	// 트랜잭션 처리 선언
	@Inject
	private PlatformTransactionManager tx;

	@Autowired
	private EntityService entityService;
	
	@Autowired
	private AdminWikiDao adminWikiDao;
	
	@Autowired
	private CommonService commonService;
	
	@Autowired
	private AdminSpaceDao adminSpaceDao;
	
	@Autowired
	private AdminKeywordService adminKeywordService;


	@Override
	public List<WeWiki> getWikiSearchList(String weUserNick, String weWikiTitle, String weWikiText, String weSpaceName) throws Throwable {
		return adminWikiDao.getWikiSearchList(weUserNick, weWikiTitle, weWikiText, weSpaceName);
	}

	
	@Override
	public Object[] getWikiDetailInfo(Integer weWikiIdx, String attrId) throws Throwable {
		
		//1. 위키 정보 조회 
		WeWiki weWiki = adminWikiDao.getWikiDetailInfo(weWikiIdx);	
		
		
		//2. 위키의 공간 정보 조회 
		WeSpace weSpace = adminSpaceDao.getSpaceDetailInfo(weWiki.getWe_space_idx());	
		
		//3. 공간에 접근 가능한 그룹 (추후)
		
		//4. 공간에 접근 가능한 사용자 리스트 (추후)
		
		Object[] returnArrayObject = new Object[3];
		
		returnArrayObject[0] = weWiki;	// 위키 정보 
		returnArrayObject[1] = weSpace;	// 공간 정보    
		returnArrayObject[2] = attrId;		   
		
		return returnArrayObject;		
	}


	@Override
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
				result = adminWikiDao.updateWeWikiByAdmin(domain);
			} catch (Exception e) {
				e.printStackTrace();
			}
			
		}
		
		return result;
	}

	@SuppressWarnings("unchecked")
	@Override
	public Map<String, Object> entityDeleteWiki(Integer wikiIdx, Integer wikiRevision, Integer weUserIdx) throws Throwable {
		// TODO Auto-generated method stub
		// 위키 태그(키워드) 삭제
		Map<String, Object> result = new HashMap<String, Object>();
		WeWiki domain = new WeWiki();
		domain.setWe_wiki_idx( wikiIdx );
		domain.setWe_use_yn("N");
		domain.setWe_upd_user(weUserIdx);
		domain.setWe_wiki_protect("9");		// 관리자 삭제 
		
		TransactionStatus status = tx.getTransaction(new DefaultTransactionDefinition());
		try { // R-040: 본문을 try/finally로 감쌈(들여쓰기는 그대로 둠)
		
		try {
			//위키 삭제
			adminWikiDao.updateWeWikiByAdmin( domain );
			//태그(키워드)삭제
			adminKeywordService.deleteKeywordWiki(wikiIdx, wikiRevision, weUserIdx);
			
			tx.commit(status);
		} catch (Exception e) {
			e.printStackTrace();
			result.put("msg", "실패했습니다. 관리자에게 문의하세요.");
			result.put("flag", "fail");
			logger.error("***위키삭제 처리중  Error " + e.getCause());
			TransactionUtil.rollbackIfActive(tx, status);
			return result;	// 실패 메시지를 성공으로 덮어쓰던 문제 수정 (R-022)
		}
		result.put("msg", "처리 되었습니다.");
		result.put("flag", "success");
		
		return result;
		} finally {
			// 어떤 경로로 빠져나가든 끝나지 않은 트랜잭션은 롤백한다 (R-040)
			TransactionUtil.rollbackIfActive(tx, status);
		}
	}

	
	public int updateWikiStatus(Integer wikiIdx, Integer weUserIdx, String status) throws Throwable {
		WeWiki wiki = commonService.getWikiInfo(wikiIdx);
		
		wiki.setWe_wiki_protect(status);
		wiki.setWe_upd_user(weUserIdx);
		wiki.setWe_upd_date(new Date());
		
		int result = 0;
		
		result = entityService.updateEntity(wiki);
		return result;
	}


	@Override
	public List<WeWiki> getWikiListMonth(Date month) throws Throwable {

		return adminWikiDao.getWikiListMonth(month);
	}
	
}
