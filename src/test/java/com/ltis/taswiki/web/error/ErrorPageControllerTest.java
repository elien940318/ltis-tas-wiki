package com.ltis.taswiki.web.error;

import static org.junit.Assert.*;

import javax.servlet.RequestDispatcher;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.ltis.taswiki.framework.exception.MetanetHandlerExceptionResolver;

/**
 * 48: JSP 오류 화면을 대신하는 /error. 화면 요청은 HTML, /api/**는 JSON, 문구는 이스케이프한다.
 */
public class ErrorPageControllerTest {

	private final ErrorPageController controller = new ErrorPageController();

	@Test
	public void 화면_요청의_404는_HTML_기본_문구() throws Exception {
		MockHttpServletResponse response = run(errorRequest("GET", "/no/such", 404));

		assertEquals(404, response.getStatus());
		assertTrue(response.getContentType().startsWith("text/html"));
		String body = response.getContentAsString();
		assertTrue(body.contains("페이지를 찾을 수 없습니다"));
		assertTrue(body.contains("<title>페이지를 찾을 수 없습니다 - 지방세Wiki</title>")); // 86 (R-089)
		assertTrue(body.contains("<a href=\"/\">처음으로</a>"));
	}

	@Test
	public void 예외_처리기의_안내_문구를_이스케이프해서_보인다() throws Exception {
		MockHttpServletRequest request = errorRequest("POST", "/space/1", 403);
		request.setAttribute(MetanetHandlerExceptionResolver.ERROR_MESSAGE_ATTRIBUTE, "<script>x</script> 권한");
		String body = run(request).getContentAsString();

		assertTrue(body.contains("&lt;script&gt;x&lt;/script&gt; 권한"));
		assertFalse(body.contains("<script>"));
		assertTrue(body.contains("권한이 없습니다"));
	}

	@Test
	public void API_주소의_오류는_JSON() throws Exception {
		MockHttpServletResponse response = run(errorRequest("DELETE", "/api/no-such", 404));

		assertEquals(404, response.getStatus());
		assertTrue(response.getContentType().startsWith("application/json"));
		assertEquals("{\"error\":{\"code\":\"NOT_FOUND\",\"message\":\"주소가 바뀌었거나 지워졌습니다.\"}}",
				response.getContentAsString());
	}

	@Test
	public void 서버_오류는_500_문구이고_직접_열면_404() throws Exception {
		assertTrue(run(errorRequest("GET", "/x", 500)).getContentAsString().contains("처리 중 오류가 발생했습니다"));
		assertEquals(404, run(new MockHttpServletRequest("GET", "/error")).getStatus());
	}

	private MockHttpServletResponse run(MockHttpServletRequest request) throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		controller.error(request, response);
		return response;
	}

	private static MockHttpServletRequest errorRequest(String method, String uri, int status) {
		MockHttpServletRequest request = new MockHttpServletRequest(method, "/error");
		request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, status);
		request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, uri);
		return request;
	}
}
