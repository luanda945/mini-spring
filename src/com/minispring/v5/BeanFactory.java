package com.minispring.v5;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v5 — 三级缓存解决循环依赖
 *
 * <pre>
 *   一级缓存 singletonObjects:   完全创建好的成品 bean
 *   二级缓存 earlySingletonObjects: 提前暴露的半成品（实例化但未注入）
 *   三级缓存 singletonFactories: 可获取 bean 早期引用的 ObjectFactory
 * </pre>
 *
 * 流程（setter 注入循环依赖 A ↔ B）：
 * <ol>
 *   <li>A 实例化 → A 的 ObjectFactory 放入三级缓存 → 注入属性（需要 B）
 *   <li>创建 B → B 实例化 → B 的 ObjectFactory 放入三级缓存 → 注入属性（需要 A）
 *   <li>B 从三级缓存获取 A 的半成品引用 → B 注入完成 → B 成为成品
 *   <li>A 拿到成品 B → A 注入完成 → A 也成为成品
 * </ol>
 */
public class BeanFactory {

    // ========== 三级缓存（与 Spring 一致） ==========

    /** 一级缓存：成品 bean（实例化 + 注入 + 初始化 全部完成） */
    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(64);

    /** 二级缓存：半成品（已实例化，属性未填完，用于早期暴露） */
    private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);

    /** 三级缓存：ObjectFactory，可提前返回 bean 引用（即使属性未填完） */
    private final Map<String, ObjectFactory<?>> singletonFactories = new ConcurrentHashMap<>(16);

    /** 标记正在创建中的 bean，用于检测循环依赖 */
    private final Set<String> singletonsCurrentlyInCreation = ConcurrentHashMap.newKeySet(16);

    private final Map<String, BeanDefinition> beanDefinitionMap = new ConcurrentHashMap<>(64);

    // ========== ObjectFactory 接口 ==========
    @FunctionalInterface
    public interface ObjectFactory<T> {
        T getObject();
    }

    // ========== 注册 ==========

    public void registerBeanDefinition(String beanName, BeanDefinition beanDefinition) {
        beanDefinitionMap.put(beanName, beanDefinition);
    }

    // ========== 获取 ==========
    public Object getBean(String beanName) {
        // 1. 从一级缓存取成品
        Object singleton = getSingleton(beanName);
        if (singleton != null) {
            return singleton;
        }

        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new RuntimeException("Bean '" + beanName + "' not found");
        }

        if (!bd.isSingleton()) {
            return createBean(bd, beanName); // prototype 直接创建，不缓存
        }

        // 2. 单例模式：走 createBean → 期间会用到三级缓存
        return createBean(bd, beanName);
    }

    /**
     * 从三级缓存中依次查找
     * 顺序：一级 → 二级 → 三级（找到后升级到二级）
     */
    @SuppressWarnings("unchecked")
    private <T> T getSingleton(String beanName) {
        // 一级缓存
        Object bean = singletonObjects.get(beanName);
        if (bean != null) {
            return (T) bean;
        }

        // 二级缓存（半成品）
        bean = earlySingletonObjects.get(beanName);
        if (bean != null) {
            return (T) bean;
        }

        // 三级缓存（ObjectFactory → 创建半成品）
        ObjectFactory<?> factory = singletonFactories.get(beanName);
        if (factory != null) {
            bean = factory.getObject();
            earlySingletonObjects.put(beanName, bean); // 升级到二级
            singletonFactories.remove(beanName);        // 删除三级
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

    // ========== 创建（核心） ==========
    private Object createBean(BeanDefinition bd, String beanName) {
        try {
            Class<?> clazz = Class.forName(bd.getBeanClassName());

            // 1. 先标记正在创建（检测构造器循环依赖）
            if (bd.isSingleton()) {
                singletonsCurrentlyInCreation.add(beanName);
            }

            // 2. 解析构造器参数（可能触发其他 bean 的创建）
            //    如果其他 bean 又需要当前 bean → 构造器循环依赖，抛异常
            Object[] constructorArgs = resolveConstructorArgs(bd);
            Constructor<?> constructor = findConstructor(clazz, constructorArgs.length);
            Object instance = constructor.newInstance(constructorArgs);

            System.out.println("  [实例化] " + beanName);

            // 3. 暴露到三级缓存（只在有 setter 注入的情况下需要）
            if (bd.isSingleton() && hasCircularDependencyPotential(bd)) {
                // 关键：放入三级缓存 —— 一个能返回半成品的 factory
                singletonFactories.put(beanName, () -> {
                    System.out.println("  [三级缓存] " + beanName + " 提前暴露半成品");
                    return instance;
                });
            }

            // 3. 属性注入（这里可能触发循环依赖中其他 bean 的创建）
            applyPropertyValues(instance, bd);

            // 4. 如果是单例：注册为成品
            if (bd.isSingleton()) {
                singletonsCurrentlyInCreation.remove(beanName);
                singletonObjects.put(beanName, instance);   // → 一级缓存
                earlySingletonObjects.remove(beanName);     // 清理二级
                singletonFactories.remove(beanName);        // 清理三级
                System.out.println("  [成品] " + beanName + " 完成");
            }

            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create bean: " + bd.getBeanClassName(), e);
        }
    }

    /**
     * 判断是否有潜在的循环依赖（只要注入了其他 bean 的属性，就有可能）
     */
    private boolean hasCircularDependencyPotential(BeanDefinition bd) {
        return !bd.getPropertyValues().isEmpty();
    }

    // ==================== 构造器参数解析 ====================
    private Object[] resolveConstructorArgs(BeanDefinition bd) {
        List<String> refs = bd.getConstructorArgRefs();
        Object[] args = new Object[refs.size()];
        for (int i = 0; i < refs.size(); i++) {
            // 注意：构造器参数不能从缓存获取（因为此时依赖可能还没创建完）
            // 这里如果产生循环，会抛异常
            if (singletonsCurrentlyInCreation.contains(refs.get(i))) {
                throw new RuntimeException(
                        "构造器循环依赖无法解决！[" + refs.get(i) + "] 正在创建中。" +
                        "请改为 setter 注入。");
            }
            args[i] = getBean(refs.get(i));
        }
        return args;
    }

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
            Object refBean = getBean(pv.getRef()); // 这里可能触发另一个 bean 的创建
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

    public int getBeanDefinitionCount() {
        return beanDefinitionMap.size();
    }
}
