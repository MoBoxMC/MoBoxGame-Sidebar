package org.moboxmc.MoBoxGame.Sidebar.Util;

import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;

/**
 * 1.8 计分板文本工具。
 *
 * Team 前缀与后缀各自最多 16 个字符。这里按可见字符切分，
 * 并在后缀前补上分段时仍生效的颜色与格式代码，避免长行被吞或闪烁。
 */
public final class LegacyText {
    public static final int TEAM_PART_LENGTH = 16;

    private LegacyText() {
    }

    public static String normalize(String text) {
        return ColorCode.translate(text == null ? "" : text);
    }

    public static boolean isBlank(String text) {
        String stripped = ColorCode.strip(normalize(text));
        return stripped == null || stripped.trim().isEmpty();
    }

    public static int visibleLength(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current == '\u00A7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            count++;
        }
        return count;
    }

    public static String trimVisible(String text,int maxVisible) {
        if (text == null || text.isEmpty() || maxVisible <= 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder(text.length());
        int visible = 0;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current == '\u00A7' && i + 1 < text.length()) {
                if (visible <= maxVisible) {
                    builder.append(current);
                    builder.append(text.charAt(++i));
                } else {
                    i++;
                }
                continue;
            }
            if (visible >= maxVisible) {
                break;
            }
            builder.append(current);
            visible++;
        }
        return builder.toString();
    }

    public static TeamText splitForTeam(String text,int maxVisible) {
        String normalized = normalize(text);
        int limit = Math.max(1,Math.min(32,maxVisible));
        int totalVisible = Math.min(limit,visibleLength(normalized));
        for (int width = totalVisible; width >= 0; width--) {
            String candidate = trimVisible(normalized,width);
            TeamText split = trySplit(candidate,width);
            if (split != null) {
                return split;
            }
        }
        return new TeamText("","");
    }

    private static TeamText trySplit(String text,int totalVisible) {
        TeamText best = null;
        int bestDifference = Integer.MAX_VALUE;
        for (int visible = 0; visible <= totalVisible; visible++) {
            int rawIndex = rawIndexAtVisible(text,visible);
            String prefix = text.substring(0,rawIndex);
            String suffix = activeStyleAt(prefix) + text.substring(rawIndex);
            if (prefix.length() > TEAM_PART_LENGTH || suffix.length() > TEAM_PART_LENGTH) {
                continue;
            }
            int prefixVisible = visibleLength(prefix);
            int suffixVisible = visibleLength(suffix);
            int difference = Math.abs(prefixVisible - suffixVisible);
            if (difference < bestDifference) {
                best = new TeamText(prefix,suffix);
                bestDifference = difference;
            }
        }
        return best;
    }

    private static int rawIndexAtVisible(String text,int targetVisible) {
        if (targetVisible <= 0) {
            return 0;
        }
        int visible = 0;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current == '\u00A7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            visible++;
            if (visible >= targetVisible) {
                return i + 1;
            }
        }
        return text.length();
    }

    private static String activeStyleAt(String text) {
        String color = "";
        StringBuilder formats = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current != '\u00A7' || i + 1 >= text.length()) {
                continue;
            }
            char code = Character.toUpperCase(text.charAt(i + 1));
            if (code == 'X' && i + 13 < text.length()) {
                color = text.substring(i,i + 14);
                formats.setLength(0);
                i += 13;
                continue;
            }
            if (isHexColor(code)) {
                color = text.substring(i,i + 2);
                formats.setLength(0);
                i++;
                continue;
            }
            if (code == 'R') {
                color = text.substring(i,i + 2);
                formats.setLength(0);
                i++;
                continue;
            }
            if (code >= 'K' && code <= 'O') {
                String format = text.substring(i,i + 2);
                if (formats.indexOf(format) < 0) {
                    formats.append(format);
                }
                i++;
            }
        }
        return color + formats.toString();
    }

    private static boolean isHexColor(char code) {
        return (code >= '0' && code <= '9')
                || (code >= 'A' && code <= 'F');
    }

    /**
     * Team 前缀与后缀结果。
     */
    public static final class TeamText {
        private final String prefix;
        private final String suffix;

        private TeamText(String prefix,String suffix) {
            this.prefix = prefix;
            this.suffix = suffix;
        }

        public String getPrefix() {
            return prefix;
        }

        public String getSuffix() {
            return suffix;
        }
    }
}