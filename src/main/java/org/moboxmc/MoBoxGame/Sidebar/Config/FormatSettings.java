package org.moboxmc.MoBoxGame.Sidebar.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;

import java.text.DecimalFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * 侧边栏时间与数字格式快照。
 */
public final class FormatSettings {
    private final ZoneId zoneId;
    private final DateTimeFormatter timeFormatter;
    private final DateTimeFormatter dateFormatter;
    private final DateTimeFormatter vipExpiryFormatter;
    private final String pointsPattern;

    private FormatSettings(ZoneId zoneId,DateTimeFormatter timeFormatter,DateTimeFormatter dateFormatter,
                           DateTimeFormatter vipExpiryFormatter,String pointsPattern) {
        this.zoneId = zoneId;
        this.timeFormatter = timeFormatter;
        this.dateFormatter = dateFormatter;
        this.vipExpiryFormatter = vipExpiryFormatter;
        this.pointsPattern = pointsPattern;
    }

    public static FormatSettings load(Config config) {
        String zoneText = config.getString("format.time-zone","Asia/Shanghai");
        String timePattern = config.getString("format.time","HH:mm:ss");
        String datePattern = config.getString("format.date","yyyy-MM-dd");
        String vipExpiryPattern = config.getString("format.vip-expiry","yyyy-MM-dd HH:mm");
        String pointsPattern = config.getString("format.points","#,##0");
        try {
            ZoneId zoneId = ZoneId.of(zoneText);
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern(timePattern,Locale.ROOT);
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(datePattern,Locale.ROOT);
            DateTimeFormatter vipExpiryFormatter = DateTimeFormatter.ofPattern(vipExpiryPattern,Locale.ROOT);
            new DecimalFormat(pointsPattern);
            return new FormatSettings(zoneId,timeFormatter,dateFormatter,vipExpiryFormatter,pointsPattern);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("format 时间、时区或数字格式配置无效",e);
        }
    }

    public String formatTime() {
        return ZonedDateTime.now(zoneId).format(timeFormatter);
    }

    public String formatDate() {
        return ZonedDateTime.now(zoneId).format(dateFormatter);
    }

    public String formatVipExpiry(long expiresAt) {
        if (expiresAt <= 0L) {
            return "";
        }
        return Instant.ofEpochMilli(expiresAt).atZone(zoneId).format(vipExpiryFormatter);
    }

    public String formatPoints(long points) {
        return new DecimalFormat(pointsPattern).format(points);
    }

}