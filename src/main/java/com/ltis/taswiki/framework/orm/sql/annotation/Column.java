package com.ltis.taswiki.framework.orm.sql.annotation;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * [옛 구조] 자체 ORM: 엔티티 필드와 DB 컬럼을 잇는 어노테이션.
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Column {
	String name() default "";
	boolean primaryKey() default false;
	boolean autoIncrement() default false;
}
