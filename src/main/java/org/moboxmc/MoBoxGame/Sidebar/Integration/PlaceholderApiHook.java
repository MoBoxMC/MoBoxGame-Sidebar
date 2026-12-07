package org.moboxmc.MoBoxGame.Sidebar.Integration;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.lang.reflect.Method;

/**
 * PlaceholderAPI 可选适配器。
 */
public final class PlaceholderApiHook {
    private static final String PLUGIN_NAME = "PlaceholderAPI";

    private final Method setPlaceholdersMethod;
    private final LibLogger logger;
    private boolean warned;

    private PlaceholderApiHook(Method setPlaceholdersMethod,LibLogger logger) {
        this.setPlaceholdersMethod = setPlaceholdersMethod;
        this.logger = logger;
    }

    public static PlaceholderApiHook create(LibLogger logger) {
        if (Bukkit.getPluginManager().getPlugin(PLUGIN_NAME) == null) {
            return null;
        }
        try {
            Class<?> api = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method method = api.getMethod("setPlaceholders",OfflinePlayer.class,String.class);
            return new PlaceholderApiHook(method,logger);
        } catch (Exception e) {
            logger.warn("检测到 PlaceholderAPI，但接口不可用：" + e.getMessage());
            return null;
        }
    }

    public String resolve(Player player,String text) {
        if (text == null || text.indexOf('%') < 0) {
            return text;
        }
        try {
            Object value = setPlaceholdersMethod.invoke(null,player,text);
            return value == null ? text : String.valueOf(value);
        } catch (Exception e) {
            if (!warned) {
                warned = true;
                logger.warn("PlaceholderAPI 解析失败，后续变量将保留原样：" + e.getMessage());
            }
            return text;
        }
    }
}