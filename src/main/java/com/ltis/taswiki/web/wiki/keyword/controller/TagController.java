/**
 * @FileName  : TagController.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 19.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 태그 클라우드 목록을 출력한다.
 */
package com.ltis.taswiki.web.wiki.keyword.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.ltis.taswiki.web.wiki.list.LegacyRedirects;


/**
 * 키워드 화면은 React(34-wiki-list-screens, R-019 9-1, 데이터는 GET /api/tags·/api/tags/wikis).
 * 옛 주소는 메뉴(we_menu)와 대시보드의 태그 구름 링크가 쓰므로 남겨 이동시킨다.
 *
 * @author yion
 */
@Controller
public class TagController {

	@RequestMapping(value = "/space/tag", method = RequestMethod.GET)
	public String tagCloud() {
		return "redirect:/app/tags";
	}

	@RequestMapping(value = "/space/tag/{tagName}", method = RequestMethod.GET)
	public String tagWikis(@PathVariable("tagName") String tagName) {
		return LegacyRedirects.tag(tagName);
	}
}
