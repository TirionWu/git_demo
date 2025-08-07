package com.botaowu.demo.reflection;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

public class ReflectDemo {
    public static void main(String[] args) throws Exception {
        // 1. 获取 Student 类的 Class 对象
        Class<?> clazz = Class.forName("com.botaowu.demo.reflection.Student");

        // 2. 获取无参构造器，并创建 Student 实例
        Constructor<?> constructor = clazz.getConstructor();
        Object studentObj = constructor.newInstance();

        // 3. 获取 setName 方法，并调用
        Method setName = clazz.getMethod("setName", String.class);
        setName.invoke(studentObj, "Alice");

        // 4. 获取 sayHello 方法，并调用
        Method sayHello = clazz.getMethod("sayHello");
        sayHello.invoke(studentObj);
    }
}
