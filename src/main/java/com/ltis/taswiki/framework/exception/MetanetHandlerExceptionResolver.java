/**
 * @FileName  : MetanetHandlerExceptionResolver.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 5.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.exception;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;

/**
 * 화면 요청의 예외를 상태 코드로 바꿔 오류 화면(/error)으로 넘기는 예외 처리기(안내 문구는 요청 속성 message).
 *
 * 모든 예외를 잡아 처리하는 ExceptionResolver를 재정의함
 *
 * @author bluepoet
 *
 */
public class MetanetHandlerExceptionResolver implements HandlerExceptionResolver {

	/** 오류 화면에 보일 안내 문구의 요청 속성 이름(ErrorPageController가 읽는다) */
	public static final String ERROR_MESSAGE_ATTRIBUTE = "message";

	Logger log = LoggerFactory.getLogger(MetanetHandlerExceptionResolver.class);

	private MessageSourceAccessor messageSourceAccessor;

	public void setMessageSourceAccessor(MessageSourceAccessor messageSourceAccessor) {
		this.messageSourceAccessor = messageSourceAccessor;
	}

	@Override
	public ModelAndView resolveException(HttpServletRequest request, HttpServletResponse response, Object handler,
			Exception ex) {
		if (ApiResponses.isApiRequest(request)) {
			return resolveApiException(response, ex);
		}

		MetanetException metanetException = refineException(ex);
		logException(metanetException);
		int status = httpStatusOf(ex, metanetException);

		// 화면 요청은 요청 방식과 상관없이 오류 화면(ErrorPageController, /error)에 맡긴다(48. 전에는 GET이면 JSP 오류 화면).
		// 안내 문구만 요청 속성으로 넘기고, 예외의 메시지·원인은 내보내지 않는다(R-044)
		request.setAttribute(ERROR_MESSAGE_ATTRIBUTE, messageOf(metanetException));
		try {
			response.sendError(status);
		} catch (IOException e) {
			log.error("오류 응답을 쓰지 못함", e);
		}
		return new ModelAndView();
	}

	/**
	 * 화면 오류의 상태 코드 (R-044). MetanetException(하위 클래스 포함)은 자기 값, 감싼 예외는 요청 오류 400·
	 * 지원하지 않는 방식 405·그 밖은 500. 전에는 감싼 예외도 MetanetException 기본값 400이었다.
	 */
	protected int httpStatusOf(Exception ex, MetanetException metanetException) {
		if (ex instanceof MetanetException) {
			return metanetException.getHttpStatusCode();
		}
		if (isBadRequest(ex)) {
			return HttpServletResponse.SC_BAD_REQUEST;
		}
		if (ex instanceof HttpRequestMethodNotSupportedException) {
			return HttpServletResponse.SC_METHOD_NOT_ALLOWED;
		}
		return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
	}

	/** 요청 값이 잘못된 예외 (화면·API 공통) */
	static boolean isBadRequest(Exception ex) {
		return ex instanceof MissingServletRequestParameterException || ex instanceof TypeMismatchException
				|| ex instanceof BindException || ex instanceof HttpMessageNotReadableException
				|| ex instanceof IllegalArgumentException;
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
		} else if (ex instanceof SpaceAccessDeniedException) {
			// R-043: 공간 권한 없음
			status = HttpServletResponse.SC_FORBIDDEN;
			code = "FORBIDDEN";
			message = "권한이 없습니다.";
			log.info("API 권한 없음: {}", ex.getMessage());
		} else if (ex instanceof ResourceNotFoundException) {
			status = HttpServletResponse.SC_NOT_FOUND;
			code = "NOT_FOUND";
			message = "대상을 찾을 수 없습니다.";
			log.info("API 대상 없음: {}", ex.getMessage());
		} else if (isBadRequest(ex)) {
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

	protected MetanetException refineException(Exception ex) {
		if (ex instanceof MetanetException) {
			return (MetanetException) ex;
		}

		return new MetanetException(ex.getMessage(), ex);
	}

	protected void logException(MetanetException ex) {
		if (ex instanceof SpaceAccessDeniedException) {
			// R-043: 권한 거부는 정상 흐름이라 스택 없이 한 줄만 남긴다
			log.info(ex.getMessage());
			return;
		}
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

	/** 화면에 보일 안내 문구(메시지 코드). 예외 자체의 메시지·원인은 화면에 내보내지 않는다 */
	protected String messageOf(MetanetException metanetException) {
		return messageSourceAccessor.getMessage(metanetException.getMessageCode(),
				metanetException.getMessageArgs());
	}

}