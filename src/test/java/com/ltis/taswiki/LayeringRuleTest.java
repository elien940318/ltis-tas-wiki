package com.ltis.taswiki;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

/**
 * 서비스·데이터 계층 이름 규칙 검사(R-091 88, 89·90에서 규칙 더함). 규칙은 sdd/01_planning/03_architecture/application-layering.md.
 * 앱 클래스(테스트 클래스 제외)를 이름 접미사로 모아 구조·의존 방향·매퍼 XML을 확인한다.
 */
public class LayeringRuleTest {

	/** 92: 매퍼 XML은 인터페이스 옆(resources 같은 경로). 공통 조각은 공통 패키지에 하나 */
	private static final String COMMON_SQL_PATH = "com/ltis/taswiki/web/common/biz/dao/CommonSQL.xml";
	private static final List<Class<?>> CLASSES = new ArrayList<Class<?>>();
	private static String mybatisConfig;

	@BeforeClass
	public static void scan() throws Exception {
		PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
		CachingMetadataReaderFactory readers = new CachingMetadataReaderFactory(resolver);
		ClassLoader loader = LayeringRuleTest.class.getClassLoader();
		for (Resource r : resolver.getResources("classpath*:com/ltis/taswiki/**/*.class")) {
			if (r.getURL().toString().contains("test-classes")) {
				continue;
			}
			MetadataReader reader = readers.getMetadataReader(r);
			String name = reader.getClassMetadata().getClassName();
			if (name.indexOf('$') < 0 && !name.endsWith("package-info")) {
				CLASSES.add(Class.forName(name, false, loader));
			}
		}
		mybatisConfig = read("spring/mybatis/mybatis-config.xml");
	}

	private static String read(String path) throws IOException {
		InputStream in = LayeringRuleTest.class.getClassLoader().getResourceAsStream(path);
		if (in == null) {
			return null;
		}
		try {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} finally {
			in.close();
		}
	}

	private static List<Class<?>> endingWith(String suffix) {
		List<Class<?>> out = new ArrayList<Class<?>>();
		for (Class<?> c : CLASSES) {
			if (c.getSimpleName().endsWith(suffix)) {
				out.add(c);
			}
		}
		return out;
	}

	private static boolean isMapperName(Class<?> c) {
		return c.getSimpleName().endsWith("DEM") || c.getSimpleName().endsWith("DQM");
	}

	private static void check(List<String> errors) {
		if (!errors.isEmpty()) {
			fail(String.join("\n", errors));
		}
	}

	@Test
	public void 시범_대시보드가_있다() {
		assertTrue("SVC가 하나도 없다", !endingWith("SVC").isEmpty());
		assertTrue("BIZ가 하나도 없다", !endingWith("BIZ").isEmpty());
		assertTrue("DQM이 하나도 없다", !endingWith("DQM").isEmpty());
	}

