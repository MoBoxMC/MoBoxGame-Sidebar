package org.moboxmc.MoBoxGame.Sidebar.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Sidebar.MoBoxGameSidebar;
import org.moboxmc.MoBoxGame.Sidebar.Service.SidebarService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /sidebar 玩家与管理命令。
 */
public final class SidebarCommand implements CommandExecutor, TabCompleter {
    private static final String PERMISSION_USE = "moboxgame.sidebar.use";
    private static final String PERMISSION_ADMIN = "moboxgame.sidebar.admin";
    private static final String PERMISSION_RELOAD = "moboxgame.sidebar.admin.reload";
    private static final String PERMISSION_STATUS = "moboxgame.sidebar.admin.status";

    private final MoBoxGameSidebar plugin;

    public SidebarCommand(MoBoxGameSidebar plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender,label);
            return true;
        }
        String subCommand = args[0].toLowerCase(Locale.ROOT);
        if ("toggle".equals(subCommand)) {
            handleToggle(sender);
            return true;
        }
        if ("reload".equals(subCommand)) {
            handleReload(sender);
            return true;
        }
        if ("status".equals(subCommand)) {
            handleStatus(sender);
            return true;
        }
        sender.sendMessage(plugin.message("general.unknown-command",
                Collections.singletonMap("command",label)));
        return true;
    }

    private void handleToggle(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.message("general.player-only"));
            return;
        }
        if (!sender.hasPermission(PERMISSION_USE)) {
            sender.sendMessage(plugin.message("general.no-permission"));
            return;
        }
        SidebarService service = plugin.getSidebarService();
        if (service == null) {
            sender.sendMessage(plugin.message("general.internal-error"));
            return;
        }
        boolean enabled = service.toggle((Player) sender);
        sender.sendMessage(plugin.message(enabled ? "command.toggle-on" : "command.toggle-off"));
    }

    private void handleReload(CommandSender sender) {
        if (!canReload(sender)) {
            sender.sendMessage(plugin.message("general.no-permission"));
            return;
        }
        SidebarService service = plugin.getSidebarService();
        if (service == null) {
            sender.sendMessage(plugin.message("general.internal-error"));
            return;
        }
        try {
            service.reload();
            sender.sendMessage(plugin.message("admin.reload-success"));
        } catch (Exception e) {
            plugin.getLib().getPlatform().getLogger().error("Sidebar 配置重载失败",e);
            sender.sendMessage(plugin.message("admin.reload-failed"));
        }
    }

    private void handleStatus(CommandSender sender) {
        if (!canViewStatus(sender)) {
            sender.sendMessage(plugin.message("general.no-permission"));
            return;
        }
        SidebarService service = plugin.getSidebarService();
        if (service == null) {
            sender.sendMessage(plugin.message("general.internal-error"));
            return;
        }
        Map<String,String> placeholders = service.createStatusPlaceholders();
        List<String> lines = plugin.getMessages() == null
                ? Collections.<String>emptyList()
                : plugin.getMessages().getList("admin.status");
        for (String line : lines) {
            sender.sendMessage(format(line,placeholders));
        }
    }

    private void sendHelp(CommandSender sender,String label) {
        sender.sendMessage(plugin.rawMessage("command.help-header"));
        if (sender.hasPermission(PERMISSION_USE) && sender instanceof Player) {
            sender.sendMessage(plugin.rawMessage("command.help-toggle"));
        }
        if (canReload(sender)) {
            sender.sendMessage(plugin.rawMessage("command.help-admin-reload"));
        }
        if (canViewStatus(sender)) {
            sender.sendMessage(plugin.rawMessage("command.help-admin-status"));
        }
    }

    private boolean canReload(CommandSender sender) {
        return sender.hasPermission(PERMISSION_ADMIN) || sender.hasPermission(PERMISSION_RELOAD);
    }

    private boolean canViewStatus(CommandSender sender) {
        return sender.hasPermission(PERMISSION_ADMIN) || sender.hasPermission(PERMISSION_STATUS);
    }

    private String format(String template,Map<String,String> placeholders) {
        String result = template == null ? "" : template;
        for (Map.Entry<String,String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}",entry.getValue());
        }
        return ColorCode.translate(result);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> options = new ArrayList<String>();
        options.add("help");
        if (sender instanceof Player && sender.hasPermission(PERMISSION_USE)) {
            options.add("toggle");
        }
        if (canReload(sender)) {
            options.add("reload");
        }
        if (canViewStatus(sender)) {
            options.add("status");
        }
        List<String> result = new ArrayList<String>();
        for (String option : options) {
            if (option.startsWith(prefix)) {
                result.add(option);
            }
        }
        return result;
    }
}