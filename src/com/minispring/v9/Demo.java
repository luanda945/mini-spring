package com.minispring.v9;

/**
 * v9 演示：事件机制 — 观察者模式。
 *
 * <pre>
 * UserService 发布 UserRegisteredEvent
 *       ↓                ↓
 *   EmailListener     LogListener
 *   (发欢迎邮件)       (记录日志)
 * </pre>
 */
public class Demo {

    // ========== 自定义事件 ==========

    static class UserRegisteredEvent extends ApplicationEvent {
        private final String username;

        public UserRegisteredEvent(Object source, String username) {
            super(source);
            this.username = username;
        }

        public String getUsername() { return username; }
    }

    // ========== 监听器 1：发送邮件 ==========

    static class EmailListener implements ApplicationListener<UserRegisteredEvent> {
        @Override
        public void onApplicationEvent(UserRegisteredEvent event) {
            System.out.println("  [EmailListener] 发送欢迎邮件给 " + event.getUsername());
        }
    }

    // ========== 监听器 2：记录日志 ==========

    static class LogListener implements ApplicationListener<UserRegisteredEvent> {
        @Override
        public void onApplicationEvent(UserRegisteredEvent event) {
            System.out.println("  [LogListener] 日志记录: 用户 " + event.getUsername()
                    + " 于 " + event.getTimestamp() + " 注册");
        }
    }

    // ========== 监听器 3：通用监听（接收所有事件） ==========

    static class AuditListener implements ApplicationListener<ApplicationEvent> {
        @Override
        public void onApplicationEvent(ApplicationEvent event) {
            System.out.println("  [AuditListener] 审计: " + event.getClass().getSimpleName()
                    + " 来自 " + event.getSource().getClass().getSimpleName());
        }
    }

    // ========== 事件发布者 ==========

    static class UserService {
        private final ApplicationEventMulticaster multicaster;

        public UserService(ApplicationEventMulticaster multicaster) {
            this.multicaster = multicaster;
        }

        public void register(String username) {
            System.out.println("  [UserService] 注册用户: " + username);
            // 发布事件 — 解耦！UserService 不需要知道谁在监听
            multicaster.multicastEvent(new UserRegisteredEvent(this, username));
        }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v9 事件机制演示 ==========\n");

        // 1. 创建广播器
        ApplicationEventMulticaster multicaster = new ApplicationEventMulticaster();

        // 2. 注册监听器
        multicaster.addApplicationListener(new EmailListener());
        multicaster.addApplicationListener(new LogListener());
        multicaster.addApplicationListener(new AuditListener());
        System.out.println();

        // 3. 创建发布者
        UserService userService = new UserService(multicaster);

        // 4. 执行业务 → 自动触发事件
        System.out.println("--- 用户注册 ---");
        userService.register("张三");

        System.out.println("\n--- 另一个用户注册 ---");
        userService.register("李四");

        System.out.println("\n关键设计：");
        System.out.println("  • UserService 只依赖一个广播器，不依赖任何具体监听器");
        System.out.println("  • 新增监听器（如发短信、发通知）不需要改 UserService 代码");
        System.out.println("  • 泛型解析确保监听器只收到自己关心的事件类型");
        System.out.println("  • 这是典型的观察者模式，Spring 事件机制的核心");
    }
}
