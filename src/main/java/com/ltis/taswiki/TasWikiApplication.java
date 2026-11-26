package com.ltis.taswiki;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.gson.GsonAutoConfiguration;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.MultipartAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.error.ErrorMvcAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportResource;

/**
 * TAS Wiki 시작점 (R-015 5단계, sdd/02_plan/03_architecture/24-spring-boot.md).
 *
 * 기존 XML 설정을 그대로 가져온다(컴포넌트 스캔도 XML이 한다). Boot는 내장 Tomcat, 외부 설정(application.yml),
 * DataSource(HikariCP), 헬스 체크를 맡는다. XML이 직접 정의하는 기능의 자동 설정은 끈다:
 * - 보안: applicationContext-web-security.xml의 &lt;http&gt;. 보안 필터 등록(SecurityFilterAutoConfiguration)만 Boot가 한다
 * - MVC: applicationContext-servlet.xml이 핸들러 매핑·어댑터를 직접 선언한다(뷰 리졸버는 48에서 JSP와 함께 지움)
 * - Multipart: XML의 CommonsMultipartResolver(빈 이름 multipartResolver)
 * - 오류 페이지: TasWikiWebConfig의 ErrorPageRegistrar → ErrorPageController(/error, 48. 전에는 JSP)
 * - 트랜잭션: applicationContext-jdbc.xml의 &lt;tx:annotation-driven&gt;
 * - Gson: 앱이 옛 Gson 2.1을 직접 쓴다(자동 설정이 부르는 메서드가 없음)
 */
@SpringBootConfiguration
@EnableAutoConfiguration(exclude = {
		SecurityAutoConfiguration.class,
		UserDetailsServiceAutoConfiguration.class,
		ManagementWebSecurityAutoConfiguration.class,
		WebMvcAutoConfiguration.class,
		MultipartAutoConfiguration.class,
		ErrorMvcAutoConfiguration.class,
		TransactionAutoConfiguration.class,
		GsonAutoConfiguration.class })
@ImportResource({
		"classpath:spring/applicationContext/applicationContext-global-settings.xml",
		"classpath:spring/applicationContext/applicationContext-servlet.xml",
		"classpath:spring/security/applicationContext-web-security.xml" })
@Import(TasWikiWebConfig.class)
public class TasWikiApplication extends SpringBootServletInitializer {

	public static void main(String[] args) {
		SpringApplication.run(TasWikiApplication.class, args);
	}

	/** 외장 Tomcat에 WAR로 배포할 때. 실행형 WAR와 함께 유지한다(2026-11-26 49 사용자 결정, 확인은 sdd/99_toolchain/war) */
	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
		return builder.sources(TasWikiApplication.class);
	}
}
