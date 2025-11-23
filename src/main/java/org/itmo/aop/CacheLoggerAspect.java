package org.itmo.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class CacheLoggerAspect {
    private static final Logger logger = LoggerFactory.getLogger(CacheLoggerAspect.class);

    private static volatile boolean isCacheLoggingEnabled = true; // Включим по умолчанию для демонстрации

    // Перехватываем все методы чтения в репозитории/сервисе
    @Around("execution(* org.itmo.repository.*.find*(..)) || execution(* org.itmo.service.*.get*(..))")
    public Object logCacheOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.nanoTime();

        Object result = joinPoint.proceed();

        if (isCacheLoggingEnabled) {
            long durationMs = (System.nanoTime() - startTime) / 1_000_000;

            // Логирование, которое покажет, какие методы вызываются
            logger.info("AOP CACHE LOG: Executed {} in {} ms. Check JPA logs for hits/misses.",
                    joinPoint.getSignature().toShortString(), durationMs);
        }

        return result;
    }
}