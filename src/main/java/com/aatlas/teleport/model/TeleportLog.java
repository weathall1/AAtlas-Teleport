package com.aatlas.teleport.model;

import java.util.UUID;

/**
 * TeleportLog
 * 記錄一次傳送請求的詳細資訊
 */
public class TeleportLog {
    private final UUID sender;
    private final UUID receiver;
    private final String type; // TPA, TPAHERE
    private final String status; // ACCEPTED, DENIED, EXPIRED, SUCCESS, CANCELLED_MOVE, CANCELLED_DAMAGE
    private final long timestamp;

    public TeleportLog(UUID sender, UUID receiver, String type, String status) {
        this.sender = sender;
        this.receiver = receiver;
        this.type = type;
        this.status = status;
        this.timestamp = System.currentTimeMillis();
    }

    public UUID getSender() { return sender; }
    public UUID getReceiver() { return receiver; }
    public String getType() { return type; }
    public String getStatus() { return status; }
    public long getTimestamp() { return timestamp; }
}
