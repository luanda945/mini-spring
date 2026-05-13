package com.minispring.v4;

import java.util.ArrayList;
import java.util.List;

/**
 * v4 — 同时支持属性注入和构造器注入
 */
public class BeanDefinition {

    private String beanClassName;
    private boolean singleton = true;
    private List<PropertyValue> propertyValues = new ArrayList<>();
    private List<String> constructorArgRefs = new ArrayList<>(); // 构造器参数（按顺序）

    public BeanDefinition() {
    }

    public BeanDefinition(String beanClassName) {
        this.beanClassName = beanClassName;
    }

    public String getBeanClassName() { return beanClassName; }
    public void setBeanClassName(String beanClassName) { this.beanClassName = beanClassName; }

    public boolean isSingleton() { return singleton; }
    public void setSingleton(boolean singleton) { this.singleton = singleton; }

    public List<PropertyValue> getPropertyValues() { return propertyValues; }
    public void addPropertyValue(PropertyValue pv) { this.propertyValues.add(pv); }

    public List<String> getConstructorArgRefs() { return constructorArgRefs; }
    public void addConstructorArgRef(String refBeanName) { this.constructorArgRefs.add(refBeanName); }

    public static class PropertyValue {
        private String name;
        private String ref;

        public PropertyValue(String name, String ref) {
            this.name = name;
            this.ref = ref;
        }

        public String getName() { return name; }
        public String getRef() { return ref; }
    }
}
