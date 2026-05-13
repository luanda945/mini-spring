package com.minispring.v10;

import java.util.List;

/**
 * AOP 的 BeanPostProcessor — 在 postProcessAfterInitialization 阶段创建代理
 *
 * <p>这就是 Spring AOP 的核心集成点：
 * <pre>
 *   BeanPostProcessor#postProcessAfterInitialization
 *     └→ AopProxyFactory#createProxy(bean, advisors)
 *          └→ JDK 动态代理 / CGLIB
 * </pre>
 *
 * <p>对应 Spring: AbstractAutoProxyCreator / AnnotationAwareAspectJAutoProxyCreator
 */
public class AopBeanPostProcessor implements BeanPostProcessor {

    private final List<PointcutAdvisor> advisors;

    public AopBeanPostProcessor(List<PointcutAdvisor> advisors) {
        this.advisors = advisors;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        // 检查是否有切面匹配这个 bean 的方法
        boolean matched = false;
        for (java.lang.reflect.Method method : bean.getClass().getMethods()) {
            for (PointcutAdvisor advisor : advisors) {
                if (advisor.matches(method)) {
                    matched = true;
                    break;
                }
            }
            if (matched) break;
        }

        if (!matched) {
            return bean; // 没有匹配的切面，返回原对象
        }

        // 创建代理
        Object proxy = AopProxyFactory.createProxy(bean, advisors);
        System.out.println("  [AOP] " + beanName + " → 已创建代理 ("
                + proxy.getClass().getSimpleName() + ")");
        return proxy;
    }
}
