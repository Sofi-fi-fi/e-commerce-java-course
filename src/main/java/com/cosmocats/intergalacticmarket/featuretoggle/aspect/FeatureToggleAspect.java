package com.cosmocats.intergalacticmarket.featuretoggle.aspect;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggleService;
import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles;
import com.cosmocats.intergalacticmarket.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.intergalacticmarket.featuretoggle.exception.FeatureNotAvailableException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FeatureToggleAspect {

    private static final Logger log = LoggerFactory.getLogger(FeatureToggleAspect.class);

    private final FeatureToggleService featureToggleService;
    private final Map<Method, Optional<FeatureToggles>> featuresByMethod = new ConcurrentHashMap<>();

    public FeatureToggleAspect(FeatureToggleService featureToggleService) {
        this.featureToggleService = featureToggleService;
    }

    @Pointcut("@annotation(com.cosmocats.intergalacticmarket.featuretoggle.annotation.FeatureToggle)")
    void annotatedMethod() {
    }

    @Pointcut("within(@org.springframework.stereotype.Service *)"
            + " && !within(com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggleService)")
    void serviceMethod() {
    }

    @Around("annotatedMethod() || serviceMethod()")
    public Object checkFeatureToggle(ProceedingJoinPoint joinPoint) throws Throwable {
        Optional<FeatureToggles> feature = requiredFeature(joinPoint);
        if (feature.isEmpty() || featureToggleService.isEnabled(feature.get())) {
            return joinPoint.proceed();
        }
        log.warn("Feature {} is disabled, {} was not called", feature.get().getFeatureName(), joinPoint.getSignature().toShortString());
        throw new FeatureNotAvailableException(feature.get());
    }

    private Optional<FeatureToggles> requiredFeature(ProceedingJoinPoint joinPoint) {
        Method method = AopUtils.getMostSpecificMethod(
                ((MethodSignature) joinPoint.getSignature()).getMethod(), joinPoint.getTarget().getClass());
        return featuresByMethod.computeIfAbsent(method, key ->
                Optional.ofNullable(AnnotatedElementUtils.findMergedAnnotation(key, FeatureToggle.class))
                        .map(FeatureToggle::value));
    }
}
