package org.moboxmc.MoBoxGame.Sidebar.Util;

import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 兼容不同服务端版本的玩家延迟读取工具。
 *
 * 1.8.8 API 未提供 Player#getPing，因此优先调用新版本公开方法，
 * 再回退到 CraftPlayer 的内部 ping/latency 字段。
 */
public final class PingResolver {
    private Accessor accessor;
    private boolean resolved;

    public String resolve(Player player,String fallback) {
        if (player == null) {
            return fallback;
        }
        if (!resolved) {
            accessor = findAccessor(player);
            resolved = true;
        }
        if (accessor == null) {
            return fallback;
        }
        try {
            int ping = accessor.read(player);
            return ping < 0 ? fallback : String.valueOf(ping);
        } catch (Exception e) {
            return fallback;
        }
    }

    private Accessor findAccessor(Player player) {
        Method direct = findNumberMethod(player.getClass(),"getPing");
        if (direct != null) {
            return new MethodAccessor(direct,false);
        }
        try {
            Object spigot = player.spigot();
            Method spigotMethod = findNumberMethod(spigot.getClass(),"getPing");
            if (spigotMethod != null) {
                return new MethodAccessor(spigotMethod,true);
            }
        } catch (RuntimeException ignored) {
            //当前服务端没有 Player.Spigot#getPing，继续尝试内部字段
        }
        try {
            Method getHandle = player.getClass().getMethod("getHandle");
            Object handle = getHandle.invoke(player);
            Field field = findField(handle.getClass(),"ping");
            if (field == null) {
                field = findField(handle.getClass(),"latency");
            }
            if (field != null) {
                field.setAccessible(true);
                return new FieldAccessor(field,getHandle);
            }
        } catch (Exception ignored) {
            //无法读取时使用配置的回退文本
        }
        return null;
    }

    private Method findNumberMethod(Class<?> type,String name) {
        try {
            Method method = type.getMethod(name);
            Class<?> returnType = method.getReturnType();
            if (returnType == int.class || returnType == Integer.class
                    || returnType == long.class || returnType == Long.class) {
                return method;
            }
        } catch (NoSuchMethodException ignored) {
            //继续尝试其他读取方式
        }
        return null;
    }

    private Field findField(Class<?> type,String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private interface Accessor {
        int read(Player player) throws Exception;
    }

    private static final class MethodAccessor implements Accessor {
        private final Method method;
        private final boolean useSpigot;

        private MethodAccessor(Method method,boolean useSpigot) {
            this.method = method;
            this.useSpigot = useSpigot;
        }

        @Override
        public int read(Player player) throws Exception {
            Object target = useSpigot ? player.spigot() : player;
            Object value = method.invoke(target);
            return value instanceof Number ? ((Number) value).intValue() : -1;
        }
    }

    private static final class FieldAccessor implements Accessor {
        private final Field field;
        private final Method getHandle;

        private FieldAccessor(Field field,Method getHandle) {
            this.field = field;
            this.getHandle = getHandle;
        }

        @Override
        public int read(Player player) throws Exception {
            Object handle = getHandle.invoke(player);
            Object value = field.get(handle);
            return value instanceof Number ? ((Number) value).intValue() : -1;
        }
    }
}