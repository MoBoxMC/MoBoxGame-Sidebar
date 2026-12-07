package org.moboxmc.MoBoxGame.Sidebar.Integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Sidebar.Config.IntegrationSettings;
import org.moboxmc.MoBoxGame.Sidebar.Config.SidebarSettings;
import org.moboxmc.MoBoxGame.Sidebar.MoBoxGameSidebar;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 可选插件接入与异步缓存管理。
 *
 * 所有外部 API 读取都在异步线程执行，Sidebar 刷新时只读取内存快照。
 */
public final class IntegrationManager {
    private static final String POINTS_PLUGIN = "MoBoxGame-Points";
    private static final String LEVEL_PLUGIN = "MoBoxGame-Level";
    private static final String VIP_PLUGIN = "MoBoxGame-VIP";
    private static final String PAPI_PLUGIN = "PlaceholderAPI";

    private final MoBoxGameSidebar plugin;
    private final LibLogger logger;
    private final Map<UUID,PointsCache> pointsCache;
    private final Map<UUID,LevelCache> levelCache;
    private final Map<UUID,VipCache> vipCache;
    private final Set<UUID> pointsLoading;
    private final Set<UUID> levelLoading;
    private final Set<UUID> vipLoading;

    private volatile SidebarSettings settings;
    private volatile PointsApiHook pointsHook;
    private volatile LevelApiHook levelHook;
    private volatile VipApiHook vipHook;
    private volatile PlaceholderApiHook placeholderApiHook;
    private volatile IntegrationStatus pointsStatus;
    private volatile IntegrationStatus levelStatus;
    private volatile IntegrationStatus vipStatus;
    private volatile IntegrationStatus placeholderApiStatus;
    private volatile boolean shuttingDown;

    public IntegrationManager(MoBoxGameSidebar plugin,LibLogger logger,SidebarSettings settings) {
        if (plugin == null) {
            throw new IllegalArgumentException("插件不能为空");
        }
        if (logger == null) {
            throw new IllegalArgumentException("日志接口不能为空");
        }
        this.plugin = plugin;
        this.logger = logger;
        this.pointsCache = new ConcurrentHashMap<UUID,PointsCache>();
        this.levelCache = new ConcurrentHashMap<UUID,LevelCache>();
        this.vipCache = new ConcurrentHashMap<UUID,VipCache>();
        this.pointsLoading = Collections.newSetFromMap(new ConcurrentHashMap<UUID,Boolean>());
        this.levelLoading = Collections.newSetFromMap(new ConcurrentHashMap<UUID,Boolean>());
        this.vipLoading = Collections.newSetFromMap(new ConcurrentHashMap<UUID,Boolean>());
        reload(settings);
    }

    public void reload(SidebarSettings newSettings) {
        this.settings = newSettings;
        pointsCache.clear();
        levelCache.clear();
        vipCache.clear();
        pointsLoading.clear();
        levelLoading.clear();
        vipLoading.clear();
        discoverPlaceholderApi();
        discoverPoints();
        discoverLevel();
        discoverVip();
    }

    private void discoverPoints() {
        pointsHook = null;
        if (!settings.getPointsSettings().isEnabled()) {
            pointsStatus = IntegrationStatus.DISABLED;
            return;
        }
        Object api = ServiceApiLookup.findPointsApi();
        if (api != null) {
            pointsHook = PointsApiHook.create(api);
        }
        if (pointsHook != null) {
            pointsStatus = IntegrationStatus.CONNECTED;
            logger.info("已接入 MoBoxGame-Points API");
            return;
        }
        if (!isPluginPresent(POINTS_PLUGIN)) {
            pointsStatus = IntegrationStatus.MISSING;
            logger.info("未检测到 MoBoxGame-Points，{points} 使用配置的 missing-value");
            return;
        }
        if (placeholderApiHook != null) {
            pointsStatus = IntegrationStatus.CONNECTED;
            logger.info("MoBoxGame-Points API 未找到，{points} 将使用 PlaceholderAPI 变量");
            return;
        }
        pointsStatus = IntegrationStatus.UNAVAILABLE;
        logger.warn("检测到 MoBoxGame-Points，但 API 不可用，{points} 使用 unavailable-value");
    }

