/**
 * @FileName  : UserFavorService.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 사용자 즐겨찾기 
 */
package com.ltis.taswiki.web.user.service;

import java.util.List;

import com.ltis.taswiki.web.user.dao.UserFavorDao;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiFavoriteVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * [옛 구조] UserFavorService 구현.
 *
 * @author yion
 *
 */
@Service("userFavorService")
public class UserFavorServiceImpl implements UserFavorService {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private UserFavorDao userFavorDao;
	
	@Override
	public List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx) throws Throwable {
		
		return userFavorDao.getMyFavoriteSpaceList(weUserIdx);
	}
	
	
	@Override
	public List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx) throws Throwable {
		
		return userFavorDao.getMyFavoriteWikiList(weUserIdx);
	}
}
