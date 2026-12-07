package org.moboxmc.MoBoxGame.Sidebar.Integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * 通过 Bukkit ServicesManager 查找可选插件 API。
 *
 * 不直接引用其他插件类，避免可选插件缺失时触发类加载失败。
 */
public final class ServiceApiLookup {
    private static final String LEVEL_API = "org.moboxmc.MoBoxGame.Level.API.MoBoxGameLevelApi";
    private static final String VIP_API = "org.moboxmc.MoBoxGame.VIP.API.VipApi";
    private static final String POINTS_PACKAGE = "org.moboxmc.MoBoxGame.Points.API.";

    private ServiceApiLookup() {
    }

    public static Object findLevelApi() {
        return findExact(LEVEL_API);
    }

    public static Object findVipApi() {
        return findExact(VIP_API);
    }

    public static Object findPointsApi() {
        for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
            String name = serviceClass.getName();
            if (!name.startsWith(POINTS_PACKAGE)) {
                continue;
            }
            if (name.endsWith("PointsApi") || name.endsWith("MoBoxGamePointsApi")) {
                Object provider = providerOf(serviceClass);
                if (provider != null) {
                    return provider;
                }
            }
        }
        return null;
    }

    private static Object findExact(String className) {
        for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
            if (className.equals(serviceClass.getName())) {
                return providerOf(serviceClass);
            }
        }
        return null;
    }

    private static Object providerOf(Class<?> serviceClass) {
        RegisteredServiceProvider<?> registration =
                Bukkit.getServicesManager().getRegistration(serviceClass);
        return registration == null ? null : registration.getProvider();
    }
}