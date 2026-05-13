package com.minispring.v8;

/**
 * v8 演示：@Autowired 自动装配。
 * <p>不再需要手动在 BeanDefinition 中声明属性依赖！
 * 只需 @Autowired 标注字段，容器自动按类型查找并注入。
 */
public class Demo {

    // ===== 接口与实现（按接口注入） =====

    interface IUserDao {
        void save(String user);
    }

    static class UserDao implements IUserDao {
        public UserDao() { System.out.println("  [UserDao] 构造"); }
        @Override
        public void save(String user) {
            System.out.println("  [UserDao] 保存: " + user);
        }
    }

    // ===== 使用 @Autowired 的 Service =====

    static class UserService implements BeanNameAware {
        private String beanName;

        @Autowired                          // 自动注入！
        private IUserDao userDao;

        @Autowired                          // 自动注入！
        private EmailService emailService;

        public UserService() { System.out.println("  [UserService] 构造"); }

        @Override
        public void setBeanName(String name) {
            this.beanName = name;
        }

        public void register(String user) {
            System.out.println("  [" + beanName + "] 注册用户: " + user);
            userDao.save(user);
            emailService.send(user, "欢迎注册！");
        }
    }

    static class EmailService {
        public EmailService() { System.out.println("  [EmailService] 构造"); }
        public void send(String to, String msg) {
            System.out.println("  [EmailService] 发邮件给 " + to + ": " + msg);
        }
    }

    // ===== @Autowired 构造器 =====

    static class UserController {
        private final UserService userService; // 构造器注入

        @Autowired
        public UserController(UserService userService) {
            this.userService = userService;
        }

        public void handleRequest(String user) {
            System.out.println("  [UserController] 处理请求");
            userService.register(user);
        }
    }

    // ===== 入口 =====

    public static void main(String[] args) {
        System.out.println("========== v8 @Autowired 自动装配演示 ==========\n");

        BeanFactory factory = new BeanFactory();

        // 注册 BeanDefinition — 不再需要 addPropertyValue ！
        factory.registerBeanDefinition("userDao",
                new BeanDefinition("com.minispring.v8.Demo$UserDao"));
        factory.registerBeanDefinition("emailService",
                new BeanDefinition("com.minispring.v8.Demo$EmailService"));
        factory.registerBeanDefinition("userService",
                new BeanDefinition("com.minispring.v8.Demo$UserService"));
        factory.registerBeanDefinition("userController",
                new BeanDefinition("com.minispring.v8.Demo$UserController"));

        System.out.println("注册了 " + factory.getBeanDefinitionCount() + " 个 BeanDefinition\n");

        // 获取 controller — 所有 @Autowired 依赖自动解析
        System.out.println("--- 获取 userController ---");
        UserController controller = factory.getBean("userController", UserController.class);

        System.out.println();
        controller.handleRequest("张三");

        System.out.println("\n进步：无需手动配置依赖关系，@Autowired 自动按类型装配。");
        System.out.println("@Autowired 构造器 + @Autowired 字段 全部自动解析。");
    }
}
