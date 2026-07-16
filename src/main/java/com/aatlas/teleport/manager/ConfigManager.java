package com.aatlas.teleport.manager;

import com.aatlas.teleport.AAtlasTeleport;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;

import java.util.HashMap;
import java.util.Map;

/**
 * ConfigManager - 負責讀取 config.yml 並動態註冊權限
 */
public class ConfigManager {
    private final AAtlasTeleport plugin;
    private FileConfiguration config;
    private boolean tpaModuleEnabled;
    private boolean rtpModuleEnabled;

    // TPA settings
    private int teleportDelay;
    private boolean cancelOnMove;
    private double moveThreshold;
    private boolean cancelOnDamage;
    private int requestExpire;
    private boolean allowCrossWorld;
    private String particleRequest, particleAccept, particleTeleport;
    private String soundRequest, soundAccept, soundTeleport, soundCountdown, soundCancel;
    private final Map<String, Integer> cooldownMap = new HashMap<>();

    // RTP settings
    private int rtpTeleportDelay;
    private boolean rtpCancelOnMove;
    private double rtpMoveThreshold;
    private boolean rtpCancelOnDamage;
    private int rtpMinRangeOverworld;
    private int rtpMaxRangeOverworld;
    private int rtpMinRangeNether;
    private int rtpMaxRangeNether;
    private int rtpMinRangeEnd;
    private int rtpMaxRangeEnd;
    private boolean rtpUseGlobalCooldown;
    private final Map<String, Integer> rtpCooldownMap = new HashMap<>();
    private String rtpParticleTeleport;
    private String rtpSoundTeleport, rtpSoundCountdown, rtpSoundCancel;

    private boolean bStatsEnabled;
    private boolean debug;

    public ConfigManager(AAtlasTeleport plugin) {
        this.plugin = plugin;
        reloadConfig();
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        // Module settings
        this.tpaModuleEnabled = config.getBoolean("modules.tpa", true);
        this.rtpModuleEnabled = config.getBoolean("modules.rtp", true);

        // TPA settings
        this.teleportDelay = config.getInt("tpa.teleport-delay", 5);
        this.cancelOnMove = config.getBoolean("tpa.teleport-cancel-on-move", true);
        this.moveThreshold = config.getDouble("tpa.teleport-move-threshold", 0.5);
        this.cancelOnDamage = config.getBoolean("tpa.teleport-cancel-on-damage", true);
        this.requestExpire = config.getInt("tpa.request-expire", 30);
        this.allowCrossWorld = config.getBoolean("tpa.allow-cross-world", true);

        this.particleRequest = config.getString("tpa.particle-request", "VILLAGER_HAPPY");
        this.particleAccept = config.getString("tpa.particle-accept", "GLOW");
        this.particleTeleport = config.getString("tpa.particle-teleport", "REVERSE_PORTAL");

        this.soundRequest = config.getString("tpa.sound-request", "BLOCK_AMETHYST_BLOCK_CHIME:1.0:1.0");
        this.soundAccept = config.getString("tpa.sound-accept", "ENTITY_EXPERIENCE_ORB_PICKUP:1.0:1.2");
        this.soundTeleport = config.getString("tpa.sound-teleport", "ENTITY_ENDERMAN_TELEPORT:1.0:1.0");
        this.soundCountdown = config.getString("tpa.sound-countdown", "BLOCK_NOTE_BLOCK_BIT:0.8:1.5");
        this.soundCancel = config.getString("tpa.sound-cancel", "BLOCK_NOTE_BLOCK_BASS:1.0:0.6");

        // RTP settings
        this.rtpTeleportDelay = config.getInt("rtp.teleport-delay", 5);
        this.rtpCancelOnMove = config.getBoolean("rtp.teleport-cancel-on-move", true);
        this.rtpMoveThreshold = config.getDouble("rtp.teleport-move-threshold", 0.5);
        this.rtpCancelOnDamage = config.getBoolean("rtp.teleport-cancel-on-damage", true);
        this.rtpMinRangeOverworld = config.getInt("rtp.ranges.overworld.min", 1000);
        this.rtpMaxRangeOverworld = config.getInt("rtp.ranges.overworld.max", 5000);
        this.rtpMinRangeNether = config.getInt("rtp.ranges.nether.min", 100);
        this.rtpMaxRangeNether = config.getInt("rtp.ranges.nether.max", 1000);
        this.rtpMinRangeEnd = config.getInt("rtp.ranges.the_end.min", 800);
        this.rtpMaxRangeEnd = config.getInt("rtp.ranges.the_end.max", 2000);
        this.rtpUseGlobalCooldown = config.getBoolean("rtp.use-global-cooldown", false);
        this.rtpParticleTeleport = config.getString("rtp.particle-teleport", "PORTAL");
        this.rtpSoundTeleport = config.getString("rtp.sound-teleport", "ENTITY_PLAYER_TELEPORT:1.0:1.0");
        this.rtpSoundCountdown = config.getString("rtp.sound-countdown", "BLOCK_NOTE_BLOCK_PLING:0.8:1.5");
        this.rtpSoundCancel = config.getString("rtp.sound-cancel", "BLOCK_NOTE_BLOCK_DIDGERIDOO:1.0:0.6");

        this.bStatsEnabled = config.getBoolean("bstats", true);
        this.debug = config.getBoolean("debug", false);

        // 解析並動態註冊 TPA 冷卻權限
        cooldownMap.clear();
        ConfigurationSection tpaSection = config.getConfigurationSection("tpa.cooldowns");
        if (tpaSection != null) {
            for (String perm : tpaSection.getKeys(false)) {
                cooldownMap.put(perm, tpaSection.getInt(perm));
                registerPermission("aatlasteleport.cooldown.", perm);
            }
        }

        // 解析並動態註冊 RTP 冷卻權限
        rtpCooldownMap.clear();
        ConfigurationSection rtpSection = config.getConfigurationSection("rtp.cooldowns");
        if (rtpSection != null) {
            for (String perm : rtpSection.getKeys(false)) {
                rtpCooldownMap.put(perm, rtpSection.getInt(perm));
                registerPermission("aatlasteleport.cooldown.rtp.", perm);
            }
        }

        plugin.getLogger().info("§a[ConfigManager] Config reloaded and dynamic permissions registered.");
    }

