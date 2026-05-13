package com.minispring.v3;

import java.util.List;
import java.util.ArrayList;

/**
 * v3 — 增强的 BeanDefinition，可以描述属性依赖
 */
public class BeanDefinition {

    private String beanClassName;
    private boolean singleton = true;
    private List<PropertyValue> propertyValues = new ArrayList<>();

    public BeanDefinition() {
    }

    public BeanDefinition(String beanClassName) {
        this.beanClassName = beanClassName;
    }

    public String getBeanClassName() {
        return beanClassName;
    }

    public void setBeanClassName(String beanClassName) {
        this.beanClassName = beanClassName;
    }

    public boolean isSingleton() {
        return singleton;
    }

    public void setSingleton(boolean singleton) {
        this.singleton = singleton;
    }

    public List<PropertyValue> getPropertyValues() {
        return propertyValues;
    }

    public void addPropertyValue(PropertyValue pv) {
        this.propertyValues.add(pv);
    }

    /**
     * 描述一个属性：属性名 + 引用的另一个 bean 的名字
     */
    public static class PropertyValue {
        private String name;   // 属性名，如 "userDao"
        private String ref;    // 引用 bean 名，如 "userDao"

        public PropertyValue(String name, String ref) {
            this.name = name;
            this.ref = ref;
        }

        public String getName() { return name; }
        public String getRef() { return ref; }
    }
}
