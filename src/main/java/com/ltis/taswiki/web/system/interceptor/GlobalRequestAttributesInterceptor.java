/**
 * @FileName  : GlobalRequestAttributesInterceptor.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.interceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.framework.exception.GliderwikiException;
import com.ltis.taswiki.framework.util.Base64Coder;
import com.ltis.taswiki.framework.util.SecretKeyPBECipher;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.web.system.SessionService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;


/**
 * Request에 각종 기본 어트리뷰트를 추가해준다.
 *
 * @author bluepoet
 *
 */
public class GlobalRequestAttributesInterceptor extends HandlerInterceptorAdapter {
	Logger logger = LoggerFactory.getLogger(GlobalRequestAttributesInterceptor.class);

	private static final String IMG_TEMP_UPLOAD_ROOT_PATH_ATTR_NAME = "tempRootPath";
	private static final String IMG_REAL_UPLOAD_ROOT_PATH_ATTR_NAME = "realRootPath";
	private static final String LOGIN_USER_ATTR_NAME = "loginUser";

	private SessionService sessionService;
	private CommonService commonService;

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
		setUploadImgPath(request);
		addLoginUser(request);

		return true;
	}

	/**
	 * 로그인한 유저의 정보를 세팅한다.
	 *
	 * @param request
	 * @throws Throwable
	 */
	private void addLoginUser(HttpServletRequest request) {
		MemberSessionVo loginUser = sessionService.getLoginUser();
		// logger.debug("loginUser : {}", loginUser);
		request.setAttribute(LOGIN_USER_ATTR_NAME, loginUser);

		logger.debug("request.getRequestURI() :  "  +request.getRequestURI());
	}

	/**
	 * 첨부파일 이미지 임시루트와 실제루트 경로를 세팅
	 *
	 * @param request
	 */
	private void setUploadImgPath(HttpServletRequest request) {
		String tempImgRootPath = request.getSession().getServletContext().getRealPath("/resource/temp");
		String realImgRootPath = request.getSession().getServletContext().getRealPath("/resource/real");

		request.setAttribute(IMG_TEMP_UPLOAD_ROOT_PATH_ATTR_NAME, tempImgRootPath);
		request.setAttribute(IMG_REAL_UPLOAD_ROOT_PATH_ATTR_NAME, realImgRootPath);
	}

	public void setSessionService(SessionService sessionService) {
		this.sessionService = sessionService;
	}

	public void setCommonService(CommonService commonService) {
		this.commonService = commonService;
	}
}