    private void discoverLevel() {
        levelHook = null;
        if (!settings.getLevelSettings().isEnabled()) {
            levelStatus = IntegrationStatus.DISABLED;
            return;
        }
        Object api = ServiceApiLookup.findLevelApi();
        if (api != null) {
            levelHook = LevelApiHook.create(api);
        }
        if (levelHook != null) {
            levelStatus = IntegrationStatus.CONNECTED;
            logger.info("已接入 MoBoxGame-Level API");
            return;
        }
        if (!isPluginPresent(LEVEL_PLUGIN)) {
            levelStatus = IntegrationStatus.MISSING;
            logger.info("未检测到 MoBoxGame-Level，{level} 使用配置的 missing-value");
            return;
        }
        levelStatus = IntegrationStatus.UNAVAILABLE;
        logger.warn("检测到 MoBoxGame-Level，但 API 不可用，{level} 使用 unavailable-value");
    }

    private void discoverVip() {
        vipHook = null;
        if (!settings.getVipSettings().isEnabled()) {
            vipStatus = IntegrationStatus.DISABLED;
            return;
        }
        Object api = ServiceApiLookup.findVipApi();
        if (api != null) {
            vipHook = VipApiHook.create(api);
        }
        if (vipHook != null) {
            vipStatus = IntegrationStatus.CONNECTED;
            logger.info("已接入 MoBoxGame-VIP API");
            return;
        }
        if (!isPluginPresent(VIP_PLUGIN)) {
            vipStatus = IntegrationStatus.MISSING;
            logger.info("未检测到 MoBoxGame-VIP，{vip} 使用配置的 missing-value");
            return;
        }
        vipStatus = IntegrationStatus.UNAVAILABLE;
        logger.warn("检测到 MoBoxGame-VIP，但 API 不可用，{vip} 使用 unavailable-value");
    }

    private void discoverPlaceholderApi() {
        placeholderApiHook = null;
        if (!settings.isPlaceholderApiEnabled()) {
            placeholderApiStatus = IntegrationStatus.DISABLED;
            return;
        }
        placeholderApiHook = PlaceholderApiHook.create(logger);
        if (placeholderApiHook != null) {
            placeholderApiStatus = IntegrationStatus.CONNECTED;
            logger.info("已启用 PlaceholderAPI 变量解析");
            return;
        }
        if (!isPluginPresent(PAPI_PLUGIN)) {
            placeholderApiStatus = IntegrationStatus.MISSING;
            logger.info("未检测到 PlaceholderAPI，%placeholder% 将原样保留");
            return;
        }
        placeholderApiStatus = IntegrationStatus.UNAVAILABLE;
    }

    public String resolvePoints(Player player) {
        IntegrationSettings config = settings.getPointsSettings();
        if (!config.isEnabled()) {
            return config.getMissingValue();
        }
        requestPoints(player.getUniqueId());
        PointsCache cached = pointsCache.get(player.getUniqueId());
        if (cached != null && cached.value != null) {
            return settings.getFormatSettings().formatPoints(cached.value.longValue());
        }
        String placeholderValue = resolvePointsFromPlaceholderApi(player);
        if (placeholderValue != null) {
            return placeholderValue;
        }
        if (cached != null && cached.failed) {
            return config.getUnavailableValue();
        }
        return config.getMissingValue();
    }

    public String resolveLevel(Player player) {
        IntegrationSettings config = settings.getLevelSettings();
        if (!config.isEnabled()) {
            return config.getMissingValue();
        }
        requestLevel(player.getUniqueId());
        LevelCache cached = levelCache.get(player.getUniqueId());
        if (cached != null && cached.value != null) {
            return String.valueOf(cached.value.getLevel());
        }
        if (cached != null && cached.failed) {
            return config.getUnavailableValue();
        }
        return config.getMissingValue();
    }

