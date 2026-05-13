package com.minispring.v7;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v7 — Aware 回调 + 生命周期接口
 *
 * <p>完整的 bean 创建流程：
 * <pre>
 *   实例化（构造器）
 *     ↓
 *   属性注入（setter）
 *     ↓
 *   Aware 回调：BeanNameAware ...         ← 新增
 *     ↓
 *   BeanPostProcessor#postProcessBeforeInitialization
 *     ↓
 *   初始化：InitializingBean#afterPropertiesSet  ← 新增
 *     ↓
 *   BeanPostProcessor#postProcessAfterInitialization
 *     ↓
 *   成品 bean → 一级缓存
 * </pre>
 */
public class BeanFactory {

    // ========== 三级缓存 ==========

    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(64);
    private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);
    private final Map<String, ObjectFactory<?>> singletonFactories = new ConcurrentHashMap<>(16);
    private final Set<String> singletonsCurrentlyInCreation = ConcurrentHashMap.newKeySet(16);

    /** 存放实现了 DisposableBean 的 bean，销毁时统一调用 */
    private final Map<String, DisposableBean> disposableBeans = new LinkedHashMap<>();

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

    public void addBeanPostProcessor(BeanPostProcessor processor) {
        beanPostProcessors.add(processor);
    }

    // ========== 获取 ==========

    public Object getBean(String beanName) {
        Object singleton = getSingleton(beanName);
        if (singleton != null) return singleton;

        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) throw new RuntimeException("Bean '" + beanName + "' not found");

        if (!bd.isSingleton()) return createBean(bd, beanName);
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
        if (!requiredType.isInstance(bean))
            throw new RuntimeException("Bean '" + beanName + "' is not of type " + requiredType.getName());
        return (T) bean;
    }

    // ========== 创建（完整生命周期） ==========

    private Object createBean(BeanDefinition bd, String beanName) {
        try {
            Class<?> clazz = Class.forName(bd.getBeanClassName());
            if (bd.isSingleton()) singletonsCurrentlyInCreation.add(beanName);

            // 1. 实例化
            Object[] constructorArgs = resolveConstructorArgs(bd);
            Constructor<?> constructor = findConstructor(clazz, constructorArgs.length);
            Object bean = constructor.newInstance(constructorArgs);
            System.out.println("  [实例化] " + beanName);

            // 2. 暴露三级缓存
            if (bd.isSingleton() && hasCircularDependencyPotential(bd)) {
                singletonFactories.put(beanName, () -> {
                    System.out.println("  [三级缓存] " + beanName + " 提前暴露");
                    return bean;
                });
            }

            // 3. 属性注入
            applyPropertyValues(bean, bd);

            // 4. Aware 回调
            invokeAwareMethods(bean, beanName);

            // 5. postProcessBeforeInitialization
            Object wrapped = applyBeanPostProcessorsBeforeInitialization(bean, beanName);

            // 6. 初始化（InitializingBean）
            invokeInitMethods(wrapped, beanName);

            // 7. postProcessAfterInitialization ← AOP 在这里
            wrapped = applyBeanPostProcessorsAfterInitialization(wrapped, beanName);

            // 8. 注册 DisposableBean
            if (wrapped instanceof DisposableBean) {
                disposableBeans.put(beanName, (DisposableBean) wrapped);
            }

            // 9. 注册成品
            if (bd.isSingleton()) {
                singletonsCurrentlyInCreation.remove(beanName);
                singletonObjects.put(beanName, wrapped);
                earlySingletonObjects.remove(beanName);
                singletonFactories.remove(beanName);
                System.out.println("  [成品] " + beanName);
            }

            return wrapped;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create bean: " + bd.getBeanClassName(), e);
        }
    }

    // ========== Aware 回调 ==========

    private void invokeAwareMethods(Object bean, String beanName) {
        if (bean instanceof BeanNameAware bna) {
            System.out.println("  [Aware] " + beanName + " → setBeanName(\"" + beanName + "\")");
            bna.setBeanName(beanName);
        }
        // 后续可扩展：BeanFactoryAware, ApplicationContextAware 等
    }

    // ========== 初始化方法 ==========

    private void invokeInitMethods(Object bean, String beanName) throws Exception {
        if (bean instanceof InitializingBean ib) {
            System.out.println("  [Init] " + beanName + " → afterPropertiesSet()");
            ib.afterPropertiesSet();
        }
    }

    // ========== 销毁 ==========

    /**
     * 销毁所有单例 DisposableBean
     * <p>对应 Spring: AbstractApplicationContext#destroyBeans
     */
    public void destroySingletons() {
        for (Map.Entry<String, DisposableBean> entry : disposableBeans.entrySet()) {
            try {
                System.out.println("  [Destroy] " + entry.getKey());
                entry.getValue().destroy();
            } catch (Exception e) {
                System.err.println("Error destroying bean: " + entry.getKey() + " - " + e.getMessage());
            }
        }
        disposableBeans.clear();
        singletonObjects.clear();
        earlySingletonObjects.clear();
        singletonFactories.clear();
    }

    // ========== BeanPostProcessor ==========

    private Object applyBeanPostProcessorsBeforeInitialization(Object bean, String beanName) {
        Object result = bean;
        for (BeanPostProcessor processor : beanPostProcessors) {
            Object processed = processor.postProcessBeforeInitialization(result, beanName);
            if (processed != null) result = processed;
        }
        return result;
    }

    private Object applyBeanPostProcessorsAfterInitialization(Object bean, String beanName) {
        Object result = bean;
        for (BeanPostProcessor processor : beanPostProcessors) {
            Object processed = processor.postProcessAfterInitialization(result, beanName);
            if (processed != null) result = processed;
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
            if (singletonsCurrentlyInCreation.contains(refs.get(i)))
                throw new RuntimeException("构造器循环依赖无法解决！[" + refs.get(i) + "] 正在创建中。请改为 setter 注入。");
            args[i] = getBean(refs.get(i));
        }
        return args;
    }

    private Constructor<?> findConstructor(Class<?> clazz, int argCount) {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors())
            if (ctor.getParameterCount() == argCount) return ctor;
        throw new RuntimeException("No constructor with " + argCount + " args for " + clazz.getName());
    }

    private boolean hasCircularDependencyPotential(BeanDefinition bd) {
        return !bd.getPropertyValues().isEmpty();
    }

    public int getBeanDefinitionCount() { return beanDefinitionMap.size(); }
}
