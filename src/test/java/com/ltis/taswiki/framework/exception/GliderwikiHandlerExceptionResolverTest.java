package com.ltis.taswiki.framework.exception;

import static org.junit.Assert.*;

import java.util.Arrays;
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
 * R-044: 화면 예외의 뷰 이름·상태 코드, GET 외 요청의 레이아웃 없는 오류 응답.
 * 오류 처리기 설정은 applicationContext-servlet.xml과 같게 만든다.
 */
public class GliderwikiHandlerExceptionResolverTest {

	private GliderwikiHandlerExceptionResolver resolver;

	@Before
	public void setUp() {
		StaticMessageSource messages = new StaticMessageSource();
		messages.addMessage(GliderwikiException.DEFAULT_MESSAGE_CODE, Locale.getDefault(), "기본 안내");
		messages.addMessage("exception.resource_not_found.message", Locale.getDefault(), "{0} 없음");
		messages.addMessage("exception.space_access_denied.message", Locale.getDefault(), "권한 없음");

		GliderwikiHandlerExceptionView space = new GliderwikiHandlerExceptionView();
		space.setPrefix("/error");
		space.setViewName("/space");
		space.setUriPatterns(Arrays.asList("^/space(.*)"));
		GliderwikiHandlerExceptionView defaultView = new GliderwikiHandlerExceptionView();
		defaultView.setPrefix("/error");
		defaultView.setDefaultView(true);

		resolver = new GliderwikiHandlerExceptionResolver();
		resolver.setViewList(Arrays.asList(space, defaultView));
		resolver.setMessageSourceAccessor(new MessageSourceAccessor(messages, Locale.getDefault()));
	}

	@Test
	public void 화면_GET의_서버_오류는_ERROR_뷰와_500() {
		MockHttpServletResponse response = new MockHttpServletResponse();
		ModelAndView mav = resolver.resolveException(get("/wiki/1"), response, null, new NullPointerException("내부 정보"));

		// 파일 이름 ERROR.jsp와 대소문자가 같아야 한다(전에는 /error/error라 리눅스에서 404)
		assertEquals("/error/ERROR", mav.getViewName());
		assertEquals(500, response.getStatus());
		assertEquals("기본 안내", mav.getModel().get("message"));
	}

	@Test
	public void 화면_GET의_요청_값_오류는_400() {
		MockHttpServletResponse response = new MockHttpServletResponse();
		resolver.resolveException(get("/wiki/abc"), response, null, new TypeMismatchException("abc", Integer.class));

		assertEquals(400, response.getStatus());
	}

	@Test
	public void GliderwikiException은_자기_상태와_뷰를_쓴다() {
		MockHttpServletResponse response = new MockHttpServletResponse();
		ModelAndView mav = resolver.resolveException(get("/wiki/1"), response, null, new SpaceAccessDeniedException("x"));

		assertEquals("/error/ERROR403", mav.getViewName());
		assertEquals(403, response.getStatus());
	}

	@Test
	public void 공간_경로는_space_뷰() {
		ModelAndView mav = resolver.resolveException(get("/space/abc"), new MockHttpServletResponse(), null,
				new IllegalStateException());

		assertEquals("/error/space", mav.getViewName());
	}

	@Test
	public void GET_외_요청은_레이아웃_없는_sendError와_안내_문구() {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/wiki/edit");
		MockHttpServletResponse response = new MockHttpServletResponse();
		ModelAndView mav = resolver.resolveException(request, response, null, new IllegalStateException("내부 정보"));

		assertTrue("화면을 그리지 않는다", mav.isEmpty());
		assertEquals(500, response.getStatus());
		assertTrue("sendError로 오류 페이지에 맡긴다", response.isCommitted());
		assertEquals("기본 안내", request.getAttribute("message"));
	}

	private static MockHttpServletRequest get(String uri) {
		return new MockHttpServletRequest("GET", uri);
	}
}