    public String resolveVip(Player player) {
        IntegrationSettings config = settings.getVipSettings();
        if (!config.isEnabled()) {
            return config.getMissingValue();
        }
        requestVip(player.getUniqueId());
        VipCache cached = vipCache.get(player.getUniqueId());
        if (cached != null && cached.value != null) {
            if (!cached.value.isActive()) {
                return config.getMissingValue();
            }
            String label = cached.value.getLabel();
            if (label == null || label.trim().isEmpty()) {
                label = settings.getVipLevelFormat().replace("{level}",
                        String.valueOf(cached.value.getLevel()));
            }
            return label;
        }
        if (cached != null && cached.failed) {
            return config.getUnavailableValue();
        }
        return config.getMissingValue();
    }

    public String resolveVipExpiry(Player player) {
        IntegrationSettings config = settings.getVipSettings();
        if (!config.isEnabled()) {
            return config.getExpiryMissingValue();
        }
        requestVip(player.getUniqueId());
        VipCache cached = vipCache.get(player.getUniqueId());
        if (cached != null && cached.value != null) {
            if (!cached.value.isActive()) {
                return config.getExpiryMissingValue();
            }
            return settings.getFormatSettings().formatVipExpiry(cached.value.getExpiresAt());
        }
        if (cached != null && cached.failed) {
            return config.getUnavailableValue();
        }
        return config.getExpiryMissingValue();
    }

    public String resolvePlaceholderApi(Player player,String text) {
        PlaceholderApiHook hook = placeholderApiHook;
        return hook == null ? text : hook.resolve(player,text);
    }

    private String resolvePointsFromPlaceholderApi(Player player) {
        PlaceholderApiHook hook = placeholderApiHook;
        if (hook == null) {
            return null;
        }
        IntegrationSettings config = settings.getPointsSettings();
        if (config.isUseFormattedPlaceholder()) {
            String formatted = resolvedValue(hook.resolve(player,"%moboxgame_points_formatted%"),
                    "%moboxgame_points_formatted%");
            if (formatted != null) {
                return formatted;
            }
        }
        return resolvedValue(hook.resolve(player,"%moboxgame_points%"),"%moboxgame_points%");
    }

    private String resolvedValue(String value,String placeholder) {
        if (value == null || value.trim().isEmpty() || value.equals(placeholder)
                || value.indexOf('%') >= 0) {
            return null;
        }
        return value;
    }

    private void requestPoints(final UUID playerId) {
        PointsApiHook hook = pointsHook;
        if (hook == null || !shouldRefresh(pointsCache.get(playerId),
                settings.getPointsSettings().getRefreshIntervalMillis())) {
            return;
        }
        if (!pointsLoading.add(playerId)) {
            return;
        }
        final PointsApiHook currentHook = hook;
        Bukkit.getScheduler().runTaskAsynchronously(plugin,new Runnable() {
            @Override
            public void run() {
                try {
                    long value = currentHook.read(playerId);
                    if (!shuttingDown) {
                        pointsCache.put(playerId,new PointsCache(value,false));
                    }
                } catch (Exception e) {
                    if (!shuttingDown) {
                        PointsCache previous = pointsCache.get(playerId);
                        if (previous == null || previous.value == null) {
                            pointsCache.put(playerId,new PointsCache(null,true));
                        } else {
                            pointsCache.put(playerId,new PointsCache(previous.value,false));
                        }
                        logger.warn("异步读取 Points 失败：" + playerId + " / " + e.getMessage());
                    }
                } finally {
                    pointsLoading.remove(playerId);
                }
            }
        });
    }

    private void requestLevel(final UUID playerId) {
        LevelApiHook hook = levelHook;
        if (hook == null || !shouldRefresh(levelCache.get(playerId),
                settings.getLevelSettings().getRefreshIntervalMillis())) {
            return;
        }
        if (!levelLoading.add(playerId)) {
            return;
        }
        final LevelApiHook currentHook = hook;
        Bukkit.getScheduler().runTaskAsynchronously(plugin,new Runnable() {
            @Override
            public void run() {
                try {
                    LevelApiHook.LevelValue value = currentHook.read(playerId);
                    if (!shuttingDown) {
                        levelCache.put(playerId,new LevelCache(value,false));
                    }
                } catch (Exception e) {
                    if (!shuttingDown) {
                        LevelCache previous = levelCache.get(playerId);
                        if (previous == null || previous.value == null) {
                            levelCache.put(playerId,new LevelCache(null,true));
                        } else {
                            levelCache.put(playerId,new LevelCache(previous.value,false));
                        }
                        logger.warn("异步读取 Level 失败：" + playerId + " / " + e.getMessage());
                    }
                } finally {
                    levelLoading.remove(playerId);
                }
            }
        });
    }

