package com.minispring.v7;

/**
 * 容器销毁时回调
 * <p>对应 Spring: org.springframework.beans.factory.DisposableBean
 */
public interface DisposableBean {
    void destroy() throws Exception;
}
