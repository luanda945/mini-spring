package com.minispring.v4;

/**
 * v4 演示：构造器注入 + 属性注入。
 * <p>UserService 通过构造器接收 UserDao，
 * UserController 通过构造器接收 UserService，通过 setter 接收配置属性。
 */
public class Demo {

    // ========== 模拟业务类 ==========

    static class UserDao {
        public UserDao() { System.out.println("  [UserDao] 创建"); }
        public void save(String user) { System.out.println("  [UserDao] 保存用户: " + user); }
    }

    static class UserService {
        private final UserDao userDao; // 通过构造器注入

        public UserService(UserDao userDao) {
            this.userDao = userDao;
        }

        public void register(String user) {
            System.out.println("  [UserService] 注册用户: " + user);
            userDao.save(user);
        }
    }

    static class UserController {
        private final UserService userService; // 构造器注入

        public UserController(UserService userService) {
            this.userService = userService;
        }

        public void handleRequest(String user) {
            System.out.println("  [UserController] 收到请求");
            userService.register(user);
        }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v4 构造器注入演示 ==========\n");

        BeanFactory factory = new BeanFactory();

        // userDao — 无参构造器，不需要构造器参数
        BeanDefinition userDaoDef = new BeanDefinition("com.minispring.v4.Demo$UserDao");
        factory.registerBeanDefinition("userDao", userDaoDef);

        // userService — 构造器需要 userDao
        BeanDefinition userServiceDef = new BeanDefinition("com.minispring.v4.Demo$UserService");
        userServiceDef.addConstructorArgRef("userDao");  // 构造器参数依赖
        factory.registerBeanDefinition("userService", userServiceDef);

        // userController — 构造器需要 userService
        BeanDefinition controllerDef = new BeanDefinition("com.minispring.v4.Demo$UserController");
        controllerDef.addConstructorArgRef("userService");
        factory.registerBeanDefinition("userController", controllerDef);

        System.out.println("注册了 " + factory.getBeanDefinitionCount() + " 个 BeanDefinition\n");

        // 获取 — 容器自动解析构造器参数链：userController → userService → userDao
        System.out.println("--- 获取 userController ---");
        UserController controller = factory.getBean("userController", UserController.class);
        System.out.println();
        controller.handleRequest("张三");

        System.out.println("\n进步：支持构造器注入，依赖解析自动递归。");
        System.out.println("问题：如果有循环依赖（A 构造器需要 B，B 构造器需要 A），会死循环。");
    }
}
