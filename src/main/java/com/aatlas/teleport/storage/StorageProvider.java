package com.aatlas.teleport.storage;

import com.aatlas.teleport.model.PlayerProfile;
import com.aatlas.teleport.model.TeleportLog;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * StorageProvider 介面
 * 定義資料儲存與讀取的行為
 */
public interface StorageProvider {
    /**
     * 初始化儲存空間（建立資料表、檔案等）
     */
    void init() throws Exception;

    /**
     * 讀取玩家資料
     */
    CompletableFuture<PlayerProfile> loadPlayerProfile(UUID uuid);

    /**
     * 儲存玩家資料
     */
    CompletableFuture<Void> savePlayerProfile(PlayerProfile profile);

    /**
     * 記錄傳送日誌
     */
    CompletableFuture<Void> logTeleport(TeleportLog log);

    /**
     * 關閉儲存連線
     */
    void close();
}
