package com.minispring.v2;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v2 — 引入 BeanDefinition 的容器
 * <p>注册时只存元数据（类名），getBean 时反射创建实例。
 * <p>对应 Spring：BeanFactory + BeanDefinitionRegistry 的合体
 */
public class BeanFactory {

    /** 存元数据，而不是存成品对象 */
    private final Map<String, BeanDefinition> beanDefinitionMap = new ConcurrentHashMap<>(64);

    /** 单例缓存：只有 singleton=true 的 bean 创建后会缓存到这里 */
    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(64);

    // ==================== 注册 ====================

    /**
     * 注册 BeanDefinition
     */
    public void registerBeanDefinition(String beanName, BeanDefinition beanDefinition) {
        beanDefinitionMap.put(beanName, beanDefinition);
    }

    // ==================== 获取 ====================

    /**
     * 获取 Bean
     * <p>流程：查定义 → 检查单例缓存 → 没有就创建 → 存入缓存（如果是单例）
     */
    public Object getBean(String beanName) {
        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new RuntimeException("Bean '" + beanName + "' not found");
        }

        // 如果是单例，先查缓存
        if (bd.isSingleton()) {
            Object cached = singletonObjects.get(beanName);
            if (cached != null) {
                return cached;
            }
        }

        // 创建 bean
        Object bean = createBean(bd);

        // 单例则放入缓存
        if (bd.isSingleton()) {
            singletonObjects.put(beanName, bean);
        }

        return bean;
    }

    @SuppressWarnings("unchecked")
    public <T> T getBean(String beanName, Class<T> requiredType) {
        Object bean = getBean(beanName);
        if (!requiredType.isInstance(bean)) {
            throw new RuntimeException("Bean '" + beanName + "' is not of type " + requiredType.getName());
        }
        return (T) bean;
    }

    // ==================== 创建（核心） ====================

    /**
     * 根据 BeanDefinition 反射创建对象
     * <p>这是 v2 的核心：控制反转——new 的权力从调用者转移到了容器
     */
    private Object createBean(BeanDefinition bd) {
        try {
            Class<?> clazz = Class.forName(bd.getBeanClassName());
            return clazz.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create bean: " + bd.getBeanClassName(), e);
        }
    }

    public int getBeanDefinitionCount() {
        return beanDefinitionMap.size();
    }
}
