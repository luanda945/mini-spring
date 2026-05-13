package com.minispring.v10;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * v10 演示：AOP 切面编程。
 *
 * <p>三个切面：
 * <ol>
 *   <li>事务切面 — 匹配 save* 方法，模拟事务 begin/commit/rollback
 *   <li>日志切面 — 匹配 register* 方法，打印入参和返回值
 *   <li>性能切面 — 匹配所有 public 方法，计算耗时
 * </ol>
 */
public class Demo {

    // ========== 接口与实现 ==========

    interface IUserDao {
        void save(String user);
    }

    interface IUserService {
        String register(String user);
    }

    static class UserDao implements IUserDao {
        @Override
        public void save(String user) {
            System.out.println("    [UserDao] 写入数据库: " + user);
        }
    }

    static class UserService implements IUserService {
        private IUserDao userDao;

        public void setUserDao(IUserDao userDao) { this.userDao = userDao; }

        @Override
        public String register(String user) {
            System.out.println("    [UserService] 注册用户: " + user);
            userDao.save(user);
            return "success:" + user;
        }
    }

    // ========== 切面 1：事务管理 ==========

    static PointcutAdvisor transactionAdvisor() {
        return new PointcutAdvisor(
                method -> method.getName().startsWith("save"),  // 切入点：save* 方法
                invocation -> {
                    System.out.println("    [事务] BEGIN");
                    try {
                        Object result = invocation.proceed();
                        System.out.println("    [事务] COMMIT");
                        return result;
                    } catch (Throwable e) {
                        System.out.println("    [事务] ROLLBACK");
                        throw e;
                    }
                }
        );
    }

    // ========== 切面 2：日志记录 ==========

    static PointcutAdvisor logAdvisor() {
        return new PointcutAdvisor(
                method -> method.getName().startsWith("register"),
                invocation -> {
                    System.out.println("    [日志] 调用: " + invocation.getMethod().getName()
                            + ", 参数: " + Arrays.toString(invocation.getArguments()));
                    Object result = invocation.proceed();
                    System.out.println("    [日志] 返回: " + result);
                    return result;
                }
        );
    }

    // ========== 切面 3：性能计时 ==========

    static PointcutAdvisor performanceAdvisor() {
        return new PointcutAdvisor(
                method -> true,  // 所有方法
                invocation -> {
                    long start = System.nanoTime();
                    Object result = invocation.proceed();
                    long cost = System.nanoTime() - start;
                    System.out.println("    [性能] " + invocation.getMethod().getName()
                            + " 耗时 " + cost / 1000 + "μs");
                    return result;
                }
        );
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v10 AOP 切面编程演示 ==========\n");

        // 1. 配置切面
        List<PointcutAdvisor> advisors = List.of(
                transactionAdvisor(),
                logAdvisor(),
                performanceAdvisor()
        );
        System.out.println("注册了 " + advisors.size() + " 个切面\n");

        // 2. 创建原始对象
        UserDao userDao = new UserDao();
        UserService userService = new UserService();
        userService.setUserDao(userDao);

        // 3. 通过 AopBeanPostProcessor 创建代理
        BeanPostProcessor aopBpp = new AopBeanPostProcessor(advisors);
        Object proxyUserDao = aopBpp.postProcessAfterInitialization(userDao, "userDao");
        Object proxyUserService = aopBpp.postProcessAfterInitialization(userService, "userService");

        // 4. 使用代理对象（透明！）
        System.out.println("--- 调用业务方法 ---");
        IUserService svc = (IUserService) proxyUserService;
        // UserService.register 会自动匹配两个切面: log + performance
        String result = svc.register("张三");

        // 5. 验证返回
        System.out.println("\n最终返回值: " + result);

        // 6. 检查代理
        System.out.println("\nuserService 实际类型: " + proxyUserService.getClass().getName());
        System.out.println("userDao 实际类型:     " + proxyUserDao.getClass().getName());

        System.out.println("\n关键设计：");
        System.out.println("  • 调用者拿到的是代理，但使用方式完全不变（接口相同）");
        System.out.println("  • 多个切面叠加：save → 事务，register → 日志，所有 → 性能");
        System.out.println("  • AopBeanPostProcessor 在 BPP.after 阶段创建代理");
        System.out.println("  • 这就是 Spring AOP 的核心原理");
    }
}
