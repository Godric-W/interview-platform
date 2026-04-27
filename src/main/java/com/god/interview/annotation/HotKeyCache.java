package com.god.interview.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface HotKeyCache {
    /** Key的前缀，如 "bank_detail_" */
    String prefix() default "";

    
    /** Redis 缓存过期时间（秒） */
    int expire() default 1800;
}