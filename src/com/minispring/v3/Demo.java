package com.minispring.v3;

/**
 * v3 演示：容器自动注入依赖。
 * <p>调用者只需要声明"UserService 需要 userDao 这个属性"，
 * 容器会自动查找并注入，调用者不再需要手动 set。
 */
public class Demo {

    static class UserDao {
        public UserDao() { System.out.println("  [UserDao] 创建"); }

        public void save(String user) {
            System.out.println("  [UserDao] 保存用户: " + user);
        }
    }

    static class UserService {
        private UserDao userDao;

        public UserService() { System.out.println("  [UserService] 创建"); }

        // setter — 容器通过反射调用它
        public void setUserDao(UserDao userDao) {
            this.userDao = userDao;
        }

        public void register(String user) {
            System.out.println("  [UserService] 注册用户: " + user);
            userDao.save(user);
        }
    }

    public static void main(String[] args) {
        System.out.println("========== v3 属性注入演示 ==========\n");

        BeanFactory factory = new BeanFactory();

        // 1. 注册 BeanDefinition，声明属性依赖
        BeanDefinition userDaoDef = new BeanDefinition("com.minispring.v3.Demo$UserDao");

        BeanDefinition userServiceDef = new BeanDefinition("com.minispring.v3.Demo$UserService");
        userServiceDef.addPropertyValue(
                new BeanDefinition.PropertyValue("userDao", "userDao")
        );  // "userDao 这个属性引用了名为 userDao 的 bean"

        factory.registerBeanDefinition("userDao", userDaoDef);
        factory.registerBeanDefinition("userService", userServiceDef);

        System.out.println("注册了 " + factory.getBeanDefinitionCount() + " 个 BeanDefinition\n");

        // 2. 获取 userService — 容器自动创建 userDao 并注入
        System.out.println("--- 获取 userService ---");
        UserService svc = factory.getBean("userService", UserService.class);

        // 3. 直接使用，依赖已经自动注入了！
        System.out.println();
        svc.register("张三");

        System.out.println("\n进步：依赖注入由容器自动完成。");
        System.out.println("问题：只支持 setter 注入，不支持构造器注入；没有解决循环依赖。");
    }
}
