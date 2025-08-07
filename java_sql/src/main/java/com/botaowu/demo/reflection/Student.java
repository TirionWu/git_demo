package com.botaowu.demo.reflection;

public class Student {
    private String name;

    public Student() {
        System.out.println("无参构造函数被调用");
    }

    public void setName(String name) {
        this.name = name;
    }

    public void sayHello() {
        System.out.println("你好，我是 " + name);
    }
}

