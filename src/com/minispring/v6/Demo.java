package com.minispring.v6;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

/**
 * v6 演示：BeanPostProcessor — AOP 的基石。
 *
 * <p>场景：
 * <ol>
 *   <li>注册一个普通 Bean（UserService）
 *   <li>注册一个 LoggingPostProcessor — 打印 init 前后日志
 *   <li>注册一个 PerformancePostProcessor — 用动态代理包装，计算方法耗时
 *   <li>最终 getBean 拿到的就是被增强过的代理对象
 * </ol>
 */
public class Demo {

    // ========== 接口与实现 ==========

    interface IUserService {
        void register(String user);
    }

    static class UserService implements IUserService {
        public UserService() { System.out.println("  [UserService] 构造"); }

        public void setSomeProperty(String val) {}

        @Override
        public void register(String user) {
            System.out.println("  [UserService] 注册用户: " + user);
        }
    }

    // ========== 无需增强的 Bean ==========

    static class UserDao {
        public UserDao() { System.out.println("  [UserDao] 构造"); }
        public void save(String user) {
            System.out.println("  [UserDao] 保存用户: " + user);
        }
    }

    // ========== BeanPostProcessor 1：日志 ==========

    static class LoggingPostProcessor implements BeanPostProcessor {
        @Override
        public Object postProcessBeforeInitialization(Object bean, String beanName) {
            System.out.println("  [LogBPP.before] " + beanName + " (" + bean.getClass().getSimpleName() + ")");
            return bean;
        }

        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
            System.out.println("  [LogBPP.after]  " + beanName + " (" + bean.getClass().getSimpleName() + ")");
            return bean;
        }
    }

    // ========== BeanPostProcessor 2：性能代理 ==========

    static class PerformancePostProcessor implements BeanPostProcessor {
        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
            Class<?> clazz = bean.getClass();
            Class<?>[] interfaces = clazz.getInterfaces();

            // 如果 bean 实现了接口，就创建 JDK 动态代理
            if (interfaces.length > 0) {
                System.out.println("  [PerfBPP] 为 " + beanName + " 创建性能代理");
                return Proxy.newProxyInstance(
                        clazz.getClassLoader(),
                        interfaces,
                        new PerformanceHandler(bean) // 保存原 bean 引用
                );
            }
            return bean;
        }
    }

    static class PerformanceHandler implements InvocationHandler {
        private final Object target;

        PerformanceHandler(Object target) { this.target = target; }

        @Override
        public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) throws Throwable {
            long start = System.nanoTime();
            Object result = method.invoke(target, args);
            long cost = System.nanoTime() - start;
            System.out.println("  [PerfProxy] " + method.getName() + " 耗时: " + cost + "ns");
            return result;
        }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v6 BeanPostProcessor 演示 ==========\n");

        // 1. 创建容器
        BeanFactory factory = new BeanFactory();

        // 2. 先注册 BeanPostProcessor（Spring 中也是这样，BPP 先于普通 bean 注册）
        //    注意：这里我们手动注册 BPP 到容器。后续版本会支持自动扫描
        factory.addBeanPostProcessor(new LoggingPostProcessor());
        factory.addBeanPostProcessor(new PerformancePostProcessor());
        System.out.println("注册了 2 个 BeanPostProcessor\n");

        // 3. 注册普通 Bean
        BeanDefinition userDaoDef = new BeanDefinition("com.minispring.v6.Demo$UserDao");
        factory.registerBeanDefinition("userDao", userDaoDef);

        BeanDefinition userServiceDef = new BeanDefinition("com.minispring.v6.Demo$UserService");
        factory.registerBeanDefinition("userService", userServiceDef);

        System.out.println("注册了 " + factory.getBeanDefinitionCount() + " 个 BeanDefinition\n");

        // 4. 获取 userService — 注意：拿到的是代理对象！
        System.out.println("--- 获取 userService ---");
        IUserService svc = factory.getBean("userService", IUserService.class);
        System.out.println("\n实际类型: " + svc.getClass().getName());
        System.out.println();
        svc.register("张三");

        // 5. 获取 userDao — 没有实现接口，不会被代理
        System.out.println("\n--- 获取 userDao ---");
        UserDao dao = factory.getBean("userDao", UserDao.class);
        System.out.println("实际类型: " + dao.getClass().getName());
        dao.save("张三");

        System.out.println("\n结论：BeanPostProcessor 是 Spring AOP 的基石。");
        System.out.println("postProcessAfterInitialization 可以返回代理对象代替原对象，");
        System.out.println("调用者无感知，因为接口类型匹配。");
    }
}