	@Test
	public void DEM_DQM은_Mapper_인터페이스이고_Mapper는_DEM_DQM이다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : CLASSES) {
			boolean named = isMapperName(c);
			boolean mapper = c.isAnnotationPresent(Mapper.class);
			if (named && !(c.isInterface() && mapper)) {
				errors.add(c.getName() + ": DEM·DQM은 @Mapper 인터페이스여야 한다");
			}
			if (mapper && !named) {
				errors.add(c.getName() + ": @Mapper 인터페이스 이름은 테이블DEM 또는 업무DQM이어야 한다");
			}
		}
		check(errors);
	}

	@Test
	public void 매퍼마다_같은_이름의_XML이_등록되어_있고_메서드마다_문장이_있다() throws Exception {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : CLASSES) {
			if (!c.isAnnotationPresent(Mapper.class)) {
				continue;
			}
			String path = c.getName().replace('.', '/') + ".xml";
			String xml = read(path);
			if (xml == null) {
				errors.add(c.getName() + ": " + path + " 이 없다");
				continue;
			}
			if (!xml.contains("namespace=\"" + c.getName() + "\"")) {
				errors.add(path + ": namespace가 " + c.getName() + " 이어야 한다");
			}
			if (!mybatisConfig.contains("\"" + path + "\"")) {
				errors.add(path + ": mybatis-config.xml의 <mappers>에 등록되지 않았다");
			}
			for (Method m : c.getDeclaredMethods()) {
				if (!m.isDefault() && !Modifier.isStatic(m.getModifiers()) && !xml.contains("id=\"" + m.getName() + "\"")) {
					errors.add(path + ": 메서드 " + m.getName() + " 의 문장(id)이 없다");
				}
			}
		}
		check(errors);
	}

	/** 89: 옛 기능별 XML(문자열 문장 이름)이 남지 않게. 92: XML은 매퍼 인터페이스 옆에만, 공통 조각은 CommonSQL.xml 하나 */
	@Test
	public void 앱_패키지의_XML은_인터페이스_옆_매퍼이거나_공통_조각이다() throws Exception {
		List<String> errors = new ArrayList<String>();
		Resource[] xmls = new PathMatchingResourcePatternResolver().getResources("classpath*:com/ltis/taswiki/**/*.xml");
		assertTrue("매퍼 XML이 없다", xmls.length > 0);
		for (Resource r : xmls) {
			String url = r.getURL().toString();
			if (url.contains("test-classes")) {
				continue;
			}
			String path = url.substring(url.lastIndexOf("com/ltis/taswiki/"));
			if (!path.contains("/biz/dao/") && !path.contains("/sql/") && !path.matches(".*D[EQ]M\\.xml")) {
				continue; // 매퍼가 아닌 설정 XML(메시지·보안)
			}
			boolean mapper = false;
			for (Class<?> c : CLASSES) {
				mapper |= c.isAnnotationPresent(Mapper.class) && path.equals(c.getName().replace('.', '/') + ".xml");
			}
			if (!mapper && !COMMON_SQL_PATH.equals(path)) {
				errors.add(path + ": 같은 경로·이름의 매퍼 인터페이스가 없는 XML. 매퍼 인터페이스 옆 또는 " + COMMON_SQL_PATH + "에 둔다");
			}
			if (!mybatisConfig.contains("\"" + path + "\"")) {
				errors.add(path + ": mybatis-config.xml의 <mappers>에 등록되지 않았다");
			}
		}
		check(errors);
	}

	/** 92(R-092): 기능 패키지 아래 svc(SVC)·svc.impl(SVCImpl)·biz(BIZ)·biz.dao(DEM·DQM)에 둔다. SVC·SVCImpl·BIZ 짝은 같은 기능 패키지 */
	@Test
	public void 계층마다_정한_폴더에_있다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : CLASSES) {
			String name = c.getSimpleName();
			String pkg = c.getPackage().getName();
			String want = name.endsWith("SVCImpl") ? ".svc.impl" : name.endsWith("SVC") ? ".svc"
					: name.endsWith("BIZ") ? ".biz" : isMapperName(c) ? ".biz.dao" : null;
			if (want != null && !pkg.endsWith(want)) {
				errors.add(c.getName() + ": " + want.substring(1) + " 패키지에 있어야 한다");
			}
			if (name.endsWith("SVCImpl") || name.endsWith("SVC")) {
				String feature = pkg.replaceAll("\\.svc(\\.impl)?$", "");
				String base = name.replaceAll("SVC(Impl)?$", "");
				boolean pair = false;
				for (Class<?> b : CLASSES) {
					pair |= b.getName().equals(feature + ".biz." + base + "BIZ");
				}
				if (!pair) {
					errors.add(c.getName() + ": 같은 기능 패키지의 biz에 " + base + "BIZ가 없다");
				}
			}
		}
		check(errors);
	}

	@Test
	public void SVC는_인터페이스이고_SVCImpl은_그것을_구현한_Service다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : endingWith("SVC")) {
			if (!c.isInterface()) {
				errors.add(c.getName() + ": SVC는 인터페이스여야 한다");
			}
			// 92: 구현은 svc.impl 패키지(SpaceViewSVC → svc.impl.SpaceViewSVCImpl)
			if (!CLASSES.contains(classOrNull(c.getPackage().getName() + ".impl." + c.getSimpleName() + "Impl"))) {
				errors.add(c.getName() + ": 구현 클래스 impl." + c.getSimpleName() + "Impl 이 없다");
			}
		}
		for (Class<?> c : endingWith("SVCImpl")) {
			String svcPkg = c.getPackage().getName().replaceAll("\\.impl$", "");
			Class<?> svc = classOrNull(svcPkg + "." + c.getSimpleName().substring(0, c.getSimpleName().length() - "Impl".length()));
			if (c.isInterface() || Modifier.isAbstract(c.getModifiers()) || !c.isAnnotationPresent(Service.class)) {
				errors.add(c.getName() + ": SVCImpl은 @Service 클래스여야 한다");
			}
			if (svc == null || !svc.isAssignableFrom(c)) {
				errors.add(c.getName() + ": 상위 svc 패키지의 " + c.getSimpleName().replace("Impl", "") + " 를 구현해야 한다");
			}
		}
		check(errors);
	}

	@Test
	public void BIZ는_Component_클래스다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : endingWith("BIZ")) {
			if (c.isInterface() || Modifier.isAbstract(c.getModifiers()) || !c.isAnnotationPresent(Component.class)) {
				errors.add(c.getName() + ": BIZ는 @Component 클래스여야 한다");
			}
		}
		check(errors);
	}

	/** 90: 표준 구조 밖에 두는 공통 서비스(application-layering.md "공통 서비스"). 새 업무 서비스는 여기에 넣지 않고 SVC·SVCImpl·BIZ로 만든다 */
	private static final List<String> COMMON_SERVICES = Arrays.asList("SpacePermissionService", "PasswordService",
			"EntityServiceImpl", "UserIdPasswordAuthenticationService", "InitialAdminCreator");

	@Test
	public void Service는_SVCImpl이거나_공통_서비스다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : CLASSES) {
			if (c.isAnnotationPresent(Service.class) && !c.getSimpleName().endsWith("SVCImpl")
					&& !COMMON_SERVICES.contains(c.getSimpleName())) {
				errors.add(c.getName() + ": 업무 서비스는 SVC·SVCImpl(@Service)·BIZ(@Component)로 나눈다(옛 *Service 구조)");
			}
		}
		check(errors);
	}

	@Test
	public void SVCImpl은_BIZ만_갖고_BIZ는_SVC를_갖지_않는다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : CLASSES) {
			boolean svcImpl = c.getSimpleName().endsWith("SVCImpl");
			boolean biz = c.getSimpleName().endsWith("BIZ");
			if (!svcImpl && !biz) {
				continue;
			}
			for (Field f : c.getDeclaredFields()) {
				if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) {
					continue;
				}
				String t = f.getType().getSimpleName();
				if (svcImpl && !t.endsWith("BIZ")) {
					errors.add(c.getName() + "." + f.getName() + ": SVCImpl은 BIZ만 부른다(로직은 BIZ에)");
				}
				if (biz && (t.endsWith("SVC") || t.endsWith("SVCImpl"))) {
					errors.add(c.getName() + "." + f.getName() + ": BIZ는 SVC를 부르지 않는다(다른 BIZ를 부른다)");
				}
			}
		}
		check(errors);
	}

	@Test
	public void SVCImpl은_매퍼를_컨트롤러는_BIZ와_매퍼를_바로_갖지_않는다() {
		List<String> errors = new ArrayList<String>();
		for (Class<?> c : CLASSES) {
			boolean svcImpl = c.getSimpleName().endsWith("SVCImpl");
			boolean controller = c.isAnnotationPresent(Controller.class) || c.isAnnotationPresent(RestController.class);
			if (!svcImpl && !controller) {
				continue;
			}
			for (Field f : c.getDeclaredFields()) {
				Class<?> t = f.getType();
				if (isMapperName(t)) {
					errors.add(c.getName() + "." + f.getName() + ": DEM·DQM은 BIZ에서만 부른다");
				}
				if (controller && t.getSimpleName().endsWith("BIZ")) {
					errors.add(c.getName() + "." + f.getName() + ": 컨트롤러는 SVC를 부른다(BIZ 직접 호출 금지)");
				}
			}
		}
		check(errors);
	}

	private static Class<?> classOrNull(String name) {
		for (Class<?> c : CLASSES) {
			if (c.getName().equals(name)) {
				return c;
			}
		}
		return null;
	}
}
