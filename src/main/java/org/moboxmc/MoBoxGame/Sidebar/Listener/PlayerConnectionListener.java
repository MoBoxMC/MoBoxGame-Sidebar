package org.moboxmc.MoBoxGame.Sidebar.Listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.moboxmc.MoBoxGame.Sidebar.MoBoxGameSidebar;
import org.moboxmc.MoBoxGame.Sidebar.Service.SidebarService;

/**
 * 玩家加入、离开与世界切换监听。
 */
public final class PlayerConnectionListener implements Listener {
    private final MoBoxGameSidebar plugin;

    public PlayerConnectionListener(MoBoxGameSidebar plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        SidebarService service = plugin.getSidebarService();
        if (service != null) {
            service.handleJoin(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        SidebarService service = plugin.getSidebarService();
        if (service != null) {
            service.handleQuit(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        SidebarService service = plugin.getSidebarService();
        if (service != null) {
            service.handleWorldChange(event.getPlayer());
        }
    }
}