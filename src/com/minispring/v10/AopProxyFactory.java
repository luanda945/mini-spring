package com.minispring.v10;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;

/**
 * AOP 代理工厂 — 创建被增强的代理对象
 * <p>支持拦截器链：多个切面按顺序叠加
 */
public class AopProxyFactory {

    @SuppressWarnings("unchecked")
    public static <T> T createProxy(Object target, List<PointcutAdvisor> advisors) {
        Class<?>[] interfaces = target.getClass().getInterfaces();
        if (interfaces.length == 0) {
            System.out.println("  [AOP] " + target.getClass().getSimpleName()
                    + " 没有接口，无法创建 JDK 代理，返回原对象");
            return (T) target;
        }

        return (T) Proxy.newProxyInstance(
                target.getClass().getClassLoader(),
                interfaces,
                new AopInvocationHandler(target, advisors)
        );
    }

    private record AopInvocationHandler(Object target, List<PointcutAdvisor> advisors)
            implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            // 找到匹配当前方法的拦截器
            List<MethodInterceptor> interceptors = advisors.stream()
                    .filter(a -> a.matches(method))
                    .map(PointcutAdvisor::getAdvice)
                    .toList();

            if (interceptors.isEmpty()) {
                return method.invoke(target, args);
            }

            System.out.println("  [AOP] 拦截 " + method.getDeclaringClass().getSimpleName()
                    + "." + method.getName() + " → " + interceptors.size() + " 个拦截器");

            // 构建拦截器链
            return new ChainedInvocation(target, method, args, interceptors).proceed();
        }
    }

    /**
     * 拦截器链：递归调用每个拦截器，最后执行原始方法
     */
    static class ChainedInvocation extends MethodInterceptor.MethodInvocation {
        private final List<MethodInterceptor> interceptors;
        private int index = 0;

        ChainedInvocation(Object target, Method method, Object[] args,
                          List<MethodInterceptor> interceptors) {
            super(target, method, args);
            this.interceptors = interceptors;
        }

        @Override
        public Object proceed() throws Throwable {
            if (index >= interceptors.size()) {
                return super.proceed(); // 所有拦截器执行完 → 调用原始方法
            }
            return interceptors.get(index++).invoke(this);
        }
    }
}
