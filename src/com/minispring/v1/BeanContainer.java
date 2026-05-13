package com.minispring.v1;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v1 — 最简容器
 * <p>容器 = Map<String, Object>
 * <p>手动注册已创建好的对象，按名字取出。
 * 功能简单到几乎没有功能，但这是所有 IoC 容器的起点。
 */
public class BeanContainer {

    private final Map<String, Object> beanMap = new ConcurrentHashMap<>(64);

    /**
     * 注册一个已经创建好的对象
     */
    public void register(String name, Object bean) {
        beanMap.put(name, bean);
    }

    /**
     * 按名字获取对象
     */
    public Object getBean(String name) {
        Object bean = beanMap.get(name);
        if (bean == null) {
            throw new RuntimeException("Bean '" + name + "' not found");
        }
        return bean;
    }

    /**
     * 按类型获取（第一个匹配的）
     */
    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> requiredType) {
        for (Object bean : beanMap.values()) {
            if (requiredType.isInstance(bean)) {
                return (T) bean;
            }
        }
        throw new RuntimeException("Bean of type '" + requiredType.getName() + "' not found");
    }

    public boolean containsBean(String name) {
        return beanMap.containsKey(name);
    }

    public int size() {
        return beanMap.size();
    }
}
