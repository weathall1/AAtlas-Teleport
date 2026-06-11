package com.aatlas.teleport.model;

import org.bukkit.entity.Player;
import java.time.Instant;
import java.util.UUID;

/**
 * TPA 請求 Model（Phase 2）
 * 負責儲存單筆傳送請求的所有資訊
 */
public class TeleportRequest {
    public enum Type { TPA, TPAHERE }

    private final UUID requesterUUID;
    private final UUID targetUUID;
    private final String requesterName;
    private final String targetName;
    private final boolean isTpHere;        // true = /tpahere
    private final Type type;               // Phase 5: 儲存請求類型
    private final Instant expireTime;
    private final Instant createTime;

    public TeleportRequest(Player requester, Player target, boolean isTpHere, int expireSeconds) {
        this.requesterUUID = requester.getUniqueId();
        this.targetUUID = target.getUniqueId();
        this.requesterName = requester.getName();
        this.targetName = target.getName();
        this.isTpHere = isTpHere;
        this.type = isTpHere ? Type.TPAHERE : Type.TPA;
        this.createTime = Instant.now();
        this.expireTime = createTime.plusSeconds(expireSeconds);
    }

    public UUID getRequesterUUID() { return requesterUUID; }
    public UUID getTargetUUID() { return targetUUID; }
    public String getRequesterName() { return requesterName; }
    public String getTargetName() { return targetName; }
    public boolean isTpHere() { return isTpHere; }
    public Type getType() { return type; }
    public boolean isExpired() { return Instant.now().isAfter(expireTime); }
    public long getRemainingSeconds() { return Math.max(0, expireTime.getEpochSecond() - Instant.now().getEpochSecond()); }
}
