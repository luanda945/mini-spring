package com.minispring.v10;

import java.lang.reflect.Method;
import java.util.function.Predicate;

/**
 * 切面 = 切入点 + 通知
 * <p>对应 Spring: PointcutAdvisor
 */
public class PointcutAdvisor {

    private final Predicate<Method> pointcut;   // 哪些方法需要被拦截
    private final MethodInterceptor advice;      // 拦截后做什么

    public PointcutAdvisor(Predicate<Method> pointcut, MethodInterceptor advice) {
        this.pointcut = pointcut;
        this.advice = advice;
    }

    public boolean matches(Method method) {
        return pointcut.test(method);
    }

    public MethodInterceptor getAdvice() {
        return advice;
    }
}
