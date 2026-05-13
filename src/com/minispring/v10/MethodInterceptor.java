package com.minispring.v10;

import java.lang.reflect.Method;

/**
 * AOP 方法拦截器 — 环绕通知的核心
 * <p>对应 Spring AOP Alliance: org.aopalliance.intercept.MethodInterceptor
 */
@FunctionalInterface
public interface MethodInterceptor {
    /**
     * 拦截方法调用
     *
     * @param invocation 可以获取目标对象、方法、参数
     * @return 方法返回值
     */
    Object invoke(MethodInvocation invocation) throws Throwable;

    /**
     * 封装一次方法调用的上下文
     */
    class MethodInvocation {
        private final Object target;
        private final Method method;
        private final Object[] arguments;

        public MethodInvocation(Object target, Method method, Object[] arguments) {
            this.target = target;
            this.method = method;
            this.arguments = arguments;
        }

        /** 执行原始方法 */
        public Object proceed() throws Throwable {
            return method.invoke(target, arguments);
        }

        public Method getMethod() { return method; }
        public Object[] getArguments() { return arguments; }
        public Object getTarget() { return target; }
    }
}
