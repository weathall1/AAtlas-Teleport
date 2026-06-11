package com.aatlas.teleport.storage.impl;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.PlayerProfile;
import com.aatlas.teleport.model.TeleportLog;
import com.aatlas.teleport.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * YamlStorage 實作 (執行緒安全 & 延遲儲存優化版)
 */
public class YamlStorage implements StorageProvider {
    private final AAtlasTeleport plugin;
    private final File dataFile;
    private final File logFile;
    private FileConfiguration data;
    private FileConfiguration logs;

    private volatile boolean dataDirty = false;
    private volatile boolean logsDirty = false;
    private org.bukkit.scheduler.BukkitTask saveTask;

    public YamlStorage(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        this.logFile = new File(plugin.getDataFolder(), "logs.yml");
    }

    @Override
    public void init() {
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create playerdata.yml: " + e.getMessage());
            }
        }
        data = YamlConfiguration.loadConfiguration(dataFile);

        if (!logFile.exists()) {
            try {
                logFile.createNewFile();
            } catch (IOException ignored) {}
        }
        logs = YamlConfiguration.loadConfiguration(logFile);

        // 每 2 分鐘 (2400 ticks) 非同步檢查並保存一次髒資料到硬碟，減少 I/O 負擔
        saveTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::savePendingData, 2400L, 2400L);
    }

    @Override
    public CompletableFuture<PlayerProfile> loadPlayerProfile(UUID uuid) {
        CompletableFuture<PlayerProfile> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (data) {
                boolean autoAccept = data.getBoolean("autoaccept." + uuid.toString(), false);
                boolean tpaEnabled = data.getBoolean("tpaenabled." + uuid.toString(), true);
                boolean tpaHereEnabled = data.getBoolean("tpahereenabled." + uuid.toString(), true);
                future.complete(new PlayerProfile(uuid, autoAccept, tpaEnabled, tpaHereEnabled));
            }
        });
        return future;
    }

    @Override
    public CompletableFuture<Void> savePlayerProfile(PlayerProfile profile) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (data) {
                data.set("autoaccept." + profile.getUuid().toString(), profile.isAutoAccept());
                data.set("tpaenabled." + profile.getUuid().toString(), profile.isTpaEnabled());
                data.set("tpahereenabled." + profile.getUuid().toString(), profile.isTpaHereEnabled());
                dataDirty = true;
                future.complete(null);
            }
        });
        return future;
    }

    @Override
    public CompletableFuture<Void> logTeleport(TeleportLog log) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (logs) {
                String id = String.valueOf(System.currentTimeMillis()) + "_" + log.getSender().toString().substring(0, 8);
                String path = "logs." + id;
                logs.set(path + ".sender", log.getSender().toString());
                logs.set(path + ".receiver", log.getReceiver().toString());
                logs.set(path + ".type", log.getType());
                logs.set(path + ".status", log.getStatus());
                logs.set(path + ".timestamp", log.getTimestamp());
                logsDirty = true;
                future.complete(null);
            }
        });
        return future;
    }

    private void savePendingData() {
        if (dataDirty) {
            synchronized (data) {
                if (dataDirty) {
                    try {
                        data.save(dataFile);
                        dataDirty = false;
                    } catch (IOException e) {
                        plugin.getLogger().severe("Could not save playerdata.yml: " + e.getMessage());
                    }
                }
            }
        }
        if (logsDirty) {
            synchronized (logs) {
                if (logsDirty) {
                    try {
                        logs.save(logFile);
                        logsDirty = false;
                    } catch (IOException e) {
                        plugin.getLogger().severe("Could not save logs.yml: " + e.getMessage());
                    }
                }
            }
        }
    }

    @Override
    public void close() {
        if (saveTask != null) {
            saveTask.cancel();
        }
        // 伺服器關閉時，強制把剩餘髒數據存入磁碟中
        savePendingData();
    }
}
