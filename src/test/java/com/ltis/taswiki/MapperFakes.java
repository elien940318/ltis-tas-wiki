package com.ltis.taswiki;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * 테스트용 매퍼(DEM·DQM) 가짜를 만드는 도우미(R-091 89).
 * 가짜 객체에 매퍼와 이름·파라미터 타입이 같은 메서드만 두면 그 메서드를 부르고, 없는 메서드는 UnsupportedOperationException.
 * 여러 매퍼를 가짜 객체 하나로 흉내 낼 수 있다(옛 DAO 하나가 DQM과 여러 DEM으로 나뉜 경우).
 */
public final class MapperFakes {

	private MapperFakes() {
	}

	public static <T> T of(Class<T> mapper, final Object fake) {
		InvocationHandler handler = new InvocationHandler() {
			@Override
			public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
				if (m.getDeclaringClass() == Object.class) {
					switch (m.getName()) {
					case "equals":
						return proxy == args[0];
					case "hashCode":
						return System.identityHashCode(proxy);
					default:
						return mapper.getSimpleName() + "(가짜)";
					}
				}
				Method target = find(fake.getClass(), m);
				if (target == null) {
					throw new UnsupportedOperationException(mapper.getSimpleName() + "." + m.getName() + " 가짜 없음");
				}
				target.setAccessible(true);
				try {
					return target.invoke(fake, args);
				} catch (InvocationTargetException e) {
					throw e.getCause();
				}
			}
		};
		return mapper.cast(Proxy.newProxyInstance(mapper.getClassLoader(), new Class<?>[] { mapper }, handler));
	}

	private static Method find(Class<?> type, Method m) {
		for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				return c.getDeclaredMethod(m.getName(), m.getParameterTypes());
			} catch (NoSuchMethodException e) {
				// 부모 클래스에서 찾는다
			}
		}
		return null;
	}
}
