package com.ltis.taswiki;

import java.io.File;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import javax.servlet.DispatcherType;
import javax.servlet.Filter;
import javax.servlet.ServletContext;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.boot.web.server.ErrorPage;
import org.springframework.boot.web.server.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.boot.web.servlet.filter.OrderedHiddenHttpMethodFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.context.support.ServletContextResource;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import com.ltis.taswiki.web.system.TasWikiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextListener;

import com.opensymphony.sitemesh.webapp.SiteMeshFilter;

/**
 * 전에 web.xml에 있던 필터·리스너·오류 페이지 (R-015 5단계). 내장 Tomcat은 web.xml을 읽지 않는다.
 *
 * 필터 순서(web.xml과 같음): 트랜잭션 안전망 → 문자 인코딩(Boot, server.servlet.encoding) → _method → 보안(Boot, -100) → SiteMesh.
 * 세션 쿠키 추적은 application.yml의 server.servlet.session.tracking-modes.
 */
@Configuration
public class TasWikiWebConfig {

	/** 요청이 끝날 때 스레드에 남은 트랜잭션을 정리하는 안전망(R-040). 다른 필터와 서블릿을 모두 감싸도록 맨 앞 */
	@Bean
	public FilterRegistrationBean<Filter> transactionLeakGuardFilterRegistration(
			@Qualifier("transactionLeakGuardFilter") Filter filter) {
		FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<Filter>(filter);
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
		registration.addUrlPatterns("/*");
		return registration;
	}

	/** _method=PUT·DELETE (게시글 수정 등). Boot의 순서(-10000)라 보안 필터보다 앞이다 */
	@Bean
	public OrderedHiddenHttpMethodFilter hiddenHttpMethodFilter() {
		return new OrderedHiddenHttpMethodFilter();
	}

	/**
	 * Boot는 Filter 타입 빈을 모두 서블릿 필터로 자동 등록한다. XML &lt;http&gt;가 만드는 보안 필터 빈(FilterChainProxy,
	 * FilterSecurityInterceptor 등)과 체인 안에서 쓰는 ipFilter(custom-filter)가 자동 등록되면 보안 체인 밖에서 한 번 더 실행된다
	 * (security="none"으로 연 정적 파일에도 인증을 요구해 500이 났다). 이 빈들의 자동 등록을 끈다.
	 * 보안 체인 자체는 Boot의 SecurityFilterAutoConfiguration이 DelegatingFilterProxy로 등록한다(-100, spring.security.filter.*).
	 */
	@Bean
	public static BeanFactoryPostProcessor securityFilterAutoRegistrationOff() {
		return beanFactory -> {
			BeanDefinitionRegistry registry = (BeanDefinitionRegistry) beanFactory;
			for (String name : beanFactory.getBeanNamesForType(Filter.class, true, false)) {
				String className = beanFactory.getBeanDefinition(name).getBeanClassName();
				boolean securityFilter = className != null && className.startsWith("org.springframework.security.");
				if (securityFilter || "ipFilter".equals(name)) {
					RootBeanDefinition off = new RootBeanDefinition(FilterRegistrationBean.class);
					off.getConstructorArgumentValues().addIndexedArgumentValue(0, new RuntimeBeanReference(name));
					off.getConstructorArgumentValues().addIndexedArgumentValue(1, new ServletRegistrationBean<?>[0]);
					off.getPropertyValues().add("enabled", false);
					registry.registerBeanDefinition(name + ".autoRegistrationOff", off);
				}
			}
		};
	}

