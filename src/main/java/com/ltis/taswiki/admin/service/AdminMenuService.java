/**
 * @FileName  : MenuService.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 25. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.List;

import com.ltis.taswiki.web.domain.WeMenu;
import com.ltis.taswiki.web.vo.BaseObjectBean;


/**
 * @author yion
 *
 */
public interface AdminMenuService {
	
	/**
	 * 메뉴 타입에 따른 목록을 조회한다. S:시스템, M:메인메뉴, T:타이틀메뉴, C:서브메뉴
	 * @param menuType
	 * @return
	 * @throws Throwable
	 */
	public List<WeMenu> getMenuListByType(String menuType) throws Throwable;
	
	/**
	 * 서브 메뉴 리스트를 조회한다. 
	 * @param weMenuIdx
	 * @return
	 * @throws Throwable
	 */
	public List<WeMenu> getSubMenuList(Integer weMenuIdx) throws Throwable;
	
	
	/**
	 * 메인 메뉴를 저장한다. 
	 * @param weMenuName
	 * @param weMenuType
	 * @param weMenuUrl
	 * @param weMenuOrderIdx
	 * @param weAccessLevel
	 * @return
	 * @throws Throwable
	 */
	public BaseObjectBean insertMenu(String weMenuName, String weMenuType, String weMenuUrl, String weMenuOrderIdx, String weAccessLevel) throws Throwable;
	
	

	/**
	 * 선택한 메뉴 정보를 조회한다. 
	 * @param weMenuIdx
	 * @return
	 * @throws Throwable
	 */
	public WeMenu getMenuInfo(Integer weMenuIdx) throws Throwable;
	
	
	/**
	 * 선택한 메뉴 정보를 삭제 한다. 
	 * @param weMenuIdx
	 * @return
	 * @throws Throwable
	 */
	public BaseObjectBean deleteMenu(Integer weMenuIdx) throws Throwable;

	/**
	 * 메뉴 정보 수정 
	 * @param weMenuName
	 * @param weMenuType
	 * @param weMenuUrl
	 * @param weMenuOrderIdx
	 * @param weAccessLevel
	 * @return
	 * @throws Throwable
	 */
	public BaseObjectBean updateMenu(Integer weMenuIdx, String weMenuName, String weMenuType, String weMenuUrl, String weMenuOrderIdx, String weAccessLevel) throws Throwable;
}
