package com.minispring.v7;

/**
 * 在属性注入完成后、初始化阶段执行的接口回调。
 * <p>对应 Spring: org.springframework.beans.factory.InitializingBean
 */
public interface InitializingBean {
    void afterPropertiesSet() throws Exception;
}
