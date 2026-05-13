package com.minispring.v8;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v8 — 支持 @Autowired 自动装配
 *
 * <p>核心变化：
 * <ol>
 *   <li>支持按类型自动查找依赖（byType）</li>
 *   <li>@Autowired 标记的字段自动注入，无需手动配置 PropertyValue</li>
 *   <li>@Autowired 标记的构造器自动解析参数</li>
 * </ol>
 */
public class BeanFactory {

    // ========== 三级缓存 ==========

    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(64);
    private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);
    private final Map<String, ObjectFactory<?>> singletonFactories = new ConcurrentHashMap<>(16);
    private final Set<String> singletonsCurrentlyInCreation = ConcurrentHashMap.newKeySet(16);

    private final Map<String, DisposableBean> disposableBeans = new LinkedHashMap<>();
    private final List<BeanPostProcessor> beanPostProcessors = new ArrayList<>();

    /** BeanDefinition 注册表 */
    private final Map<String, BeanDefinition> beanDefinitionMap = new ConcurrentHashMap<>(64);

    /** 类型 → bean 名称映射（用于按类型自动查找） */
    private final Map<Class<?>, String> typeMap = new ConcurrentHashMap<>(64);

    // ========== ObjectFactory ==========

    @FunctionalInterface
    public interface ObjectFactory<T> { T getObject(); }

    // ========== 注册 ==========

    public void registerBeanDefinition(String beanName, BeanDefinition beanDefinition) {
        beanDefinitionMap.put(beanName, beanDefinition);
        // 建立类型映射（用于 @Autowired 按类型查找）
        try {
            Class<?> clazz = Class.forName(beanDefinition.getBeanClassName());
            typeMap.put(clazz, beanName);
        } catch (ClassNotFoundException e) {
            // 忽略，创建时会再检查
        }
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

    /**
     * 按类型获取 bean（@Autowired 用）
     * <p>对应 Spring: DefaultListableBeanFactory#getBean(Class)
     */
    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> requiredType) {
        // 1. 精确类型匹配
        String beanName = typeMap.get(requiredType);
        if (beanName != null) {
            return (T) getBean(beanName);
        }

        // 2. 子类型匹配（如接口 → 实现类）
        List<String> candidates = new ArrayList<>();
        for (Map.Entry<String, BeanDefinition> entry : beanDefinitionMap.entrySet()) {
            try {
                Class<?> clazz = Class.forName(entry.getValue().getBeanClassName());
                if (requiredType.isAssignableFrom(clazz)) {
                    candidates.add(entry.getKey());
                }
            } catch (ClassNotFoundException ignored) {}
        }

        if (candidates.size() == 1) {
            return (T) getBean(candidates.get(0));
        } else if (candidates.size() > 1) {
            throw new RuntimeException("找到多个 " + requiredType.getName() + " 类型的 bean: " + candidates
                    + "，请使用 @Qualifier 或按名称指定");
        }

        throw new RuntimeException("没有找到 " + requiredType.getName() + " 类型的 bean");
    }

    // ========== 创建（完整生命周期） ==========

    private Object createBean(BeanDefinition bd, String beanName) {
        try {
            Class<?> clazz = Class.forName(bd.getBeanClassName());
            if (bd.isSingleton()) singletonsCurrentlyInCreation.add(beanName);

            // 1. 实例化（优先使用 @Autowired 构造器）
            Object bean = instantiateBean(bd, clazz);

            System.out.println("  [实例化] " + beanName);

            // 2. 暴露三级缓存
            if (bd.isSingleton() && hasCircularDependencyPotential(bd, clazz)) {
                singletonFactories.put(beanName, () -> {
                    System.out.println("  [三级缓存] " + beanName + " 提前暴露");
                    return bean;
                });
            }

            // 3. 属性注入（优先 @Autowired 字段，其次 PropertyValue）
            applyPropertyValues(bean, bd);
            autowireFields(bean, clazz);

            // 4. Aware
            invokeAwareMethods(bean, beanName);

            // 5. BPP before
            Object wrapped = applyBeanPostProcessorsBeforeInitialization(bean, beanName);

            // 6. Init
            invokeInitMethods(wrapped, beanName);

            // 7. BPP after
            wrapped = applyBeanPostProcessorsAfterInitialization(wrapped, beanName);

            // 8. DisposableBean
            if (wrapped instanceof DisposableBean) {
                disposableBeans.put(beanName, (DisposableBean) wrapped);
            }

            // 9. 成品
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

    /**
     * 实例化：如果有 @Autowired 构造器就用它，否则用无参构造器
     */
    private Object instantiateBean(BeanDefinition bd, Class<?> clazz) throws Exception {
        // 尝试找 @Autowired 构造器
        Constructor<?> autowiredCtor = findAutowiredConstructor(clazz);
        if (autowiredCtor != null) {
            Object[] args = resolveAutowiredConstructorArgs(autowiredCtor);
            return autowiredCtor.newInstance(args);
        }

        // 回退：使用 BeanDefinition 中手动配置的构造器参数
        List<String> refs = bd.getConstructorArgRefs();
        if (refs.isEmpty()) {
            return clazz.getDeclaredConstructor().newInstance();
        }

        Object[] args = resolveConstructorArgs(bd);
        Constructor<?> ctor = findConstructor(clazz, args.length);
        return ctor.newInstance(args);
    }

    /**
     * 查找 @Autowired 标记的构造器
     */
    private Constructor<?> findAutowiredConstructor(Class<?> clazz) {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            if (ctor.isAnnotationPresent(Autowired.class)) {
                return ctor;
            }
        }
        return null;
    }

    /**
     * 解析 @Autowired 构造器的参数 — 全部按类型查找
     */
    private Object[] resolveAutowiredConstructorArgs(Constructor<?> ctor) {
        Class<?>[] paramTypes = ctor.getParameterTypes();
        Object[] args = new Object[paramTypes.length];
        for (int i = 0; i < paramTypes.length; i++) {
            final Class<?> paramType = paramTypes[i];
            if (singletonsCurrentlyInCreation.stream().anyMatch(
                    name -> typeMatches(name, paramType))) {
                throw new RuntimeException(
                        "构造器循环依赖无法解决！类型 " + paramType.getName() + " 的 bean 正在创建中。");
            }
            args[i] = getBean(paramType);
        }
        return args;
    }

    /**
     * 自动注入 @Autowired 标记的字段
     * <p>对应 Spring: AutowiredAnnotationBeanPostProcessor
     */
    private void autowireFields(Object bean, Class<?> clazz) {
        for (Field field : clazz.getDeclaredFields()) {
            if (field.isAnnotationPresent(Autowired.class)) {
                Object dependency = getBean(field.getType());
                field.setAccessible(true);
                try {
                    field.set(bean, dependency);
                    System.out.println("  [@Autowired] " + field.getName() + " (" +
                            field.getType().getSimpleName() + ") → 已注入");
                } catch (IllegalAccessException e) {
                    throw new RuntimeException("无法注入字段 " + field.getName(), e);
                }
            }
        }
    }

    // ========== Aware ==========

    private void invokeAwareMethods(Object bean, String beanName) {
        if (bean instanceof BeanNameAware bna) {
            System.out.println("  [Aware] " + beanName + " → setBeanName(\"" + beanName + "\")");
            bna.setBeanName(beanName);
        }
    }

    // ========== Init ==========

    private void invokeInitMethods(Object bean, String beanName) throws Exception {
        if (bean instanceof InitializingBean ib) {
            System.out.println("  [Init] " + beanName + " → afterPropertiesSet()");
            ib.afterPropertiesSet();
        }
    }

    // ========== 销毁 ==========

    public void destroySingletons() {
        for (Map.Entry<String, DisposableBean> entry : disposableBeans.entrySet()) {
            try {
                System.out.println("  [Destroy] " + entry.getKey());
                entry.getValue().destroy();
            } catch (Exception e) {
                System.err.println("Error destroying bean: " + entry.getKey());
            }
        }
        disposableBeans.clear();
        singletonObjects.clear();
    }

    // ========== BPP ==========

    private Object applyBeanPostProcessorsBeforeInitialization(Object bean, String beanName) {
        Object result = bean;
        for (BeanPostProcessor p : beanPostProcessors) {
            Object processed = p.postProcessBeforeInitialization(result, beanName);
            if (processed != null) result = processed;
        }
        return result;
    }

    private Object applyBeanPostProcessorsAfterInitialization(Object bean, String beanName) {
        Object result = bean;
        for (BeanPostProcessor p : beanPostProcessors) {
            Object processed = p.postProcessAfterInitialization(result, beanName);
            if (processed != null) result = processed;
        }
        return result;
    }

    // ========== 属性注入（手动） ==========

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

    // ========== 构造器（手动） ==========

    private Object[] resolveConstructorArgs(BeanDefinition bd) {
        List<String> refs = bd.getConstructorArgRefs();
        Object[] args = new Object[refs.size()];
        for (int i = 0; i < refs.size(); i++) {
            if (singletonsCurrentlyInCreation.contains(refs.get(i)))
                throw new RuntimeException("构造器循环依赖无法解决！[" + refs.get(i) + "] 正在创建中。");
            args[i] = getBean(refs.get(i));
        }
        return args;
    }

    private Constructor<?> findConstructor(Class<?> clazz, int argCount) {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors())
            if (ctor.getParameterCount() == argCount) return ctor;
        throw new RuntimeException("No constructor with " + argCount + " args");
    }

    private boolean hasCircularDependencyPotential(BeanDefinition bd, Class<?> clazz) {
        return !bd.getPropertyValues().isEmpty() || hasAutowiredFields(clazz);
    }

    private boolean hasAutowiredFields(Class<?> clazz) {
        for (Field field : clazz.getDeclaredFields())
            if (field.isAnnotationPresent(Autowired.class)) return true;
        return false;
    }

    public int getBeanDefinitionCount() { return beanDefinitionMap.size(); }

    private boolean typeMatches(String beanName, Class<?> type) {
        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) return false;
        try {
            return type.isAssignableFrom(Class.forName(bd.getBeanClassName()));
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
