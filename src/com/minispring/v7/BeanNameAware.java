package com.minispring.v7;

/**
 * 感知自己的 beanName
 * <p>对应 Spring: org.springframework.beans.factory.BeanNameAware
 */
public interface BeanNameAware extends Aware {
    void setBeanName(String name);
}
