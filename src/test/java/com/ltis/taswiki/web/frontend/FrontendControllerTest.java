package com.ltis.taswiki.web.frontend;

import static org.junit.Assert.*;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * R-019: /app 아래 GET은 React 시작 파일(클래스패스 app/index.html, 49)을 캐시 없이 돌려주고, 빌드 결과가 없으면 404.
 */
public class FrontendControllerTest {

	@Rule
	public TemporaryFolder webRoot = new TemporaryFolder();


	@Test
	public void 시작_파일을_캐시_없이_돌려준다() throws Exception {
		File app = webRoot.newFolder("app");
		Files.write(new File(app, "index.html").toPath(), "<div id=\"root\"></div>".getBytes(StandardCharsets.UTF_8));
		MockHttpServletResponse response = new MockHttpServletResponse();

		controller().index(request("/app/favorites"), response);

		assertEquals(200, response.getStatus());
		assertEquals("text/html;charset=UTF-8", response.getContentType());
		assertEquals("no-cache", response.getHeader("Cache-Control"));
		assertEquals("<div id=\"root\"></div>", response.getContentAsString());
	}

	@Test
	public void 빌드_결과가_없으면_404() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();

		controller().index(request("/app"), response);

		assertEquals(404, response.getStatus());
	}

	/** 임시 폴더만 보는 클래스 로더(부모 없음): 폴더의 app/index.html이 클래스패스의 시작 파일 */
	private FrontendController controller() throws Exception {
		return new FrontendController(new URLClassLoader(new URL[] { webRoot.getRoot().toURI().toURL() }, null));
	}

	private static MockHttpServletRequest request(String uri) {
		return new MockHttpServletRequest("GET", uri);
	}
}
