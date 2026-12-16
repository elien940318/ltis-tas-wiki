/**
 * @FileName  : UserFavorBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 사용자 즐겨찾기 
 */
package com.ltis.taswiki.web.user.biz;

import java.util.List;

import com.ltis.taswiki.web.user.biz.dao.UserFavorDQM;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.common.biz.dao.vo.WikiFavoriteVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ltis.taswiki.web.user.svc.UserFavorSVC;
import com.ltis.taswiki.web.user.svc.impl.UserFavorSVCImpl;


/**
 * [옛 구조] 내 즐겨찾기 목록 업무 로직. /api/me/favorites가 쓴다.
 *
 * R-091 90에서 옛 {@code UserFavorService}·{@code UserFavorServiceImpl}의 이름을 바꿨다. 트랜잭션은 {@code UserFavorSVCImpl}(컨트롤러 → UserFavorSVC → UserFavorSVCImpl → 이 클래스).
 * @author yion
 *
 */
@Component
public class UserFavorBIZ {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private UserFavorDQM userFavorDQM;
	
	public List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx) throws Throwable {
		
		return userFavorDQM.getMyFavoriteSpaceList(weUserIdx);
	}
	
	
	public List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx) throws Throwable {
		
		return userFavorDQM.getMyFavoriteWikiList(weUserIdx);
	}
}
