package org.moboxmc.MoBoxGame.Sidebar.Service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.moboxmc.MoBoxGame.Sidebar.Util.LegacyText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单个玩家使用的独立侧边栏。
 *
 * 计分板、目标与 Team 只在创建时注册一次，后续刷新只更新文本，
 * 避免整板重建造成闪烁。
 */
public final class SidebarBoard {
    private static final int MAX_LINES = 15;

    private final Player player;
    private final Scoreboard scoreboard;
    private final Scoreboard previousScoreboard;
    private final Objective objective;
    private final Map<Integer,LineSlot> slots;
    private String currentTitle;

    public SidebarBoard(Player player) {
        if (player == null) {
            throw new IllegalArgumentException("玩家不能为空");
        }
        if (Bukkit.getScoreboardManager() == null) {
            throw new IllegalStateException("计分板管理器尚未初始化");
        }
        this.player = player;
        this.previousScoreboard = player.getScoreboard();
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.slots = new LinkedHashMap<Integer,LineSlot>();
        this.currentTitle = "";
        String objectiveName = "mbs" + player.getUniqueId().toString().replace("-","").substring(0,10);
        this.objective = scoreboard.registerNewObjective(objectiveName,"dummy");
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(scoreboard);
    }

    public void apply(String title,List<String> lines,int maxTitleLength,int maxLineLength,
                      String blankLine) {
        String normalizedTitle = LegacyText.trimVisible(LegacyText.normalize(title),maxTitleLength);
        if (LegacyText.isBlank(normalizedTitle)) {
            normalizedTitle = LegacyText.trimVisible(LegacyText.normalize(blankLine),maxTitleLength);
        }
        if (normalizedTitle.isEmpty()) {
            normalizedTitle = "\u00A7r";
        }
        if (!normalizedTitle.equals(currentTitle)) {
            objective.setDisplayName(normalizedTitle);
            currentTitle = normalizedTitle;
        }

        int desiredLines = Math.min(MAX_LINES,lines == null ? 0 : lines.size());
        for (int i = 0; i < desiredLines; i++) {
            String text = lines.get(i);
            if (LegacyText.isBlank(text)) {
                text = blankLine;
            }
            LegacyText.TeamText teamText = LegacyText.splitForTeam(text,maxLineLength);
            applyLine(i,teamText,desiredLines - i);
        }
        removeExtraLines(desiredLines);
    }

    private void applyLine(int index,LegacyText.TeamText text,int scoreValue) {
        LineSlot slot = slots.get(index);
        if (slot == null) {
            String teamName = "mbsl" + index;
            String entry = "\u00A7" + Integer.toHexString(index) + "\u00A7r";
            Team team = scoreboard.registerNewTeam(teamName);
            team.addEntry(entry);
            Score score = objective.getScore(entry);
            score.setScore(scoreValue);
            slot = new LineSlot(team,entry,score,scoreValue);
            slots.put(index,slot);
        } else {
            if (slot.scoreValue != scoreValue) {
                slot.score.setScore(scoreValue);
                slot.scoreValue = scoreValue;
            }
        }
        if (!slot.team.getPrefix().equals(text.getPrefix())) {
            slot.team.setPrefix(text.getPrefix());
        }
        if (!slot.team.getSuffix().equals(text.getSuffix())) {
            slot.team.setSuffix(text.getSuffix());
        }
    }

    private void removeExtraLines(int desiredLines) {
        List<Integer> remove = new ArrayList<Integer>();
        for (Integer index : slots.keySet()) {
            if (index.intValue() >= desiredLines) {
                remove.add(index);
            }
        }
        for (Integer index : remove) {
            LineSlot slot = slots.remove(index);
            if (slot == null) {
                continue;
            }
            scoreboard.resetScores(slot.entry);
            slot.team.unregister();
        }
    }

    public void close(boolean restorePrevious) {
        try {
            scoreboard.clearSlot(DisplaySlot.SIDEBAR);
        } catch (RuntimeException ignored) {
            //计分板已失效时继续清理本地对象
        }
        for (LineSlot slot : slots.values()) {
            try {
                scoreboard.resetScores(slot.entry);
                slot.team.unregister();
            } catch (RuntimeException ignored) {
                //单个条目清理失败不影响其他条目
            }
        }
        slots.clear();
        try {
            objective.unregister();
        } catch (RuntimeException ignored) {
            //目标可能已被其他插件移除
        }
        if (restorePrevious && previousScoreboard != null && player.getScoreboard() == scoreboard) {
            player.setScoreboard(previousScoreboard);
        }
    }

    public Scoreboard getScoreboard() {
        return scoreboard;
    }

    public Scoreboard getPreviousScoreboard() {
        return previousScoreboard;
    }

    public boolean isCurrentScoreboard() {
        return player.getScoreboard() == scoreboard;
    }

    private static final class LineSlot {
        private final Team team;
        private final String entry;
        private final Score score;
        private int scoreValue;

        private LineSlot(Team team,String entry,Score score,int scoreValue) {
            this.team = team;
            this.entry = entry;
            this.score = score;
            this.scoreValue = scoreValue;
        }
    }
}