package com.minispring.v9;

import java.util.EventListener;

/**
 * 事件监听器 — 观察者
 * <p>对应 Spring: org.springframework.context.ApplicationListener
 */
@FunctionalInterface
public interface ApplicationListener<E extends ApplicationEvent> extends EventListener {
    void onApplicationEvent(E event);
}
