package org.moboxmc.MoBoxGame.Sidebar.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 插件运行期只读配置快照。
 */
public final class SidebarSettings {
    public static final int CURRENT_CONFIG_VERSION = 1;

    private final int configVersion;
    private final boolean defaultEnabled;
    private final int updateIntervalTicks;
    private final int maxLineLength;
    private final int maxTitleLength;
    private final String blankLine;
    private final DisplayProfile defaultProfile;
    private final Map<String,DisplayProfile> worldOverrides;
    private final Map<String,DisplayProfile> serverOverrides;
    private final FormatSettings formatSettings;
    private final String pingUnavailable;
    private final IntegrationSettings pointsSettings;
    private final IntegrationSettings levelSettings;
    private final IntegrationSettings vipSettings;
    private final String vipLevelFormat;
    private final boolean placeholderApiEnabled;

    private SidebarSettings(int configVersion,boolean defaultEnabled,int updateIntervalTicks,
                            int maxLineLength,int maxTitleLength,String blankLine,
                            DisplayProfile defaultProfile,Map<String,DisplayProfile> worldOverrides,
                            Map<String,DisplayProfile> serverOverrides,FormatSettings formatSettings,
                            String pingUnavailable,IntegrationSettings pointsSettings,
                            IntegrationSettings levelSettings,IntegrationSettings vipSettings,
                            String vipLevelFormat,boolean placeholderApiEnabled) {
        this.configVersion = configVersion;
        this.defaultEnabled = defaultEnabled;
        this.updateIntervalTicks = updateIntervalTicks;
        this.maxLineLength = maxLineLength;
        this.maxTitleLength = maxTitleLength;
        this.blankLine = blankLine;
        this.defaultProfile = defaultProfile;
        this.worldOverrides = worldOverrides;
        this.serverOverrides = serverOverrides;
        this.formatSettings = formatSettings;
        this.pingUnavailable = pingUnavailable;
        this.pointsSettings = pointsSettings;
        this.levelSettings = levelSettings;
        this.vipSettings = vipSettings;
        this.vipLevelFormat = vipLevelFormat;
        this.placeholderApiEnabled = placeholderApiEnabled;
    }

    public static SidebarSettings load(Config config) {
        int configVersion = config.getInt("config-version",-1);
        if (configVersion != CURRENT_CONFIG_VERSION) {
            throw new IllegalArgumentException("配置版本不匹配：当前支持 " + CURRENT_CONFIG_VERSION
                    + "，配置文件为 " + configVersion);
        }
        int updateIntervalTicks = config.getInt("sidebar.update-interval-ticks",20);
        if (updateIntervalTicks < 1 || updateIntervalTicks > 2400) {
            throw new IllegalArgumentException("sidebar.update-interval-ticks 必须在 1-2400 之间");
        }
        int maxLineLength = config.getInt("sidebar.max-line-length",32);
        if (maxLineLength < 1 || maxLineLength > 32) {
            throw new IllegalArgumentException("sidebar.max-line-length 必须在 1-32 之间");
        }
        int maxTitleLength = config.getInt("sidebar.max-title-length",32);
        if (maxTitleLength < 1 || maxTitleLength > 32) {
            throw new IllegalArgumentException("sidebar.max-title-length 必须在 1-32 之间");
        }
        String blankLine = config.getString("sidebar.blank-line"," ");

        DisplayProfile defaultProfile = DisplayProfile.global(config.getSection("sidebar"));
        Map<String,DisplayProfile> worldOverrides =
                loadOverrides(config.getSection("overrides.worlds"));
        Map<String,DisplayProfile> serverOverrides =
                loadOverrides(config.getSection("overrides.servers"));

        IntegrationSettings points = IntegrationSettings.load(config,"integrations.points",
                "&c不可用","&c不可用","-",true);
        IntegrationSettings level = IntegrationSettings.load(config,"integrations.level",
                "0","&c不可用","-",false);
        IntegrationSettings vip = IntegrationSettings.load(config,"integrations.vip",
                "&7普通玩家","&c不可用","-",false);

        return new SidebarSettings(
                configVersion,
                config.getBoolean("sidebar.default-enabled",true),
                updateIntervalTicks,
                maxLineLength,
                maxTitleLength,
                blankLine,
                defaultProfile,
                worldOverrides,
                serverOverrides,
                FormatSettings.load(config),
                config.getString("placeholders.ping-unavailable","-"),
                points,
                level,
                vip,
                config.getString("integrations.vip.level-format","VIP {level}"),
                config.getBoolean("integrations.placeholder-api.enabled",true));
    }

    private static Map<String,DisplayProfile> loadOverrides(Config section) {
        Map<String,DisplayProfile> result = new LinkedHashMap<String,DisplayProfile>();
        for (Map.Entry<String,Object> entry : section.asMap().entrySet()) {
            if (!(entry.getValue() instanceof Map)) {
                continue;
            }
            Map<String,Object> values = castMap(entry.getValue());
            result.put(entry.getKey(),DisplayProfile.override(new MapConfig(values)));
        }
        return Collections.unmodifiableMap(result);
    }

    @SuppressWarnings("unchecked")
    private static Map<String,Object> castMap(Object value) {
        return (Map<String,Object>) value;
    }

    public DisplayProfile getProfile(String worldName,String serverId) {
        DisplayProfile resolved = defaultProfile;
        DisplayProfile world = worldOverrides.get(worldName);
        if (world != null) {
            resolved = world.resolve(resolved);
        }
        DisplayProfile server = serverOverrides.get(serverId);
        if (server != null) {
            resolved = server.resolve(resolved);
        }
        return resolved;
    }

    public int getConfigVersion() {
        return configVersion;
    }

    public boolean isDefaultEnabled() {
        return defaultEnabled;
    }

    public int getUpdateIntervalTicks() {
        return updateIntervalTicks;
    }

    public int getMaxLineLength() {
        return maxLineLength;
    }

    public int getMaxTitleLength() {
        return maxTitleLength;
    }

    public String getBlankLine() {
        return blankLine;
    }

    public Map<String,DisplayProfile> getWorldOverrides() {
        return worldOverrides;
    }

    public Map<String,DisplayProfile> getServerOverrides() {
        return serverOverrides;
    }

    public FormatSettings getFormatSettings() {
        return formatSettings;
    }

    public String getPingUnavailable() {
        return pingUnavailable;
    }

    public IntegrationSettings getPointsSettings() {
        return pointsSettings;
    }

    public IntegrationSettings getLevelSettings() {
        return levelSettings;
    }

    public IntegrationSettings getVipSettings() {
        return vipSettings;
    }

    public String getVipLevelFormat() {
        return vipLevelFormat;
    }

    public boolean isPlaceholderApiEnabled() {
        return placeholderApiEnabled;
    }
}