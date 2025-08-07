package com.botaowu.demo.reflection;


import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class Proxy implements InvocationHandler {
    private static Proxy instance;

    public static Proxy getInstance() {
        if (instance == null)
            instance = new Proxy();
        return instance;
    }

    private static String toCamelCase(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        if (s.length() == 1) {
            return s.toLowerCase();
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '_') {
                i++;
                if (i >= s.length()) {
                    String message = String.format(
                            "cannot cast %s which ends with '_' ", s
                    );
                    throw new IllegalArgumentException(message);
                }
                c = s.charAt(i);
                sb.append(Character.toUpperCase(c));
            } else {
                sb.append(c);
            }
        }
        log.debug("cast {} to {}", s, sb);
        return sb.toString();
    }

    private static @NotNull Class<?> getTargetClass(Method method) {
        Class<?> targetClass = method.getReturnType();
        log.info("targetClass: {}", targetClass.getName());
        if (targetClass.isInterface() && !targetClass.getName().startsWith("java.util.")) {
            throw new IllegalArgumentException("targetClass is not a class");
        }
        return targetClass;
    }

    private static <T> @NotNull T getObject(Class<T> targetClass, ResultSet resultSet)
            throws InstantiationException, IllegalAccessException,
            SQLException, NoSuchMethodException, InvocationTargetException {
        log.debug("targetClass: {}", targetClass);
        T targetObject = targetClass.getDeclaredConstructor().newInstance();
        Map<String, Object> columnMap = new HashMap<>();
        for (int i = 1; i <= resultSet.getMetaData().getColumnCount(); i++) {
            String columnName = resultSet.getMetaData().getColumnName(i);
            Object columnValue = resultSet.getObject(i);
            columnMap.put(toCamelCase(columnName), columnValue);
        }
        for (Field targetField : targetClass.getDeclaredFields()) {
            String targetFieldName = targetField.getName();
            Method setterMethod;
            try {
                setterMethod = targetClass.getDeclaredMethod(
                        "set" + Character.toUpperCase(targetFieldName.charAt(0)) + targetFieldName.substring(1),
                        targetField.getType()
                );
                log.debug("setterMethod: {}", setterMethod);
            } catch (NoSuchMethodException e) {
                log.warn("no setter method found for field {}", targetFieldName);
                continue;
            }
            Object columnValue = columnMap.get(toCamelCase(targetFieldName));
            if (columnValue == null) {
                log.warn("column value is null for field {}", targetFieldName);
                continue;
            }
            setterMethod.invoke(targetObject, columnValue);
        }
        return targetObject;
    }

    @SuppressWarnings("unchecked")
    public static <T> T newProxyInstance(Class<T> interfaceClass) {
        Object proxy = java.lang.reflect.Proxy.newProxyInstance(
                interfaceClass.getClassLoader(),
                new Class[]{interfaceClass},
                getInstance()
        );
        if (interfaceClass.isInstance(proxy))
            return (T) proxy;
        throw new IllegalArgumentException("proxy is not an instance of " + interfaceClass);
    }

    private Connection getConnection()
            throws SQLException {
        try {
            Config config = ConfigLoader.getInstance().load();
            DriverManager.setLogWriter(new PrintWriter(System.out));
            Connection connection = DriverManager.getConnection(
                    config.getDbUrl(),
                    config.getDbUser(),
                    config.getDbPassword()
            );
            log.info("connected to database");
            return connection;
        } catch (IOException ioException) {
            throw new SQLException("Failed to load properties file: " + ioException.getMessage(), ioException);
        }
    }

    private ResultSet executeQuery(Connection connection, String sql)
            throws SQLException {
        ResultSet resultSet = connection.createStatement().executeQuery(sql);
        log.info("fetched result for sql: *{}*", sql);
        return resultSet;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args)
            throws Throwable {
        ProxyMethod proxyMethod = method.getAnnotation(ProxyMethod.class);
        if (proxyMethod == null)
            throw new IllegalArgumentException("method is not annotated with @ProxyMethod");
        String sql = proxyMethod.value();
        Class<?> targetClass = getTargetClass(method);

        // see whether a list is needed

        Type genericReturnType = method.getGenericReturnType();
        if (genericReturnType instanceof ParameterizedType ) {
            ParameterizedType parameterizedType = (ParameterizedType) genericReturnType;
            log.info("genericReturnType: {}", genericReturnType);
            return selectLots(sql, (Class<?>) parameterizedType.getActualTypeArguments()[0])
                    ;
        } else return selectOne(sql, targetClass);
    }

    private Object selectOne(String sql, Class<?> targetClass) {
        try (Connection connection = getConnection()) {
            ResultSet resultSet = executeQuery(connection, sql);
            if (!resultSet.next()) {
                return null;
            }
            Object targetObject = getObject(targetClass, resultSet);
            log.debug("targetObject: {}", targetObject);
            return targetObject;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private <T> List<T> selectLots(String sql, Class<T> targetClass) throws InstantiationException, IllegalAccessException, SQLException, InvocationTargetException, NoSuchMethodException {
        List<T> targetObjects = new ArrayList<>();
        try (Connection connection = getConnection()) {
            ResultSet resultSet = executeQuery(connection, sql);
            while (resultSet.next()) {
                T targetObject = getObject(targetClass, resultSet); // 确保getObject返回的类型正确
                targetObjects.add(targetObject);
            }
        }
        return targetObjects;
    }

}
