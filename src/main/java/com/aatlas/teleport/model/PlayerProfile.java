package com.aatlas.teleport.model;

import java.util.UUID;

/**
 * PlayerProfile
 * 儲存玩家的個人設定與狀態
 */
public class PlayerProfile {
    private final UUID uuid;
    private boolean autoAccept;
    private boolean tpaEnabled;
    private boolean tpaHereEnabled;

    public PlayerProfile(UUID uuid) {
        this.uuid = uuid;
        this.autoAccept = false;
        this.tpaEnabled = true;
        this.tpaHereEnabled = true;
    }

    public PlayerProfile(UUID uuid, boolean autoAccept, boolean tpaEnabled, boolean tpaHereEnabled) {
        this.uuid = uuid;
        this.autoAccept = autoAccept;
        this.tpaEnabled = tpaEnabled;
        this.tpaHereEnabled = tpaHereEnabled;
    }

    public UUID getUuid() {
        return uuid;
    }

    public boolean isAutoAccept() {
        return autoAccept;
    }

    public void setAutoAccept(boolean autoAccept) {
        this.autoAccept = autoAccept;
    }

    public boolean isTpaEnabled() {
        return tpaEnabled;
    }

    public void setTpaEnabled(boolean tpaEnabled) {
        this.tpaEnabled = tpaEnabled;
    }

    public boolean isTpaHereEnabled() {
        return tpaHereEnabled;
    }

    public void setTpaHereEnabled(boolean tpaHereEnabled) {
        this.tpaHereEnabled = tpaHereEnabled;
    }
}