	/** SiteMesh 2 데코레이터(WEB-INF/decorators.xml). 보안 필터 다음, 화면 요청과 포워드에만 */
	@Bean
	public FilterRegistrationBean<SiteMeshFilter> siteMeshFilterRegistration() {
		FilterRegistrationBean<SiteMeshFilter> registration = new FilterRegistrationBean<SiteMeshFilter>(new SiteMeshFilter());
		registration.setOrder(0);
		registration.addUrlPatterns("/*");
		registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST, DispatcherType.FORWARD));
		return registration;
	}

	/** 데이터 폴더의 저장된 첨부·이미지 (주소 /resource/real/**, R-030) */
	@Bean
	public ResourceHttpRequestHandler uploadRealResourceHandler(TasWikiPaths paths) {
		return dataDirResourceHandler(TasWikiPaths.realRoot());
	}

	/** 데이터 폴더의 임시 첨부·미리보기 (주소 /resource/temp/**, R-030) */
	@Bean
	public ResourceHttpRequestHandler uploadTempResourceHandler(TasWikiPaths paths) {
		return dataDirResourceHandler(TasWikiPaths.tempRoot());
	}

	/**
	 * React 화면의 JS·CSS (주소 /app/assets/**, R-019 7단계). WAR 안의 /app/assets/(frontend/ Vite 빌드 결과).
	 * 파일 이름에 내용 해시가 들어가므로 1년 캐시한다. 시작 파일 index.html은 FrontendController가 캐시 없이 내려 준다.
	 */
	@Bean
	public ResourceHttpRequestHandler frontendAssetResourceHandler(ServletContext servletContext) {
		ResourceHttpRequestHandler handler = new ResourceHttpRequestHandler();
		handler.setLocations(Collections.<Resource>singletonList(new ServletContextResource(servletContext, "/app/assets/")));
		handler.setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic());
		return handler;
	}

	/**
	 * 업로드 파일 주소는 그대로 두고 데이터 폴더(taswiki.data-dir)에서 내려준다. 접근 권한은 보안 설정의 규칙(로그인 필요)을 따른다.
	 * 컨트롤러 매핑보다 먼저 보도록 순서를 앞에 둔다(같은 주소를 쓰는 컨트롤러는 없다).
	 * React 화면의 자산(/app/assets/**)도 여기서 내려 준다. 그 밖의 /app/**는 FrontendController(컨트롤러 매핑).
	 */
	@Bean
	public SimpleUrlHandlerMapping uploadResourceHandlerMapping(TasWikiPaths paths, ServletContext servletContext) {
		Map<String, Object> urlMap = new LinkedHashMap<String, Object>();
		urlMap.put("/resource/real/**", uploadRealResourceHandler(paths));
		urlMap.put("/resource/temp/**", uploadTempResourceHandler(paths));
		urlMap.put("/app/assets/**", frontendAssetResourceHandler(servletContext));
		SimpleUrlHandlerMapping mapping = new SimpleUrlHandlerMapping(urlMap);
		mapping.setOrder(0);
		return mapping;
	}

	private static ResourceHttpRequestHandler dataDirResourceHandler(String dir) {
		ResourceHttpRequestHandler handler = new ResourceHttpRequestHandler();
		handler.setLocations(Collections.<Resource>singletonList(new FileSystemResource(dir + File.separator)));
		return handler;
	}

	/** 컨트롤러 밖(필터·JSP)에서도 RequestContextHolder를 쓸 수 있게 */
	@Bean
	public ServletListenerRegistrationBean<RequestContextListener> requestContextListener() {
		return new ServletListenerRegistrationBean<RequestContextListener>(new RequestContextListener());
	}

	/** web.xml의 error-page와 같은 JSP. 그 밖의 상태(405 등)는 기본 오류 페이지 ERROR.jsp(R-044, 전에는 Tomcat 기본 화면) */
	@Bean
	public ErrorPageRegistrar errorPageRegistrar() {
		return registry -> registry.addErrorPages(
				new ErrorPage(HttpStatus.BAD_REQUEST, "/WEB-INF/views/error/ERROR.jsp"),
				new ErrorPage(HttpStatus.FORBIDDEN, "/WEB-INF/views/error/ERROR403.jsp"),
				new ErrorPage(HttpStatus.NOT_FOUND, "/WEB-INF/views/error/ERROR404.jsp"),
				new ErrorPage(HttpStatus.INTERNAL_SERVER_ERROR, "/WEB-INF/views/error/ERROR.jsp"),
				new ErrorPage("/WEB-INF/views/error/ERROR.jsp"));
	}
}