    private void registerPermission(String prefix, String permName) {
        if (permName.equalsIgnoreCase("default")) return;
        
        String fullPerm = prefix + permName;
        // 如果伺服器中尚未註冊此權限，則動態註冊
        if (Bukkit.getPluginManager().getPermission(fullPerm) == null) {
            try {
                Permission perm = new Permission(fullPerm, "Dynamic cooldown permission", PermissionDefault.FALSE);
                Bukkit.getPluginManager().addPermission(perm);
            } catch (Exception ignored) {}
        }
    }

    public boolean isTpaModuleEnabled() { return tpaModuleEnabled; }
    public boolean isRtpModuleEnabled() { return rtpModuleEnabled; }

    public int getTeleportDelay() { return teleportDelay; }
    public boolean isCancelOnMove() { return cancelOnMove; }
    public double getMoveThreshold() { return moveThreshold; }
    public boolean isCancelOnDamage() { return cancelOnDamage; }
    public int getRequestExpire() { return requestExpire; }
    public boolean isCrossWorldAllowed() { return allowCrossWorld; }
    public String getParticleRequest() { return particleRequest; }
    public String getParticleAccept() { return particleAccept; }
    public String getParticleTeleport() { return particleTeleport; }
    public String getSoundRequest() { return soundRequest; }
    public String getSoundAccept() { return soundAccept; }
    public String getSoundTeleport() { return soundTeleport; }
    public String getSoundCountdown() { return soundCountdown; }
    public String getSoundCancel() { return soundCancel; }

    public Map<String, Integer> getCooldownMap() { return cooldownMap; }

    // RTP Getters
    public int getRtpTeleportDelay() { return rtpTeleportDelay; }
    public boolean isRtpCancelOnMove() { return rtpCancelOnMove; }
    public double getRtpMoveThreshold() { return rtpMoveThreshold; }
    public boolean isRtpCancelOnDamage() { return rtpCancelOnDamage; }
    public int getRtpMinRange(org.bukkit.World.Environment env) {
        switch (env) {
            case NETHER -> { return rtpMinRangeNether; }
            case THE_END -> { return rtpMinRangeEnd; }
            default -> { return rtpMinRangeOverworld; }
        }
    }
    public int getRtpMaxRange(org.bukkit.World.Environment env) {
        switch (env) {
            case NETHER -> { return rtpMaxRangeNether; }
            case THE_END -> { return rtpMaxRangeEnd; }
            default -> { return rtpMaxRangeOverworld; }
        }
    }
    public boolean isRtpUseGlobalCooldown() { return rtpUseGlobalCooldown; }
    public Map<String, Integer> getRtpCooldownMap() { return rtpCooldownMap; }
    public String getRtpParticleTeleport() { return rtpParticleTeleport; }
    public String getRtpSoundTeleport() { return rtpSoundTeleport; }
    public String getRtpSoundCountdown() { return rtpSoundCountdown; }
    public String getRtpSoundCancel() { return rtpSoundCancel; }

    public boolean isBStatsEnabled() { return bStatsEnabled; }
    public boolean isDebug() { return debug; }
    public String getDefaultLanguage() {
        return config.getString("default-language", "en_US");
    }
    public int getCooldownSeconds(String permission) {
        return cooldownMap.getOrDefault(permission, cooldownMap.getOrDefault("default", 75));
    }
    public int getRtpCooldownSeconds(String permission) {
        return rtpCooldownMap.getOrDefault(permission, rtpCooldownMap.getOrDefault("default", 120));
    }
}
