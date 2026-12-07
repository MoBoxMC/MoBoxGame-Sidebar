package org.moboxmc.MoBoxGame.Sidebar;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Message.YamlMessageService;
import org.moboxmc.MoBoxGame.Sidebar.Command.SidebarCommand;
import org.moboxmc.MoBoxGame.Sidebar.Config.SidebarSettings;
import org.moboxmc.MoBoxGame.Sidebar.Listener.PlayerConnectionListener;
import org.moboxmc.MoBoxGame.Sidebar.Service.SidebarService;

import java.util.Map;
import java.util.logging.Level;

/**
 * MoBoxGame-Sidebar Spigot 插件入口。
 */
public final class MoBoxGameSidebar extends JavaPlugin {
    private static final String CONFIG_RESOURCE = "moboxgame/sidebar/config.yml";
    private static final String MESSAGES_RESOURCE = "moboxgame/sidebar/messages.yml";

    private YamlConfigService configService;
    private LibApi lib;
    private SidebarService sidebarService;
    private volatile MessageService messages;

    @Override
    public void onEnable() {
        try {
            configService = new YamlConfigService(getDataFolder().toPath(),
                    CONFIG_RESOURCE,MESSAGES_RESOURCE);
            lib = getServer().getServicesManager().load(LibApi.class);
            if (lib == null || !lib.isStarted()) {
                throw new IllegalStateException("MoBoxGame-Lib 共享插件未提供已启动的 LibApi");
            }
            SidebarSettings settings = SidebarSettings.load(configService.getConfig());
            messages = new YamlMessageService(configService.getMessages());
            sidebarService = new SidebarService(this,lib,configService,settings);
            sidebarService.start();
            registerCommand();
            getServer().getPluginManager().registerEvents(new PlayerConnectionListener(this),this);
            getLogger().info("MoBoxGame-Sidebar 已启用，server-id=" + lib.getServerId()
                    + "，刷新周期=" + settings.getUpdateIntervalTicks() + " tick");
        } catch (Exception e) {
            getLogger().log(Level.SEVERE,"MoBoxGame-Sidebar 初始化失败",e);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (sidebarService != null) {
            sidebarService.shutdown();
            sidebarService = null;
        }
        configService = null;
        lib = null;
        messages = null;
    }

    private void registerCommand() {
        PluginCommand command = getCommand("sidebar");
        if (command == null) {
            throw new IllegalStateException("plugin.yml 缺少命令：sidebar");
        }
        SidebarCommand executor = new SidebarCommand(this);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    public String message(String key) {
        MessageService current = messages;
        return current == null ? key : current.getWithPrefix(key);
    }

    public String message(String key,Map<String,?> placeholders) {
        MessageService current = messages;
        return current == null ? key : current.getWithPrefix(key,placeholders);
    }

    public String rawMessage(String key) {
        MessageService current = messages;
        return current == null ? key : current.get(key);
    }

    public void setMessages(MessageService messages) {
        this.messages = messages;
    }

    public MessageService getMessages() {
        return messages;
    }

    public LibApi getLib() {
        return lib;
    }

    public SidebarService getSidebarService() {
        return sidebarService;
    }
}