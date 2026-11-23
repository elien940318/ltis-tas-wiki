/**
 * @FileName  : GliderWikiFunctions.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 10.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.util;

import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * @author bluepoet
 *
 */
public class GliderWikiFunctionsTest {

	Logger logger = LoggerFactory.getLogger(GliderWikiFunctionsTest.class);

	@Test
	public void changeDateFormat() {
		Date date = new GregorianCalendar(2026, Calendar.NOVEMBER, 22).getTime();
		assertThat(DateUtil.getDate(date, "yyyy.MM.dd"), is("2026.11.22"));
	}

	@Test
	public void cutAndRemoveTag() {
		String beforeStr = "<div class='c-F' role='tooltip' style='display: none;'><div class='c-F-RE'>프로필 보기</div><div class='c-F-Ia'><div class='c-F-ja'></div><div class='c-F-na'></div></div></div>";
		String afterStr = StringUtil.cutAndRemoveTag(beforeStr, 200);
		System.out.println("afterStr : " + afterStr);

		assertThat(afterStr, is("프로필 보기"));

	}

	@Test
	public void escapeJs_따옴표와_HTML_특수문자를_유니코드로() {
		// onclick="f('${gf:js(name)}')" 안에서 문자열을 끝내거나 속성을 끝낼 수 없어야 한다
		assertThat(GliderWikiFunctions.escapeJs("a'\"<i>&b"), is("a\\u0027\\u0022\\u003ci\\u003e\\u0026b"));
		assertThat(GliderWikiFunctions.escapeJs("</script>"), is("\\u003c\\u002fscript\\u003e"));
		assertThat(GliderWikiFunctions.escapeJs("a\\b\r\n"), is("a\\\\b\\r\\n"));
	}

	@Test
	public void escapeJs_한글과_null() {
		assertThat(GliderWikiFunctions.escapeJs("첨부 파일.txt"), is("첨부 파일.txt"));
		assertThat(GliderWikiFunctions.escapeJs(null), is(""));
	}
}
