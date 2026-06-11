package com.aatlas.teleport.storage.impl;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.PlayerProfile;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * SqliteStorage
 */
public class SqliteStorage extends AbstractSqlStorage {

    public SqliteStorage(AAtlasTeleport plugin) {
        super(plugin);
    }

    @Override
    protected void configureDataSource() {
        File dbFile = new File(plugin.getDataFolder(), "playerdata.db");
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        config.setPoolName("AAtlasTeleport-SQLite");
        config.setMaximumPoolSize(1);
        
        dataSource = new HikariDataSource(config);
    }

    @Override
    protected String getUpsertSql() {
        return "INSERT INTO AAtlasTeleport_player_data (uuid, auto_accept, tpa_enabled, tpahere_enabled) VALUES (?, ?, ?, ?) " +
               "ON CONFLICT(uuid) DO UPDATE SET auto_accept = excluded.auto_accept, tpa_enabled = excluded.tpa_enabled, tpahere_enabled = excluded.tpahere_enabled";
    }

    @Override
    protected void setUpsertParameters(PreparedStatement stmt, PlayerProfile profile) throws SQLException {
        stmt.setString(1, profile.getUuid().toString());
        stmt.setBoolean(2, profile.isAutoAccept());
        stmt.setBoolean(3, profile.isTpaEnabled());
        stmt.setBoolean(4, profile.isTpaHereEnabled());
    }
}
