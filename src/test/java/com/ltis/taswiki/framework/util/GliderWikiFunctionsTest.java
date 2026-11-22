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
}
