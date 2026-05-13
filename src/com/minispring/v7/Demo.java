package com.minispring.v7;

/**
 * v7 演示：Aware 回调 + 生命周期接口
 */
public class Demo {

    // ========== 实现了生命周期接口的 Bean ==========

    static class UserService implements BeanNameAware, InitializingBean, DisposableBean {

        private String beanName;      // 通过 BeanNameAware 获取
        private String connectionUrl; // setter 注入
        private boolean initialized;

        public UserService() { System.out.println("  [UserService] 构造"); }

        public void setConnectionUrl(String url) {
            this.connectionUrl = url;
        }

        // ===== BeanNameAware =====
        @Override
        public void setBeanName(String name) {
            this.beanName = name;  // 容器回调，告诉 bean 自己的名字
        }

        // ===== InitializingBean =====
        @Override
        public void afterPropertiesSet() {
            if (beanName == null) throw new RuntimeException("beanName 不能为空！");
            System.out.println("    → 检查通过: beanName='" + beanName + "', url='" + connectionUrl + "'");
            this.initialized = true;
        }

        // ===== 业务方法 =====
        public void connect() {
            if (!initialized) throw new RuntimeException("还没初始化！");
            System.out.println("  [UserService] 连接 " + connectionUrl + " 成功 (bean: " + beanName + ")");
        }

        // ===== DisposableBean =====
        @Override
        public void destroy() {
            System.out.println("  [UserService] 断开连接，释放资源");
            this.initialized = false;
        }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v7 生命周期接口演示 ==========\n");

        BeanFactory factory = new BeanFactory();

        // 注册 Bean
        BeanDefinition userServiceDef = new BeanDefinition("com.minispring.v7.Demo$UserService");
        factory.registerBeanDefinition("userService", userServiceDef);

        System.out.println("--- 获取 userService ---");
        UserService svc = factory.getBean("userService", UserService.class);

        System.out.println();
        svc.connect();

        System.out.println();
        System.out.println("--- 容器销毁 ---");
        factory.destroySingletons();

        System.out.println("\n完整生命周期链：");
        System.out.println("  实例化 → 属性注入 → Aware → BPP.before → Init → BPP.after → 成品");
        System.out.println("  销毁时: → DisposableBean.destroy()");
    }
}
