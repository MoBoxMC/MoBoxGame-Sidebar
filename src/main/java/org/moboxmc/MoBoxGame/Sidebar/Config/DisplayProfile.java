package org.moboxmc.MoBoxGame.Sidebar.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 侧边栏标题与内容配置快照。
 *
 * 覆盖配置允许只写标题或只写内容，未填写字段沿用上一层配置。
 */
public final class DisplayProfile {
    private final String title;
    private final List<String> lines;

    private DisplayProfile(String title,List<String> lines) {
        this.title = title;
        this.lines = lines;
    }

    public static DisplayProfile global(Config config) {
        String title = config.getString("title","");
        List<String> lines = config.getStringList("lines");
        return new DisplayProfile(title,immutableCopy(lines));
    }

    public static DisplayProfile override(Config config) {
        String title = config.contains("title") ? config.getString("title","") : null;
        List<String> lines = null;
        if (config.contains("lines")) {
            lines = immutableCopy(config.getStringList("lines"));
        }
        return new DisplayProfile(title,lines);
    }

    public DisplayProfile resolve(DisplayProfile fallback) {
        if (fallback == null) {
            return this;
        }
        String resolvedTitle = title == null ? fallback.title : title;
        List<String> resolvedLines = lines == null ? fallback.lines : lines;
        return new DisplayProfile(resolvedTitle,resolvedLines);
    }

    public String getTitle() {
        return title;
    }

    public List<String> getLines() {
        return lines;
    }

    private static List<String> immutableCopy(List<String> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<String>(source));
    }
}