package com.example.concurrent_order_processing.audit.aspect;

import com.example.concurrent_order_processing.audit.annotation.Auditable;
import com.example.concurrent_order_processing.audit.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogService auditLogService;

    private final ExpressionParser expressionParser =
            new SpelExpressionParser();

    @Around("@annotation(auditable)")
    public Object audit(
            ProceedingJoinPoint joinPoint,
            Auditable auditable
    ) throws Throwable {

        Object result = joinPoint.proceed();

        try {
            StandardEvaluationContext context =
                    buildEvaluationContext(joinPoint, result);

            UUID entityId = parseUuid(
                    auditable.entityId(),
                    context
            );

            String oldValue = parseString(
                    auditable.oldValue(),
                    context
            );

            String newValue = parseString(
                    auditable.newValue(),
                    context
            );

            auditLogService.record(
                    auditable.entityType(),
                    entityId,
                    auditable.action(),
                    oldValue,
                    newValue
            );

        } catch (Exception ex) {
            log.warn("Audit logging failed", ex);
        }

        return result;
    }

    private StandardEvaluationContext buildEvaluationContext(
            ProceedingJoinPoint joinPoint,
            Object result
    ) {
        MethodSignature signature =
                (MethodSignature) joinPoint.getSignature();

        String[] parameterNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();

        StandardEvaluationContext context =
                new StandardEvaluationContext();

        for (int i = 0; i < parameterNames.length; i++) {
            context.setVariable(parameterNames[i], args[i]);
        }

        context.setVariable("result", result);

        return context;
    }

    private UUID parseUuid(
            String expression,
            StandardEvaluationContext context
    ) {
        Object value = expressionParser
                .parseExpression(expression)
                .getValue(context);

        if (value instanceof UUID uuid) {
            return uuid;
        }

        if (value instanceof String stringValue) {
            return UUID.fromString(stringValue);
        }

        throw new IllegalArgumentException(
                "Audit entityId expression did not resolve to UUID"
        );
    }

    private String parseString(
            String expression,
            StandardEvaluationContext context
    ) {
        if (expression == null || expression.isBlank()) {
            return null;
        }

        Object value = expressionParser
                .parseExpression(expression)
                .getValue(context);

        return value == null ? null : value.toString();
    }
}