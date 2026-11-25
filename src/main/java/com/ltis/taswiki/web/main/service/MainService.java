/**
 * @FileName  : MainService.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 11.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.main.service;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import com.ltis.taswiki.util.RequestManager;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.VisitCounter;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.main.dao.MainDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;


/**
 * @author bluepoet
 *
 */
@Service("mainService")
@Transactional(propagation = Propagation.REQUIRED, readOnly = true)
public class MainService {

	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Resource(name = "entityService")
	private EntityService entityService;

	@Resource(name = "mainDao")
	private MainDao mainDao;

	@Resource(name = "requestManager")
	private RequestManager requestManager;

	public List getAllTagList() throws Throwable {
		WeWikiTag tags = new WeWikiTag();
		return entityService.getListEntity(tags);
	}

	/**
	 * 대시보드 내 활동 내역 - 사용안함 
	 * @param userIdx
	 * @return
	 
	public List<Map<String, String>> getMyActionList(Integer userIdx) {
		return mainDao.getMyActionList(userIdx);
	}
	*/

	public List<Map<String, String>> getHomeWikiList(String listType) {
		return mainDao.getHomeWikiList(listType);
	}

	public int getWikiCount() {
		return mainDao.getWikiCount();
	}

	public int getTagCount() {
		return mainDao.getTagCount();
	}

	public int getMyWikiCount(int userIdx) {
		return mainDao.getMyWikiCount(userIdx);
	}

	public int getMyPeopleCount(int userIdx) {
		return mainDao.getMyPeopleCount(userIdx);
	}

	public int getToMePeopleCount(int userIdx) {
		return mainDao.getToMePeopleCount(userIdx);
	}

	/**
	 * 나의 오늘방문카운트와 토탈카운트수를 구해온다.
	 * @return List<Integer>
	 */
	public Map<String, Integer> getVisitCount(HttpServletRequest request) {
		VisitCounter visitCounter = new VisitCounter(request);

		return visitCounter.getAllVisitCountInfo();
	}
}