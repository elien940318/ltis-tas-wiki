package com.ltis.taswiki.web.frontend;

import java.io.IOException;
import java.io.InputStream;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * React 화면의 시작 파일 (R-019 7단계).
 *
 * 화면 빌드 결과(frontend/, Vite)는 클래스패스 app/(WAR 안 WEB-INF/classes/app/)에 들어간다(49. 전에는 WAR 루트 /app/).
 * /app/assets/**(해시 이름의 JS·CSS)는 TasWikiWebConfig의 리소스 핸들러가 내려 주고, 그 밖의 /app 아래 GET은 모두
 * index.html을 돌려준다(React Router가 주소를 보고 화면을 고른다). 클래스패스에서 읽으므로 실행형 WAR·외장 Tomcat·
 * (나중의) JAR에서 같게 동작하고, 외장 Tomcat의 기본 서블릿이 화면 파일을 보안 설정 밖에서 내려 줄 수 없다.
 * 접근 권한은 보안 설정의 맨 끝 /** 규칙(로그인 필요)을 따른다. 로그인 전 화면(/app/login, /app/join)과 /app/assets/**만
 * 비로그인에게 연다(41-login-join-screens, 사용자 결정 2026-11-26: 화면 파일에는 데이터·비밀 값이 없고 API는 로그인이 필요하다).
 */
@Controller
public class FrontendController {

	static final String INDEX_HTML = "app/index.html";

	private final ClassLoader classLoader;

	public FrontendController() {
		this(FrontendController.class.getClassLoader());
	}

	/** 시험용: 시작 파일을 찾을 클래스 로더 */
	FrontendController(ClassLoader classLoader) {
		this.classLoader = classLoader;
	}

	private static final Logger logger = LoggerFactory.getLogger(FrontendController.class);

	/** 로그인 전 화면. 이미 로그인했으면 대시보드로(41) */
	@RequestMapping(value = { "/app/login", "/app/join" }, method = RequestMethod.GET)
	public void guest(@LoginUser MemberSessionVo loginUser, HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (!loginUser.isGuest()) {
			response.sendRedirect("/app/dashboard");
			return;
		}
		index(request, response);
	}

	@RequestMapping(value = { "/app", "/app/**" }, method = RequestMethod.GET)
	public void index(HttpServletRequest request, HttpServletResponse response) throws IOException {
		InputStream in = classLoader.getResourceAsStream(INDEX_HTML);
		if (in == null) {
			// -Dskip.frontend=true로 빌드했거나 IDE에서 화면 빌드 없이 실행한 경우
			logger.warn("React 화면 빌드 결과가 없습니다: " + INDEX_HTML + " (mvn package로 다시 빌드하세요)");
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		try {
			response.setContentType("text/html;charset=UTF-8");
			// 새로 배포하면 바뀐 자산 이름을 바로 읽도록 시작 파일은 캐시하지 않는다(자산은 해시 이름이라 오래 캐시)
			response.setHeader("Cache-Control", "no-cache");
			StreamUtils.copy(in, response.getOutputStream());
		} finally {
			in.close();
		}
	}
}
