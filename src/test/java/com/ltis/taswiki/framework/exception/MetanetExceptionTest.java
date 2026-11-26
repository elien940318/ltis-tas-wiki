/**
 * @FileName  : MetanetExceptionTest.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 5.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.exception;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

import com.ltis.taswiki.framework.exception.MetanetException;
import com.ltis.taswiki.framework.exception.MetanetException.LogLevel;
import org.junit.Test;
import org.springframework.web.multipart.MultipartException;


/**
 * @author bluepoet
 *
 */
public class MetanetExceptionTest {

	@Test
	public void causeLogLevel_지정시() {
		MultipartException exception = new MultipartException("예외상황발생!");

		MetanetException ae = new MetanetException(exception);

		assertThat(ae.getLogLevel(), is(LogLevel.WARN));
	}

	@Test
	public void causeLogLevel_미지정시() {
		NullPointerException exception = new NullPointerException();

		MetanetException ae = new MetanetException(exception);

		assertThat(ae.getLogLevel(), is(MetanetException.DEFAULT_LOGLEVEL));
	}
}