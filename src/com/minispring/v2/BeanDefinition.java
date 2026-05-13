package com.minispring.v2;

/**
 * v2 — BeanDefinition
 * <p>描述一个 Bean 的元数据：它是什么类，是否是单例。
 * <p>Spring 中对应的接口：org.springframework.beans.factory.config.BeanDefinition
 */
public class BeanDefinition {

    private String beanClassName;   // 全限定类名
    private boolean singleton = true; // 默认单例

    public BeanDefinition() {
    }

    public BeanDefinition(String beanClassName) {
        this.beanClassName = beanClassName;
    }

    public String getBeanClassName() {
        return beanClassName;
    }

    public void setBeanClassName(String beanClassName) {
        this.beanClassName = beanClassName;
    }

    public boolean isSingleton() {
        return singleton;
    }

    public void setSingleton(boolean singleton) {
        this.singleton = singleton;
    }
}
