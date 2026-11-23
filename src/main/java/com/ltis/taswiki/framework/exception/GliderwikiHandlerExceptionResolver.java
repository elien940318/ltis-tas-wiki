/**
 * @FileName  : GliderwikiHandlerExceptionResolver.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 5.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.exception;

import java.io.IOException;
import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import com.google.common.collect.Lists;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;

/**
 * 모든 예외를 잡아 처리하는 ExceptionResolver를 재정의함
 *
 * @author bluepoet
 *
 */
public class GliderwikiHandlerExceptionResolver implements HandlerExceptionResolver {

	Logger log = LoggerFactory.getLogger(GliderwikiHandlerExceptionResolver.class);

	private List<GliderwikiHandlerExceptionView> viewList = Lists.newArrayList();

	private MessageSourceAccessor messageSourceAccessor;

	public void setViewList(List<GliderwikiHandlerExceptionView> viewList) {
		this.viewList = viewList;
	}

	public void setMessageSourceAccessor(MessageSourceAccessor messageSourceAccessor) {
		this.messageSourceAccessor = messageSourceAccessor;
	}

	@Override
	public ModelAndView resolveException(HttpServletRequest request, HttpServletResponse response, Object handler,
			Exception ex) {
		if (ApiResponses.isApiRequest(request)) {
			return resolveApiException(response, ex);
		}

		GliderwikiException gliderwikiException = refineException(ex);
		logException(gliderwikiException);
		ModelAndView mav = generateView(request, gliderwikiException);
		setHttpResponseStatus(response, gliderwikiException);

		return mav;
	}

	/**
	 * REST API(/api/**)의 예외는 화면 대신 JSON 오류로 응답한다 (R-022, sdd/01_planning/05_api/api-conventions.md).
	 * 빈 ModelAndView를 돌려주면 DispatcherServlet이 화면을 그리지 않는다.
	 */
	protected ModelAndView resolveApiException(HttpServletResponse response, Exception ex) {
		int status;
		String code;
		String message;
		if (ex instanceof ApiException) {
			ApiException apiEx = (ApiException) ex;
			status = apiEx.getStatus();
			code = apiEx.getCode();
			message = apiEx.getMessage();
			log.info("API 오류 {} {}: {}", new Object[] { status, code, message });
		} else if (ex instanceof MissingServletRequestParameterException || ex instanceof TypeMismatchException
				|| ex instanceof HttpMessageNotReadableException || ex instanceof IllegalArgumentException) {
			status = HttpServletResponse.SC_BAD_REQUEST;
			code = "BAD_REQUEST";
			message = "요청 값이 올바르지 않습니다.";
			log.info("API 요청 오류: {}", ex.getMessage());
		} else if (ex instanceof HttpRequestMethodNotSupportedException) {
			status = HttpServletResponse.SC_METHOD_NOT_ALLOWED;
			code = "METHOD_NOT_ALLOWED";
			message = "지원하지 않는 요청 방식입니다.";
		} else {
			status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
			code = "INTERNAL_ERROR";
			message = "처리 중 오류가 발생했습니다. 관리자에게 문의하세요.";
			log.error("API 처리 중 오류", ex);
		}

		try {
			ApiResponses.writeError(response, status, code, message);
		} catch (IOException e) {
			log.error("API 오류 응답을 쓰지 못함", e);
		}
		return new ModelAndView();
	}

	protected GliderwikiException refineException(Exception ex) {
		if (ex instanceof GliderwikiException) {
			return (GliderwikiException) ex;
		}

		return new GliderwikiException(ex.getMessage(), ex);
	}

	protected void logException(GliderwikiException ex) {
		switch (ex.getLogLevel()) {
		case TRACE:
			log.trace(ex.getMessage(), ex);
			break;
		case DEBUG:
			log.debug(ex.getMessage(), ex);
			break;
		case INFO:
			log.info(ex.getMessage(), ex);
			break;
		case WARN:
			log.warn(ex.getMessage(), ex);
			break;
		default:
			log.error(ex.getMessage(), ex);
			break;
		}
	}

	protected ModelAndView generateView(HttpServletRequest request, GliderwikiException gliderwikiException) {
		String viewName = parseViewName(request, gliderwikiException);
		ModelAndView mav = new ModelAndView(viewName);
		String message = messageSourceAccessor.getMessage(gliderwikiException.getMessageCode(),
				gliderwikiException.getMessageArgs());

		mav.addObject("message", message);

		return mav;
	}

	protected String parseViewName(HttpServletRequest request, GliderwikiException gliderwikiException) {
		String prefix = "";
		String viewName = gliderwikiException.getViewName();

		for (GliderwikiHandlerExceptionView v : viewList) {
			if (v.isDefaultView()) {
				prefix = v.getPrefix();
			}

			if (v.match(request)) {
				prefix = v.getPrefix();
				if (v.getViewName() != null) {
					viewName = v.getViewName();
				}
				break;
			}
		}

		return prefix + viewName;
	}

	protected void setHttpResponseStatus(HttpServletResponse response, GliderwikiException gliderwikiException) {
		response.setStatus(gliderwikiException.getHttpStatusCode());
	}
}