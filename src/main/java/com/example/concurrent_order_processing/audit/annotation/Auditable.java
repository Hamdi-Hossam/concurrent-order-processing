package com.example.concurrent_order_processing.audit.annotation;

import com.example.concurrent_order_processing.audit.enums.AuditAction;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Auditable {

    String entityType();

    AuditAction action();

    String entityId();

    String oldValue() default "";

    String newValue() default "";
}