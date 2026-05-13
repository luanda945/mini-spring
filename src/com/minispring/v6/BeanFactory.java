package com.minispring.v6;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v6 — 支持 BeanPostProcessor
 *
 * <p>新增流程节点：
 * <pre>
 *   getBean()
 *     └── createBean()
 *           ├── 实例化（反射 new）
 *           ├── 属性注入（setter）
 *           ├── postProcessBeforeInitialization()  ← 新增
 *           ├── 初始化（init method）
 *           ├── postProcessAfterInitialization()   ← 新增（AOP 代理在此）
 *           └── 放入一级缓存
 * </pre>
 */
public class BeanFactory {

    // ========== 三级缓存 ==========

    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(64);
    private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);
    private final Map<String, ObjectFactory<?>> singletonFactories = new ConcurrentHashMap<>(16);
    private final Set<String> singletonsCurrentlyInCreation = ConcurrentHashMap.newKeySet(16);

    /** BeanPostProcessor 列表 */
    private final List<BeanPostProcessor> beanPostProcessors = new ArrayList<>();

    private final Map<String, BeanDefinition> beanDefinitionMap = new ConcurrentHashMap<>(64);

    // ========== ObjectFactory ==========

    @FunctionalInterface
    public interface ObjectFactory<T> {
        T getObject();
    }

    // ========== 注册 ==========

    public void registerBeanDefinition(String beanName, BeanDefinition beanDefinition) {
        beanDefinitionMap.put(beanName, beanDefinition);
    }

    /**
     * 注册 BeanPostProcessor
     * <p>对应 Spring: AbstractBeanFactory#addBeanPostProcessor
     */
    public void addBeanPostProcessor(BeanPostProcessor processor) {
        beanPostProcessors.add(processor);
    }

    // ========== 获取 ==========

    public Object getBean(String beanName) {
        Object singleton = getSingleton(beanName);
        if (singleton != null) {
            return singleton;
        }

        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new RuntimeException("Bean '" + beanName + "' not found");
        }

        if (!bd.isSingleton()) {
            return createBean(bd, beanName);
        }

        return createBean(bd, beanName);
    }

    @SuppressWarnings("unchecked")
    private <T> T getSingleton(String beanName) {
        Object bean = singletonObjects.get(beanName);
        if (bean != null) return (T) bean;

        bean = earlySingletonObjects.get(beanName);
        if (bean != null) return (T) bean;

        ObjectFactory<?> factory = singletonFactories.get(beanName);
        if (factory != null) {
            bean = factory.getObject();
            earlySingletonObjects.put(beanName, bean);
            singletonFactories.remove(beanName);
            return (T) bean;
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    public <T> T getBean(String beanName, Class<T> requiredType) {
        Object bean = getBean(beanName);
        if (!requiredType.isInstance(bean)) {
            throw new RuntimeException("Bean '" + beanName + "' is not of type " + requiredType.getName());
        }
        return (T) bean;
    }

    // ========== 创建（核心流程） ==========

    private Object createBean(BeanDefinition bd, String beanName) {
        try {
            Class<?> clazz = Class.forName(bd.getBeanClassName());

            // === 1. 标记正在创建 ===
            if (bd.isSingleton()) {
                singletonsCurrentlyInCreation.add(beanName);
            }

            // === 2. 实例化 ===
            Object[] constructorArgs = resolveConstructorArgs(bd);
            Constructor<?> constructor = findConstructor(clazz, constructorArgs.length);
            Object bean = constructor.newInstance(constructorArgs);
            System.out.println("  [实例化] " + beanName);

            // === 3. 暴露到三级缓存 ===
            if (bd.isSingleton() && hasCircularDependencyPotential(bd)) {
                singletonFactories.put(beanName, () -> {
                    System.out.println("  [三级缓存] " + beanName + " 提前暴露");
                    return bean;
                });
            }

            // === 4. 属性注入 ===
            applyPropertyValues(bean, bd);

            // === 5. 初始化前（BeanPostProcessor）===
            Object wrappedBean = bean;
            wrappedBean = applyBeanPostProcessorsBeforeInitialization(wrappedBean, beanName);

            // === 6. 初始化（v7 会扩展更多 init 机制）===
            // 这里暂不实现，保留入口

            // === 7. 初始化后（BeanPostProcessor）=== ← AOP 代理在此创建！
            wrappedBean = applyBeanPostProcessorsAfterInitialization(wrappedBean, beanName);

            // === 8. 注册成品 ===
            if (bd.isSingleton()) {
                singletonsCurrentlyInCreation.remove(beanName);
                singletonObjects.put(beanName, wrappedBean);
                earlySingletonObjects.remove(beanName);
                singletonFactories.remove(beanName);
                System.out.println("  [成品] " + beanName + " 完成");
            }

            return wrappedBean;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create bean: " + bd.getBeanClassName(), e);
        }
    }

    // ========== BeanPostProcessor 调用 ==========

    private Object applyBeanPostProcessorsBeforeInitialization(Object bean, String beanName) {
        Object result = bean;
        for (BeanPostProcessor processor : beanPostProcessors) {
            Object processed = processor.postProcessBeforeInitialization(result, beanName);
            if (processed != null) {
                result = processed;
            }
        }
        return result;
    }

    private Object applyBeanPostProcessorsAfterInitialization(Object bean, String beanName) {
        Object result = bean;
        for (BeanPostProcessor processor : beanPostProcessors) {
            Object processed = processor.postProcessAfterInitialization(result, beanName);
            if (processed != null) {
                result = processed;
            }
        }
        return result;
    }

    // ========== 属性注入 ==========

    private void applyPropertyValues(Object instance, BeanDefinition bd) throws Exception {
        for (BeanDefinition.PropertyValue pv : bd.getPropertyValues()) {
            Object refBean = getBean(pv.getRef());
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

    // ========== 构造器 ==========

    private Object[] resolveConstructorArgs(BeanDefinition bd) {
        List<String> refs = bd.getConstructorArgRefs();
        Object[] args = new Object[refs.size()];
        for (int i = 0; i < refs.size(); i++) {
            if (singletonsCurrentlyInCreation.contains(refs.get(i))) {
                throw new RuntimeException("构造器循环依赖无法解决！[" + refs.get(i) + "] 正在创建中。请改为 setter 注入。");
            }
            args[i] = getBean(refs.get(i));
        }
        return args;
    }

    private Constructor<?> findConstructor(Class<?> clazz, int argCount) {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == argCount) return ctor;
        }
        throw new RuntimeException("No constructor with " + argCount + " args for " + clazz.getName());
    }

    private boolean hasCircularDependencyPotential(BeanDefinition bd) {
        return !bd.getPropertyValues().isEmpty();
    }

    public int getBeanDefinitionCount() {
        return beanDefinitionMap.size();
    }
}
