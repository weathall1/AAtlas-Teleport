package com.aatlas.teleport.manager;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.PlayerProfile;
import com.aatlas.teleport.model.TeleportLog;
import com.aatlas.teleport.storage.StorageProvider;
import com.aatlas.teleport.storage.impl.MySqlStorage;
import com.aatlas.teleport.storage.impl.SqliteStorage;
import com.aatlas.teleport.storage.impl.YamlStorage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * PlayerDataManager
 */
public class PlayerDataManager {
    private final AAtlasTeleport plugin;
    private StorageProvider storage;
    private final Map<UUID, PlayerProfile> profileCache = new ConcurrentHashMap<>();
    private final List<CompletableFuture<?>> pendingTasks = new ArrayList<>();
    private final Queue<TeleportLog> logQueue = new ConcurrentLinkedQueue<>();

    public PlayerDataManager(AAtlasTeleport plugin) {
        this.plugin = plugin;
        initStorage();
        startBatchLogTask();
    }

    private void startBatchLogTask() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            if (logQueue.isEmpty()) return;
            
            int count = logQueue.size();
            plugin.getLogger().info("Processing batch log (" + count + " entries)...");
            while (!logQueue.isEmpty()) {
                TeleportLog log = logQueue.poll();
                if (log != null && storage != null) {
                    trackTask(storage.logTeleport(log));
                }
            }
        }, 600L, 600L);
    }

    private void initStorage() {
        String type = plugin.getConfig().getString("storage.type", "YAML").toUpperCase();
        switch (type) {
            case "MYSQL" -> storage = new MySqlStorage(plugin);
            case "SQLITE" -> storage = new SqliteStorage(plugin);
            default -> storage = new YamlStorage(plugin);
        }

        try {
            storage.init();
            plugin.getLogger().info("Successfully initialized storage: " + type);
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to initialize storage: " + e.getMessage());
            if (!(storage instanceof YamlStorage)) {
                plugin.getLogger().warning("Falling back to YAML storage.");
                storage = new YamlStorage(plugin);
                try { storage.init(); } catch (Exception ignored) {}
            }
        }
    }

    public void loadPlayer(Player player) {
        CompletableFuture<PlayerProfile> future = storage.loadPlayerProfile(player.getUniqueId());
        trackTask(future);
        future.thenAccept(profile -> profileCache.put(player.getUniqueId(), profile));
    }

    public void unloadPlayer(Player player) {
        PlayerProfile profile = profileCache.remove(player.getUniqueId());
        if (profile != null) {
            trackTask(storage.savePlayerProfile(profile));
        }
    }

    public boolean isAutoAccept(Player player) {
        PlayerProfile profile = profileCache.get(player.getUniqueId());
        return profile != null && profile.isAutoAccept();
    }

    public void setAutoAccept(Player player, boolean enabled) {
        PlayerProfile profile = getOrCreateProfile(player.getUniqueId());
        profile.setAutoAccept(enabled);
        trackTask(storage.savePlayerProfile(profile));
    }

    public boolean isTpaEnabled(Player player) {
        PlayerProfile profile = profileCache.get(player.getUniqueId());
        return profile == null || profile.isTpaEnabled();
    }

    public void setTpaEnabled(Player player, boolean enabled) {
        PlayerProfile profile = getOrCreateProfile(player.getUniqueId());
        profile.setTpaEnabled(enabled);
        trackTask(storage.savePlayerProfile(profile));
    }

    public boolean isTpaHereEnabled(Player player) {
        PlayerProfile profile = profileCache.get(player.getUniqueId());
        return profile == null || profile.isTpaHereEnabled();
    }

    public void setTpaHereEnabled(Player player, boolean enabled) {
        PlayerProfile profile = getOrCreateProfile(player.getUniqueId());
        profile.setTpaHereEnabled(enabled);
        trackTask(storage.savePlayerProfile(profile));
    }

    private PlayerProfile getOrCreateProfile(UUID uuid) {
        return profileCache.computeIfAbsent(uuid, PlayerProfile::new);
    }

    public void logTeleport(TeleportLog log) {
        logQueue.add(log);
    }

    private synchronized void trackTask(CompletableFuture<?> future) {
        pendingTasks.add(future);
        future.whenComplete((res, ex) -> {
            synchronized (this) {
                pendingTasks.remove(future);
            }
        });
    }

    public void close() {
        if (storage != null) {
            // Process remaining logs
            while (!logQueue.isEmpty()) {
                TeleportLog log = logQueue.poll();
                if (log != null) storage.logTeleport(log);
            }
            
            // Save all cached data
            profileCache.values().forEach(p -> trackTask(storage.savePlayerProfile(p)));
            
            // Wait for pending tasks (max 5 seconds)
            if (!pendingTasks.isEmpty()) {
                plugin.getLogger().info("Waiting for " + pendingTasks.size() + " storage tasks to complete...");
                try {
                    CompletableFuture.allOf(pendingTasks.toArray(new CompletableFuture[0]))
                            .get(5, TimeUnit.SECONDS);
                } catch (Exception e) {
                    plugin.getLogger().warning("Some storage tasks did not complete in time.");
                }
            }
            storage.close();
        }
    }

    public void reload() {
        close();
        profileCache.clear();
        initStorage();
    }
}
