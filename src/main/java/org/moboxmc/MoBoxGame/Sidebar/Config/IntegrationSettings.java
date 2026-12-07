package org.moboxmc.MoBoxGame.Sidebar.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;

/**
 * 单个可选服务接入配置。
 */
public final class IntegrationSettings {
    private final boolean enabled;
    private final int refreshIntervalSeconds;
    private final String missingValue;
    private final String unavailableValue;
    private final String expiryMissingValue;
    private final boolean useFormattedPlaceholder;

    private IntegrationSettings(boolean enabled,int refreshIntervalSeconds,String missingValue,
                                String unavailableValue,String expiryMissingValue,
                                boolean useFormattedPlaceholder) {
        this.enabled = enabled;
        this.refreshIntervalSeconds = refreshIntervalSeconds;
        this.missingValue = missingValue;
        this.unavailableValue = unavailableValue;
        this.expiryMissingValue = expiryMissingValue;
        this.useFormattedPlaceholder = useFormattedPlaceholder;
    }

    public static IntegrationSettings load(Config config,String path,String defaultMissing,
                                           String defaultUnavailable,String defaultExpiryMissing,
                                           boolean defaultUseFormatted) {
        int seconds = config.getInt(path + ".refresh-interval-seconds",15);
        if (seconds < 1 || seconds > 3600) {
            throw new IllegalArgumentException(path + ".refresh-interval-seconds 必须在 1-3600 之间");
        }
        String missing = config.getString(path + ".missing-value",defaultMissing);
        String unavailable = config.getString(path + ".unavailable-value",defaultUnavailable);
        String expiryMissing = config.getString(path + ".expiry-missing-value",defaultExpiryMissing);
        boolean formatted = config.getBoolean(path + ".use-formatted-placeholder",defaultUseFormatted);
        return new IntegrationSettings(
                config.getBoolean(path + ".enabled",true),
                seconds,
                missing,
                unavailable,
                expiryMissing,
                formatted);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getRefreshIntervalSeconds() {
        return refreshIntervalSeconds;
    }

    public long getRefreshIntervalMillis() {
        return refreshIntervalSeconds * 1000L;
    }

    public String getMissingValue() {
        return missingValue;
    }

    public String getUnavailableValue() {
        return unavailableValue;
    }

    public String getExpiryMissingValue() {
        return expiryMissingValue;
    }

    public boolean isUseFormattedPlaceholder() {
        return useFormattedPlaceholder;
    }
}