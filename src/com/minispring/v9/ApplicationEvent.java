package com.minispring.v9;

/**
 * 事件基类 — 所有事件的父类
 * <p>对应 Spring: org.springframework.context.ApplicationEvent
 */
public abstract class ApplicationEvent {

    private final Object source;    // 事件源
    private final long timestamp;   // 发生时间

    public ApplicationEvent(Object source) {
        this.source = source;
        this.timestamp = System.currentTimeMillis();
    }

    public Object getSource() { return source; }
    public long getTimestamp() { return timestamp; }
}
