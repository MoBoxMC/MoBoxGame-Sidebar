package org.moboxmc.MoBoxGame.Sidebar.Service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Message.YamlMessageService;
import org.moboxmc.MoBoxGame.Sidebar.Config.DisplayProfile;
import org.moboxmc.MoBoxGame.Sidebar.Config.SidebarSettings;
import org.moboxmc.MoBoxGame.Sidebar.Integration.IntegrationManager;
import org.moboxmc.MoBoxGame.Sidebar.Model.PlayerSidebarState;
import org.moboxmc.MoBoxGame.Sidebar.MoBoxGameSidebar;
import org.moboxmc.MoBoxGame.Sidebar.Util.LegacyText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 侧边栏生命周期、刷新与热重载服务。
 */
public final class SidebarService {
    private final MoBoxGameSidebar plugin;
    private final LibApi lib;
    private final YamlConfigService configService;
    private final Map<UUID,PlayerSidebarState> states;
    private final PlaceholderService placeholderService;
    private SidebarSettings settings;
    private IntegrationManager integrations;
    private BukkitTask refreshTask;
    private boolean shuttingDown;

    public SidebarService(MoBoxGameSidebar plugin,LibApi lib,YamlConfigService configService,
                          SidebarSettings settings) {
        if (plugin == null || lib == null || configService == null || settings == null) {
            throw new IllegalArgumentException("SidebarService 初始化参数不能为空");
        }
        this.plugin = plugin;
        this.lib = lib;
        this.configService = configService;
        this.settings = settings;
        this.states = new HashMap<UUID,PlayerSidebarState>();
        this.placeholderService = new PlaceholderService(lib);
        this.integrations = new IntegrationManager(plugin,lib.getPlatform().getLogger(),settings);
    }

    public void start() {
        scheduleRefresh();
        for (Player player : Bukkit.getOnlinePlayers()) {
            handleJoin(player);
        }
    }

    public void handleJoin(Player player) {
        if (shuttingDown || player == null || states.containsKey(player.getUniqueId())) {
            return;
        }
        PlayerSidebarState state = new PlayerSidebarState(player.getUniqueId(),
                settings.isDefaultEnabled());
        states.put(player.getUniqueId(),state);
        if (state.isEnabled()) {
            applyPlayer(player,state);
        }
    }

    public void handleQuit(Player player) {
        if (player == null) {
            return;
        }
        PlayerSidebarState state = states.remove(player.getUniqueId());
        if (state != null && state.getBoard() != null) {
            state.getBoard().close(false);
        }
        integrations.clearPlayer(player.getUniqueId());
    }

    public void handleWorldChange(Player player) {
        if (player == null || shuttingDown) {
            return;
        }
        PlayerSidebarState state = states.get(player.getUniqueId());
        if (state != null && state.isEnabled()) {
            applyPlayer(player,state);
        }
    }

    public boolean toggle(Player player) {
        PlayerSidebarState state = states.get(player.getUniqueId());
        if (state == null) {
            state = new PlayerSidebarState(player.getUniqueId(),settings.isDefaultEnabled());
            states.put(player.getUniqueId(),state);
        }
        if (state.isEnabled()) {
            state.setEnabled(false);
            if (state.getBoard() != null) {
                state.getBoard().close(true);
                state.setBoard(null);
            }
            return false;
        }
        state.setEnabled(true);
        applyPlayer(player,state);
        return true;
    }

    public void refreshAll() {
        if (shuttingDown) {
            return;
        }
        for (PlayerSidebarState state : new ArrayList<PlayerSidebarState>(states.values())) {
            if (!state.isEnabled()) {
                continue;
            }
            Player player = Bukkit.getPlayer(state.getPlayerId());
            if (player == null || !player.isOnline()) {
                continue;
            }
            applyPlayer(player,state);
        }
    }

    private void applyPlayer(Player player,PlayerSidebarState state) {
        try {
            if (state.getBoard() == null) {
                state.setBoard(new SidebarBoard(player));
            }
            DisplayProfile profile = settings.getProfile(player.getWorld().getName(),lib.getServerId());
            Map<String,String> values = placeholderService.buildValues(player,settings,integrations);
            List<String> renderedLines = new ArrayList<String>(profile.getLines().size());
            for (String line : profile.getLines()) {
                renderedLines.add(placeholderService.render(line,player,values,settings,integrations));
            }
            state.getBoard().apply(profile.getTitle(),renderedLines,
                    settings.getMaxTitleLength(),settings.getMaxLineLength(),settings.getBlankLine());
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().error("刷新玩家侧边栏失败：" + player.getName(),e);
            if (state.getBoard() != null) {
                state.getBoard().close(true);
                state.setBoard(null);
            }
        }
    }

    public void reload() throws Exception {
        configService.reload();
        SidebarSettings reloaded = SidebarSettings.load(configService.getConfig());
        MessageService messages = new YamlMessageService(configService.getMessages());
        settings = reloaded;
        plugin.setMessages(messages);
        integrations.reload(reloaded);
        scheduleRefresh();
        refreshAll();
        lib.getPlatform().getLogger().info("MoBoxGame-Sidebar 配置与消息已重新加载");
    }

    private void scheduleRefresh() {
        if (refreshTask != null) {
            refreshTask.cancel();
        }
        if (shuttingDown) {
            return;
        }
        int interval = settings.getUpdateIntervalTicks();
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin,new Runnable() {
            @Override
            public void run() {
                refreshAll();
            }
        },interval,interval);
    }

    public Map<String,String> createStatusPlaceholders() {
        Map<String,String> values = new HashMap<String,String>();
        int enabled = 0;
        for (PlayerSidebarState state : states.values()) {
            Player player = Bukkit.getPlayer(state.getPlayerId());
            if (state.isEnabled() && player != null && player.isOnline()) {
                enabled++;
            }
        }
        DisplayProfile profile = settings.getProfile("",lib.getServerId());
        values.put("server",lib.getServerId());
        values.put("interval",String.valueOf(settings.getUpdateIntervalTicks()));
        values.put("enabled",String.valueOf(enabled));
        values.put("online",String.valueOf(Bukkit.getOnlinePlayers().size()));
        values.put("title",LegacyText.normalize(profile.getTitle()));
        values.put("points",statusText(integrations.getPointsStatus()));
        values.put("level",statusText(integrations.getLevelStatus()));
        values.put("vip",statusText(integrations.getVipStatus()));
        values.put("papi",statusText(integrations.getPlaceholderApiStatus()));
        return values;
    }

    private String statusText(IntegrationManager.IntegrationStatus status) {
        if (status == null) {
            return plugin.getMessages().get("integration.unavailable");
        }
        return plugin.getMessages().get("integration." + status.getMessageKey());
    }

    public void shutdown() {
        shuttingDown = true;
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        integrations.shutdown();
        for (PlayerSidebarState state : states.values()) {
            if (state.getBoard() != null) {
                state.getBoard().close(true);
            }
        }
        states.clear();
    }

    public SidebarSettings getSettings() {
        return settings;
    }

    public IntegrationManager getIntegrations() {
        return integrations;
    }
}