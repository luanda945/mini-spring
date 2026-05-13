package com.minispring.v5;

/**
 * v5 演示：循环依赖与三级缓存。
 *
 * <pre>
 * 场景一（成功）：setter 注入 A ↔ B 循环依赖
 *   A.setB(B)   B.setA(A)
 *   → 三级缓存提前暴露半成品，可以解决
 *
 * 场景二（失败）：构造器注入 A ↔ B 循环依赖
 *   A(B b), B(A a)
 *   → 构造参数必须立即获取完整对象，无法使用半成品，抛异常
 *
 * 这与 Spring 的行为完全一致。
 * </pre>
 */
public class Demo {

    // ========== 场景一：setter 注入循环依赖 ==========

    static class A {
        private B b;

        public A() { System.out.println("  [A] 实例化"); }

        public void setB(B b) { this.b = b; }
        public B getB() { return b; }
    }

    static class B {
        private A a;

        public B() { System.out.println("  [B] 实例化"); }

        public void setA(A a) { this.a = a; }
        public A getA() { return a; }
    }

    // ========== 场景二：构造器注入循环依赖 ==========

    static class Circle1 {
        public Circle1(Circle2 c2) { System.out.println("  [Circle1] 构造"); }
    }

    static class Circle2 {
        public Circle2(Circle1 c1) { System.out.println("  [Circle2] 构造"); }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        System.out.println("========== v5 循环依赖演示 ==========\n");

        // ============ 场景一：setter 注入 — 成功 ============
        System.out.println("=== 场景一：setter 注入 A ↔ B（应该成功）===\n");

        BeanFactory factory1 = new BeanFactory();

        BeanDefinition aDef = new BeanDefinition("com.minispring.v5.Demo$A");
        aDef.addPropertyValue(new BeanDefinition.PropertyValue("b", "b"));
        factory1.registerBeanDefinition("a", aDef);

        BeanDefinition bDef = new BeanDefinition("com.minispring.v5.Demo$B");
        bDef.addPropertyValue(new BeanDefinition.PropertyValue("a", "a"));
        factory1.registerBeanDefinition("b", bDef);

        System.out.println("--- 获取 a ---");
        A a = factory1.getBean("a", A.class);
        B b = factory1.getBean("b", B.class);
        System.out.println("\nA.b == b ? " + (a.getB() == b));
        System.out.println("B.a == a ? " + (b.getA() == a));
        System.out.println("\n>>> 循环依赖解决成功！\n");

        // ============ 场景二：构造器注入 — 失败 ============
        System.out.println("=== 场景二：构造器注入 Circle1 ↔ Circle2（应该失败）===\n");

        try {
            BeanFactory factory2 = new BeanFactory();

            BeanDefinition c1Def = new BeanDefinition("com.minispring.v5.Demo$Circle1");
            c1Def.addConstructorArgRef("circle2");
            factory2.registerBeanDefinition("circle1", c1Def);

            BeanDefinition c2Def = new BeanDefinition("com.minispring.v5.Demo$Circle2");
            c2Def.addConstructorArgRef("circle1");
            factory2.registerBeanDefinition("circle2", c2Def);

            factory2.getBean("circle1");
        } catch (Exception e) {
            System.err.println(">>> 构造器循环依赖被检测到：");
            System.err.println("    " + e.getCause().getMessage());
        }

        System.out.println("\n总结：三级缓存只解决 setter 注入的循环依赖，");
        System.out.println("构造器循环依赖无法解决（Spring 也是如此）。");
    }
}