    private void requestVip(final UUID playerId) {
        VipApiHook hook = vipHook;
        if (hook == null || !shouldRefresh(vipCache.get(playerId),
                settings.getVipSettings().getRefreshIntervalMillis())) {
            return;
        }
        if (!vipLoading.add(playerId)) {
            return;
        }
        final VipApiHook currentHook = hook;
        Bukkit.getScheduler().runTaskAsynchronously(plugin,new Runnable() {
            @Override
            public void run() {
                try {
                    VipApiHook.VipValue value = currentHook.read(playerId);
                    if (!shuttingDown) {
                        vipCache.put(playerId,new VipCache(value,false));
                    }
                } catch (Exception e) {
                    if (!shuttingDown) {
                        VipCache previous = vipCache.get(playerId);
                        if (previous == null || previous.value == null) {
                            vipCache.put(playerId,new VipCache(null,true));
                        } else {
                            vipCache.put(playerId,new VipCache(previous.value,false));
                        }
                        logger.warn("异步读取 VIP 失败：" + playerId + " / " + e.getMessage());
                    }
                } finally {
                    vipLoading.remove(playerId);
                }
            }
        });
    }

    private boolean shouldRefresh(Object cache,long intervalMillis) {
        if (cache instanceof PointsCache) {
            return ((PointsCache) cache).loadedAt + intervalMillis <= System.currentTimeMillis();
        }
        if (cache instanceof LevelCache) {
            return ((LevelCache) cache).loadedAt + intervalMillis <= System.currentTimeMillis();
        }
        if (cache instanceof VipCache) {
            return ((VipCache) cache).loadedAt + intervalMillis <= System.currentTimeMillis();
        }
        return true;
    }

    public void clearPlayer(UUID playerId) {
        if (playerId == null) {
            return;
        }
        pointsCache.remove(playerId);
        levelCache.remove(playerId);
        vipCache.remove(playerId);
    }

    public IntegrationStatus getPointsStatus() {
        return pointsStatus;
    }

    public IntegrationStatus getLevelStatus() {
        return levelStatus;
    }

    public IntegrationStatus getVipStatus() {
        return vipStatus;
    }

    public IntegrationStatus getPlaceholderApiStatus() {
        return placeholderApiStatus;
    }

    public void shutdown() {
        shuttingDown = true;
        pointsCache.clear();
        levelCache.clear();
        vipCache.clear();
        pointsLoading.clear();
        levelLoading.clear();
        vipLoading.clear();
    }

    private boolean isPluginPresent(String pluginName) {
        return Bukkit.getPluginManager().getPlugin(pluginName) != null;
    }

    /**
     * 可选服务状态。
     */
    public enum IntegrationStatus {
        CONNECTED("connected"),
        MISSING("missing"),
        UNAVAILABLE("unavailable"),
        DISABLED("disabled");

        private final String messageKey;

        IntegrationStatus(String messageKey) {
            this.messageKey = messageKey;
        }

        public String getMessageKey() {
            return messageKey;
        }
    }

    private static final class PointsCache {
        private final Long value;
        private final boolean failed;
        private final long loadedAt;

        private PointsCache(Long value,boolean failed) {
            this.value = value;
            this.failed = failed;
            this.loadedAt = System.currentTimeMillis();
        }
    }

    private static final class LevelCache {
        private final LevelApiHook.LevelValue value;
        private final boolean failed;
        private final long loadedAt;

        private LevelCache(LevelApiHook.LevelValue value,boolean failed) {
            this.value = value;
            this.failed = failed;
            this.loadedAt = System.currentTimeMillis();
        }
    }

    private static final class VipCache {
        private final VipApiHook.VipValue value;
        private final boolean failed;
        private final long loadedAt;

        private VipCache(VipApiHook.VipValue value,boolean failed) {
            this.value = value;
            this.failed = failed;
            this.loadedAt = System.currentTimeMillis();
        }
    }
}