package com.minispring.v3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v3 — 支持属性注入的容器
 * <p>在 createBean 时，根据 BeanDefinition 中的 propertyValues，
 * 通过 setter 方法注入依赖。
 */
public class BeanFactory {

    private final Map<String, BeanDefinition> beanDefinitionMap = new ConcurrentHashMap<>(64);
    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(64);

    // ==================== 注册 ====================

    public void registerBeanDefinition(String beanName, BeanDefinition beanDefinition) {
        beanDefinitionMap.put(beanName, beanDefinition);
    }

    // ==================== 获取 ====================

    public Object getBean(String beanName) {
        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new RuntimeException("Bean '" + beanName + "' not found");
        }

        if (bd.isSingleton()) {
            Object cached = singletonObjects.get(beanName);
            if (cached != null) {
                return cached;
            }
        }

        Object bean = createBean(bd, beanName);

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

    // ==================== 创建 + 注入 ====================

    private Object createBean(BeanDefinition bd, String beanName) {
        try {
            // 1. 反射创建实例
            Class<?> clazz = Class.forName(bd.getBeanClassName());
            Object instance = clazz.getDeclaredConstructor().newInstance();

            // 2. 注入属性 —— 这是 v3 的核心
            applyPropertyValues(instance, bd);

            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create bean: " + bd.getBeanClassName(), e);
        }
    }

    /**
     * 根据 PropertyValue 调用 setter 注入依赖
     */
    private void applyPropertyValues(Object instance, BeanDefinition bd) throws Exception {
        for (BeanDefinition.PropertyValue pv : bd.getPropertyValues()) {
            // 获取被引用的 bean（如果还没创建，递归创建）
            Object refBean = getBean(pv.getRef());

            // 通过 setter 方法注入
            String setterName = "set" + Character.toUpperCase(pv.getName().charAt(0))
                    + pv.getName().substring(1);

            for (java.lang.reflect.Method method : instance.getClass().getMethods()) {
                if (method.getName().equals(setterName) && method.getParameterCount() == 1) {
                    method.invoke(instance, refBean);
                    System.out.println("  [注入] " + pv.getName() + " -> " + pv.getRef());
                    break;
                }
            }
        }
    }

    public int getBeanDefinitionCount() {
        return beanDefinitionMap.size();
    }
}
