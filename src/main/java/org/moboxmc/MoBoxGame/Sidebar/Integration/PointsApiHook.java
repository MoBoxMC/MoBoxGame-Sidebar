package org.moboxmc.MoBoxGame.Sidebar.Integration;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * MoBoxGame-Points 可选 API 适配器。
 */
public final class PointsApiHook {
    private final Object api;
    private final Method getPointsMethod;
    private final Method getAccountMethod;
    private final Method accountPointsMethod;

    private PointsApiHook(Object api,Method getPointsMethod,Method getAccountMethod,
                          Method accountPointsMethod) {
        this.api = api;
        this.getPointsMethod = getPointsMethod;
        this.getAccountMethod = getAccountMethod;
        this.accountPointsMethod = accountPointsMethod;
    }

    public static PointsApiHook create(Object api) {
        if (api == null) {
            return null;
        }
        Method getPoints = findNumericMethod(api.getClass(),"getPoints");
        if (getPoints == null) {
            getPoints = findNumericMethod(api.getClass(),"getBalance");
        }
        if (getPoints != null) {
            return new PointsApiHook(api,getPoints,null,null);
        }
        try {
            Method getAccount = api.getClass().getMethod("getAccount",UUID.class);
            Method points = findNumericMethod(getAccount.getReturnType(),"getPoints");
            if (points == null) {
                points = findNumericMethod(getAccount.getReturnType(),"getBalance");
            }
            if (points != null) {
                return new PointsApiHook(api,null,getAccount,points);
            }
        } catch (NoSuchMethodException ignored) {
            //接口方法不匹配时由调用方显示不可用占位
        }
        return null;
    }

    public long read(UUID playerId) throws Exception {
        try {
            Object value;
            if (getPointsMethod != null) {
                value = getPointsMethod.invoke(api,playerId);
            } else {
                Object account = getAccountMethod.invoke(api,playerId);
                value = account == null ? null : accountPointsMethod.invoke(account);
            }
            if (value instanceof Number) {
                return ((Number) value).longValue();
            }
            throw new IllegalStateException("Points API 未返回数值");
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw new IllegalStateException(cause);
        }
    }

    private static Method findNumericMethod(Class<?> type,String name) {
        try {
            Method method = type.getMethod(name,UUID.class);
            Class<?> returnType = method.getReturnType();
            if (Number.class.isAssignableFrom(returnType)
                    || returnType == long.class || returnType == int.class) {
                return method;
            }
        } catch (NoSuchMethodException ignored) {
            //继续尝试其他兼容方法
        }
        return null;
    }
}