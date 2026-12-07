package org.moboxmc.MoBoxGame.Sidebar.Service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Sidebar.Config.SidebarSettings;
import org.moboxmc.MoBoxGame.Sidebar.Integration.IntegrationManager;
import org.moboxmc.MoBoxGame.Sidebar.Util.PingResolver;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 内置占位符与 PlaceholderAPI 解析。
 */
public final class PlaceholderService {
    private final LibApi lib;
    private final PingResolver pingResolver;

    public PlaceholderService(LibApi lib) {
        if (lib == null) {
            throw new IllegalArgumentException("LibApi 不能为空");
        }
        this.lib = lib;
        this.pingResolver = new PingResolver();
    }

    public Map<String,String> buildValues(Player player,SidebarSettings settings,
                                          IntegrationManager integrations) {
        Map<String,String> values = new LinkedHashMap<String,String>();
        values.put("player",player.getName());
        values.put("display_name",player.getDisplayName());
        values.put("world",player.getWorld().getName());
        values.put("server",lib.getServerId());
        values.put("online",String.valueOf(Bukkit.getOnlinePlayers().size()));
        values.put("max_players",String.valueOf(Bukkit.getMaxPlayers()));
        values.put("ping",pingResolver.resolve(player,settings.getPingUnavailable()));
        values.put("time",settings.getFormatSettings().formatTime());
        values.put("date",settings.getFormatSettings().formatDate());
        values.put("points",integrations.resolvePoints(player));
        values.put("level",integrations.resolveLevel(player));
        values.put("vip",integrations.resolveVip(player));
        values.put("vip_expiry",integrations.resolveVipExpiry(player));
        return values;
    }

    public String render(String text,Player player,Map<String,String> values,
                         SidebarSettings settings,IntegrationManager integrations) {
        String result = text == null ? "" : text;
        for (Map.Entry<String,String> entry : values.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}",entry.getValue());
        }
        if (settings.isPlaceholderApiEnabled()) {
            result = integrations.resolvePlaceholderApi(player,result);
        }
        return result;
    }
}