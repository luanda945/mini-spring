# mini-spring

从零手写 Spring IoC 容器，10 个版本逐步演进至接近 Spring Framework 的核心功能。

## 版本演进

| 版本 | 功能 | 对应Spring |
|------|------|-----------|
| v1 | 最简容器：Map<String, Object> | — |
| v2 | BeanDefinition 元数据 + 反射创建 | `BeanDefinition` |
| v3 | setter 属性注入 | `PropertyValue` |
| v4 | 构造器注入 | `ConstructorArgumentValues` |
| v5 | 三级缓存解决循环依赖 | `DefaultSingletonBeanRegistry` |
| v6 | BeanPostProcessor — AOP基石 | `BeanPostProcessor` |
| v7 | Aware + 生命周期接口 | `BeanNameAware`, `InitializingBean`, `DisposableBean` |
| v8 | @Autowired 自动装配 | `AutowiredAnnotationBeanPostProcessor` |
| v9 | 事件机制 | `ApplicationEvent`, `ApplicationListener` |
| v10 | AOP 动态代理 + 拦截器链 | `AbstractAutoProxyCreator` |

## 运行

```bash
./run.sh v1   # 运行 v1
./run.sh v5   # 运行 v5（循环依赖+三级缓存）
./run.sh v10  # 运行 v10（AOP）
```

## 项目结构

```
src/com/minispring/
├── v1/  BeanContainer, Demo
├── v2/  BeanDefinition, BeanFactory, Demo
├── v3/  setter 注入
├── v4/  构造器注入
├── v5/  三级缓存 + 循环依赖
├── v6/  BeanPostProcessor
├── v7/  Aware + InitializingBean + DisposableBean
├── v8/  @Autowired 自动装配
├── v9/  事件机制
└── v10/ AOP 动态代理
```
