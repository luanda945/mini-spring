package com.minispring.v4;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v4 — 支持构造器注入 + 属性注入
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

    // ==================== 创建 ====================

    private Object createBean(BeanDefinition bd, String beanName) {
        try {
            Class<?> clazz = Class.forName(bd.getBeanClassName());

            // 1. 解析构造器参数 → 获取引用的 bean
            Object[] constructorArgs = resolveConstructorArgs(bd);
            Constructor<?> constructor = findConstructor(clazz, constructorArgs.length);

            // 2. 构造器注入
            Object instance = constructor.newInstance(constructorArgs);

            System.out.println("  [创建] " + beanName + " via 构造器(" + constructor.getParameterCount() + " args)");

            // 3. setter 注入
            applyPropertyValues(instance, bd);

            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create bean: " + bd.getBeanClassName(), e);
        }
    }

    /**
     * 将构造器参数中的 ref bean 名解析为实际的 bean 实例
     */
    private Object[] resolveConstructorArgs(BeanDefinition bd) {
        List<String> refs = bd.getConstructorArgRefs();
        Object[] args = new Object[refs.size()];
        for (int i = 0; i < refs.size(); i++) {
            args[i] = getBean(refs.get(i));
        }
        return args;
    }

    /**
     * 找到匹配参数个数的构造器
     */
    private Constructor<?> findConstructor(Class<?> clazz, int argCount) {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == argCount) {
                return ctor;
            }
        }
        throw new RuntimeException("No constructor with " + argCount + " args for " + clazz.getName());
    }

    // ==================== 属性注入 ====================

    private void applyPropertyValues(Object instance, BeanDefinition bd) throws Exception {
        for (BeanDefinition.PropertyValue pv : bd.getPropertyValues()) {
            Object refBean = getBean(pv.getRef());
            Class<?> fieldType = getFieldType(instance, pv.getName());
            String setterName = "set" + Character.toUpperCase(pv.getName().charAt(0))
                    + pv.getName().substring(1);

            for (Method method : instance.getClass().getMethods()) {
                if (method.getName().equals(setterName) && method.getParameterCount() == 1) {
                    method.invoke(instance, refBean);
                    System.out.println("  [注入] " + pv.getName() + " -> " + pv.getRef());
                    break;
                }
            }
        }
    }

    // 获取字段类型（用于未来类型匹配）
    private Class<?> getFieldType(Object instance, String fieldName) {
        try {
            return instance.getClass().getDeclaredField(fieldName).getType();
        } catch (NoSuchFieldException e) {
            return Object.class;
        }
    }

    public int getBeanDefinitionCount() {
        return beanDefinitionMap.size();
    }
}
