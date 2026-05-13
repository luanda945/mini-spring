package com.minispring.v2;

/**
 * v2 演示：控制权开始反转。
 * <p>调用者不再手动 new 对象，而是告诉容器"我需要这些类"，
 * 容器负责创建并管理。
 */
public class Demo {

    // ========== 模拟业务类 ==========

    static class UserDao {
        public void save(String user) {
            System.out.println("  [UserDao] 保存用户: " + user);
        }
    }

    static class UserService {
        private UserDao userDao;

        public UserService() {
            System.out.println("  [UserService] 被容器创建");
        }

        public void setUserDao(UserDao userDao) {
            this.userDao = userDao;
        }

        public void register(String user) {
            System.out.println("  [UserService] 注册用户: " + user);
            userDao.save(user);
        }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v2 BeanDefinition 容器演示 ==========\n");

        BeanFactory factory = new BeanFactory();

        // 1. 注册 BeanDefinition（元数据），而不是注册已创建好的对象
        BeanDefinition userDaoDef = new BeanDefinition("com.minispring.v2.Demo$UserDao");
        BeanDefinition userServiceDef = new BeanDefinition("com.minispring.v2.Demo$UserService");

        factory.registerBeanDefinition("userDao", userDaoDef);
        factory.registerBeanDefinition("userService", userServiceDef);

        System.out.println("注册了 " + factory.getBeanDefinitionCount() + " 个 BeanDefinition\n");

        // 2. 获取 bean — 容器内部通过反射创建对象
        System.out.println("--- 第一次获取 ---");
        UserService svc = factory.getBean("userService", UserService.class);
        UserDao dao = factory.getBean("userDao", UserDao.class);

        // 注意：依赖还是空的！需要手动 set
        svc.setUserDao(dao);
        svc.register("张三");

        // 3. 再次获取 — 单例，直接从缓存返回（注意看日志，构造器只调用一次）
        System.out.println("\n--- 第二次获取（单例缓存） ---");
        UserService svc2 = factory.getBean("userService", UserService.class);
        System.out.println("svc == svc2 ? " + (svc == svc2));

        System.out.println("\n进步：容器通过反射创建对象，控制权开始反转。");
        System.out.println("问题：依赖还是手动 set，v3 要让容器自动注入依赖。");
    }
}
