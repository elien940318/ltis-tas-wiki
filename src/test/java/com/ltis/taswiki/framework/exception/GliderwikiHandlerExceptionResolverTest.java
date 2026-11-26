package com.ltis.taswiki.framework.exception;

import static org.junit.Assert.*;

import java.util.Locale;

import org.junit.Before;
import org.junit.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.ModelAndView;

/**
 * R-044: 화면 예외의 상태 코드와 안내 문구. 48부터 화면 요청은 요청 방식과 상관없이 sendError로 오류 화면(/error)에 맡긴다.
 */
public class GliderwikiHandlerExceptionResolverTest {

	private GliderwikiHandlerExceptionResolver resolver;

	@Before
	public void setUp() {
		StaticMessageSource messages = new StaticMessageSource();
		messages.addMessage(GliderwikiException.DEFAULT_MESSAGE_CODE, Locale.getDefault(), "기본 안내");
		messages.addMessage("exception.resource_not_found.message", Locale.getDefault(), "{0} 없음");
		messages.addMessage("exception.space_access_denied.message", Locale.getDefault(), "권한 없음");


		resolver = new GliderwikiHandlerExceptionResolver();
		resolver.setMessageSourceAccessor(new MessageSourceAccessor(messages, Locale.getDefault()));
	}

	@Test
	public void 화면_GET의_서버_오류는_sendError_500과_안내_문구() {
		MockHttpServletRequest request = get("/wiki/1");
		MockHttpServletResponse response = new MockHttpServletResponse();
		ModelAndView mav = resolver.resolveException(request, response, null, new NullPointerException("내부 정보"));

		assertTrue("화면을 그리지 않는다", mav.isEmpty());
		assertEquals(500, response.getStatus());
		assertTrue("sendError로 오류 화면에 맡긴다", response.isCommitted());
		assertEquals("기본 안내", request.getAttribute(GliderwikiHandlerExceptionResolver.ERROR_MESSAGE_ATTRIBUTE));
		assertNull("예외 메시지를 내보내지 않는다", response.getErrorMessage());
	}

	@Test
	public void 화면_GET의_요청_값_오류는_400() {
		MockHttpServletResponse response = new MockHttpServletResponse();
		resolver.resolveException(get("/wiki/abc"), response, null, new TypeMismatchException("abc", Integer.class));

		assertEquals(400, response.getStatus());
	}

	@Test
	public void GliderwikiException은_자기_상태를_쓴다() {
		MockHttpServletRequest request = get("/space/1");
		MockHttpServletResponse response = new MockHttpServletResponse();
		resolver.resolveException(request, response, null, new SpaceAccessDeniedException("x"));

		assertEquals(403, response.getStatus());
		assertEquals("권한 없음", request.getAttribute(GliderwikiHandlerExceptionResolver.ERROR_MESSAGE_ATTRIBUTE));
	}

	@Test
	public void GET_외_요청도_sendError와_안내_문구() {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/wiki/edit");
		MockHttpServletResponse response = new MockHttpServletResponse();
		ModelAndView mav = resolver.resolveException(request, response, null, new IllegalStateException("내부 정보"));

		assertTrue("화면을 그리지 않는다", mav.isEmpty());
		assertEquals(500, response.getStatus());
		assertTrue("sendError로 오류 화면에 맡긴다", response.isCommitted());
		assertEquals("기본 안내", request.getAttribute("message"));
	}

	private static MockHttpServletRequest get(String uri) {
		return new MockHttpServletRequest("GET", uri);
	}
}
