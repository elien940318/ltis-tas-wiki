/**
 * @FileName  : LoginUserWebArgumentResolver.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 7.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.argumentresolver;


import com.ltis.taswiki.web.system.security.AuthenticationUtils;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;


/**
 * {@link LoginUser} 어노테이션이 있는 컨트롤러 메소드에 로그인 사용자 객체를 주입해준다.
 * Spring 5에서 WebArgumentResolver(AnnotationMethodHandlerAdapter용) 대신 HandlerMethodArgumentResolver로 바꿨다(R-015).
 *
 * @author bluepoet
 *
 */
public class LoginUserWebArgumentResolver implements HandlerMethodArgumentResolver {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Override
	public boolean supportsParameter(MethodParameter param) {
		return param.hasParameterAnnotation(LoginUser.class);
	}

	@Override
	public Object resolveArgument(MethodParameter param, ModelAndViewContainer mavContainer, NativeWebRequest req,
			WebDataBinderFactory binderFactory) throws Exception {
		// 48: 전에는 JSP용 인터셉터(GlobalRequestAttributesInterceptor)가 요청 속성에 넣은 값을 읽었다
		MemberSessionVo loginUser = AuthenticationUtils.getMetanetUser();
		logger.debug("LoginUserWebArgumentResolver : {}", loginUser);

		if (loginUser == null) {
			loginUser = MemberSessionVo.GUEST_USER.getGuestUser();
		}

		return loginUser;
	}
}