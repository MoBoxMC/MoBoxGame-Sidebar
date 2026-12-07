package org.moboxmc.MoBoxGame.Sidebar.Model;

import org.moboxmc.MoBoxGame.Sidebar.Service.SidebarBoard;

import java.util.UUID;

/**
 * 在线玩家的侧边栏状态。
 */
public final class PlayerSidebarState {
    private final UUID playerId;
    private SidebarBoard board;
    private boolean enabled;

    public PlayerSidebarState(UUID playerId,boolean enabled) {
        this.playerId = playerId;
        this.enabled = enabled;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public SidebarBoard getBoard() {
        return board;
    }

    public void setBoard(SidebarBoard board) {
        this.board = board;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}