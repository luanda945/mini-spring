package com.minispring.v6;

/**
 * BeanPostProcessor — AOP 和中间件扩展的基石
 *
 * <p>允许在 bean 初始化前后插入自定义逻辑。
 * Spring 中的 AOP、事务、@PostConstruct 等都是通过它实现的。
 *
 * <p>对应 Spring: org.springframework.beans.factory.config.BeanPostProcessor
 */
public interface BeanPostProcessor {

    /**
     * 在 bean 初始化之前调用（在 setter 注入完成后，init 方法执行前）
     *
     * @param bean     当前 bean 实例
     * @param beanName bean 名称
     * @return 处理后的 bean（可以返回原对象，也可以是代理对象）
     */
    default Object postProcessBeforeInitialization(Object bean, String beanName) {
        return bean; // 默认不做任何处理
    }

    /**
     * 在 bean 初始化之后调用
     *
     * @param bean     当前 bean 实例
     * @param beanName bean 名称
     * @return 处理后的 bean（这里可以返回代理对象，AOP 就是这样做的）
     */
    default Object postProcessAfterInitialization(Object bean, String beanName) {
        return bean; // 默认不做任何处理
    }
}
