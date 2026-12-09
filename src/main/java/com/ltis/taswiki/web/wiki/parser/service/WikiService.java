/**
 * @FileName  : WikiRegistService.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author yion

 * @변경이력    : 47-legacy-wiki-removal(2026-11-26) 옛 위키 저장·조회(옛 태그 파서)를 지우고 위키 즐겨찾기만 남김
 * @프로그램 설명 : 위키 즐겨찾기
 */
package com.ltis.taswiki.web.wiki.parser.service;

/**
 * [옛 구조] 위키 즐겨찾기 추가 서비스 인터페이스. 위키 보기 API가 쓴다.
 */
public interface WikiService {

	/**
	 * 위키 즐겨찾기 추가. 이미 있으면 -1
	 */
	int addFavorite(int loginUserIdx, int spaceIdx, int wikiIdx);
}
