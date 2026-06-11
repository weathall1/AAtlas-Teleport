package com.aatlas.teleport.storage.impl;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.PlayerProfile;
import com.aatlas.teleport.model.TeleportLog;
import com.aatlas.teleport.storage.StorageProvider;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Bukkit;

import java.sql.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * AbstractSqlStorage
 */
public abstract class AbstractSqlStorage implements StorageProvider {
    protected final AAtlasTeleport plugin;
    protected HikariDataSource dataSource;

    public AbstractSqlStorage(AAtlasTeleport plugin) {
        this.plugin = plugin;
    }

    protected abstract void configureDataSource();

    @Override
    public void init() throws SQLException {
        configureDataSource();
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS AAtlasTeleport_player_data (" +
                            "uuid VARCHAR(36) PRIMARY KEY, " +
                            "auto_accept BOOLEAN DEFAULT FALSE, " +
                            "tpa_enabled BOOLEAN DEFAULT TRUE, " +
                            "tpahere_enabled BOOLEAN DEFAULT TRUE" +
                            ")")) {
                stmt.executeUpdate();
            }
            
            // 嘗試動態增加新欄位以兼容舊版數據庫
            try (PreparedStatement stmt = conn.prepareStatement("ALTER TABLE AAtlasTeleport_player_data ADD COLUMN tpa_enabled BOOLEAN DEFAULT TRUE")) {
                stmt.executeUpdate();
            } catch (SQLException ignored) {} // 如果欄位已存在會拋出異常，忽略即可

            try (PreparedStatement stmt = conn.prepareStatement("ALTER TABLE AAtlasTeleport_player_data ADD COLUMN tpahere_enabled BOOLEAN DEFAULT TRUE")) {
                stmt.executeUpdate();
            } catch (SQLException ignored) {} // 如果欄位已存在會拋出異常，忽略即可

            try (PreparedStatement stmt = conn.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS AAtlasTeleport_teleport_logs (" +
                            "id INTEGER PRIMARY KEY " + (this instanceof MySqlStorage ? "AUTO_INCREMENT" : "AUTOINCREMENT") + ", " +
                            "sender_uuid VARCHAR(36), " +
                            "receiver_uuid VARCHAR(36), " +
                            "request_type VARCHAR(10), " +
                            "status VARCHAR(20), " +
                            "timestamp BIGINT" +
                            ")")) {
                stmt.executeUpdate();
            }
        }
    }

    @Override
    public CompletableFuture<PlayerProfile> loadPlayerProfile(UUID uuid) {
        CompletableFuture<PlayerProfile> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                         "SELECT auto_accept, tpa_enabled, tpahere_enabled FROM AAtlasTeleport_player_data WHERE uuid = ?")) {
                stmt.setString(1, uuid.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        future.complete(new PlayerProfile(uuid, rs.getBoolean("auto_accept"), rs.getBoolean("tpa_enabled"), rs.getBoolean("tpahere_enabled")));
                    } else {
                        future.complete(new PlayerProfile(uuid));
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Could not load player data for " + uuid + ": " + e.getMessage());
                future.completeExceptionally(e);
            }
        });
        return future;
    }

    @Override
    public CompletableFuture<Void> savePlayerProfile(PlayerProfile profile) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = getUpsertSql();
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                setUpsertParameters(stmt, profile);
                stmt.executeUpdate();
                future.complete(null);
            } catch (SQLException e) {
                plugin.getLogger().severe("Could not save player data for " + profile.getUuid() + ": " + e.getMessage());
                future.completeExceptionally(e);
            }
        });
        return future;
    }

    protected abstract String getUpsertSql();
    protected abstract void setUpsertParameters(PreparedStatement stmt, PlayerProfile profile) throws SQLException;

    @Override
    public CompletableFuture<Void> logTeleport(TeleportLog log) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "INSERT INTO AAtlasTeleport_teleport_logs (sender_uuid, receiver_uuid, request_type, status, timestamp) VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, log.getSender().toString());
                stmt.setString(2, log.getReceiver().toString());
                stmt.setString(3, log.getType());
                stmt.setString(4, log.getStatus());
                stmt.setLong(5, log.getTimestamp());
                stmt.executeUpdate();
                future.complete(null);
            } catch (SQLException e) {
                plugin.getLogger().severe("Could not log teleport: " + e.getMessage());
                future.completeExceptionally(e);
            }
        });
        return future;
    }

    @Override
    public void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}
