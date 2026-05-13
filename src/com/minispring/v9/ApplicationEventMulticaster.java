package com.minispring.v9;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 事件广播器 — 管理监听器并广播事件
 * <p>对应 Spring: SimpleApplicationEventMulticaster
 */
public class ApplicationEventMulticaster {

    /** 事件类型 → 监听器列表（支持按事件类型精确分发） */
    private final Map<Class<?>, List<ApplicationListener<?>>> listenerMap = new ConcurrentHashMap<>(32);

    /**
     * 注册监听器
     */
    @SuppressWarnings("unchecked")
    public void addApplicationListener(ApplicationListener<?> listener) {
        // 解析泛型，找到监听器监听的事件类型
        Class<?> eventType = resolveEventType(listener);
        List<ApplicationListener<?>> listeners = listenerMap.computeIfAbsent(eventType, k -> new ArrayList<>());
        listeners.add(listener);
        System.out.println("  [事件] 注册监听器: " + listener.getClass().getSimpleName()
                + " 监听 " + eventType.getSimpleName());
    }

    /**
     * 广播事件给所有匹配的监听器
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void multicastEvent(ApplicationEvent event) {
        Class<?> eventType = event.getClass();
        System.out.println("  [广播] " + eventType.getSimpleName());

        // 遍历注册的类型，找到匹配的监听器
        for (Map.Entry<Class<?>, List<ApplicationListener<?>>> entry : listenerMap.entrySet()) {
            if (entry.getKey().isAssignableFrom(eventType)) {
                for (ApplicationListener listener : entry.getValue()) {
                    listener.onApplicationEvent(event);
                }
            }
        }
    }

    /**
     * 解析监听器的泛型参数，获取它监听的事件类型
     */
    private Class<?> resolveEventType(ApplicationListener<?> listener) {
        // 遍历所有实现的接口，找到 ApplicationListener 的参数化类型
        for (Type iface : listener.getClass().getGenericInterfaces()) {
            if (iface instanceof ParameterizedType pt) {
                if (pt.getRawType() == ApplicationListener.class) {
                    Type[] typeArgs = pt.getActualTypeArguments();
                    if (typeArgs.length == 1 && typeArgs[0] instanceof Class<?>) {
                        return (Class<?>) typeArgs[0];
                    }
                }
            }
        }
        return ApplicationEvent.class; // 默认监听所有事件
    }
}
