package com.aatlas.teleport.storage.impl;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.PlayerProfile;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.ConfigurationSection;

import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * MySqlStorage
 */
public class MySqlStorage extends AbstractSqlStorage {

    public MySqlStorage(AAtlasTeleport plugin) {
        super(plugin);
    }

    @Override
    protected void configureDataSource() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("storage.mysql");
        if (section == null) {
            throw new IllegalArgumentException("MySQL configuration is missing in config.yml!");
        }

        HikariConfig config = new HikariConfig();
        String host = section.getString("host", "localhost");
        int port = section.getInt("port", 3306);
        String database = section.getString("database", "minecraft");
        String user = section.getString("username", "root");
        String password = section.getString("password", "");
        boolean useSSL = section.getBoolean("useSSL", false);

        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + useSSL);
        config.setUsername(user);
        config.setPassword(password);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setPoolName("AAtlasTeleport-MySQL");
        
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        dataSource = new HikariDataSource(config);
    }

    @Override
    protected String getUpsertSql() {
        return "INSERT INTO AAtlasTeleport_player_data (uuid, auto_accept, tpa_enabled, tpahere_enabled) VALUES (?, ?, ?, ?) " +
               "ON DUPLICATE KEY UPDATE auto_accept = VALUES(auto_accept), tpa_enabled = VALUES(tpa_enabled), tpahere_enabled = VALUES(tpahere_enabled)";
    }

    @Override
    protected void setUpsertParameters(PreparedStatement stmt, PlayerProfile profile) throws SQLException {
        stmt.setString(1, profile.getUuid().toString());
        stmt.setBoolean(2, profile.isAutoAccept());
        stmt.setBoolean(3, profile.isTpaEnabled());
        stmt.setBoolean(4, profile.isTpaHereEnabled());
    }
}
