/**
 * @FileName  : MenuDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 24. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeMenu;


/**
 * [지울 후보] 옛 권한별 하위 메뉴 쿼리 인터페이스. 구현(MenuDaoImpl) 밖에서 쓰는 곳이 없다(헤더 메뉴는 AdminSystemDao).
 *
 * @author yion
 *
 */
public interface MenuDao {

	/**
	 * @param weMenuIdx
	 * @param weUserIdx
	 * @return
	 */
//	List<WeMenu> getSubMenuByAuth(Integer weMenuIdx, Integer weUserIdx, Integer weGrade) throws Throwable;

}
