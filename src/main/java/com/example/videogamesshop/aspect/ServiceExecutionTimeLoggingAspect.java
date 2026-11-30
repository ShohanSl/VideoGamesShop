package com.example.videogamesshop.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class ServiceExecutionTimeLoggingAspect {

    private static final long SLOW_EXECUTION_THRESHOLD_MS = 300L;

    @Around("within(com.example.videogamesshop.service..*) "
            + "&& !within(com.example.videogamesshop.service.RevokedTokenService)")
    public Object logExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long startedAt = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long durationMs = System.currentTimeMillis() - startedAt;
            if (durationMs >= SLOW_EXECUTION_THRESHOLD_MS) {
                log.warn("Slow service method {}.{} completed in {} ms",
                        joinPoint.getSignature().getDeclaringTypeName(),
                        joinPoint.getSignature().getName(),
                        durationMs);
            } else {
                log.debug("Service method {}.{} completed in {} ms",
                        joinPoint.getSignature().getDeclaringTypeName(),
                        joinPoint.getSignature().getName(),
                        durationMs);
            }
            return result;
        } catch (Throwable ex) {
            long durationMs = System.currentTimeMillis() - startedAt;
            log.warn("Service method {}.{} failed after {} ms: {}",
                    joinPoint.getSignature().getDeclaringTypeName(),
                    joinPoint.getSignature().getName(),
                    durationMs,
                    ex.getClass().getSimpleName());
            throw ex;
        }
    }
}
