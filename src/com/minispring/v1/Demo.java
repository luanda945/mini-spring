package com.minispring.v1;

/**
 * v1 演示：手动创建对象，手动注册，手动控制依赖关系。
 * 完全没有"反转"——控制权还完全在调用者手里。
 */
public class Demo {

    // ========== 模拟业务类 ==========

    static class UserDao {
        public void save(String user) {
            System.out.println("  [UserDao] 保存用户: " + user);
        }
    }

    static class UserService {
        private UserDao userDao; // 依赖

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
        System.out.println("========== v1 最简容器演示 ==========\n");

        BeanContainer container = new BeanContainer();

        // 1. 手动 new 对象
        UserDao userDao = new UserDao();
        UserService userService = new UserService();

        // 2. 手动组装依赖（控制权在调用者手里）
        userService.setUserDao(userDao);

        // 3. 放进容器
        container.register("userDao", userDao);
        container.register("userService", userService);

        // 4. 从容器取出使用
        System.out.println("容器中有 " + container.size() + " 个 bean");
        UserService svc = (UserService) container.getBean("userService");
        svc.register("张三");

        System.out.println("\n问题：依赖还是手动 set 的，容器啥也没管。");
        System.out.println("v2 要解决：让容器负责创建对象、注入依赖。");
    }
}
