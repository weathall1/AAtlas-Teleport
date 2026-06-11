package com.aatlas.teleport;

import com.aatlas.teleport.command.TPACommand;
import com.aatlas.teleport.listener.InventoryListener;
import com.aatlas.teleport.listener.TPAListener;
import com.aatlas.teleport.manager.*;
import com.aatlas.teleport.util.CooldownUtil;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * AAtlasTeleport 主類別（Phase 5 穩定版）
 */
public class AAtlasTeleport extends JavaPlugin {

    private static AAtlasTeleport instance;

    private ConfigManager configManager;
    private LanguageManager languageManager;
    private PlayerDataManager playerDataManager;
    private RequestManager requestManager;
    private TeleportManager teleportManager;
    private GUIManager guiManager;
    private CooldownUtil cooldownUtil;
    private RTPManager rtpManager;

    @Override
    public void onEnable() {
        try {
            instance = this;
            saveDefaultConfig();
            saveResource("lang/en_US.yml", false);

            this.configManager = new ConfigManager(this);
            this.languageManager = new LanguageManager(this);
            this.playerDataManager = new PlayerDataManager(this);
            this.cooldownUtil = new CooldownUtil(this);
            this.requestManager = new RequestManager(this);
            this.teleportManager = new TeleportManager(this);
            this.guiManager = new GUIManager(this);
            this.rtpManager = new RTPManager(this);

            // Register main command
            com.aatlas.teleport.command.AAtlasTeleportCommand mainCmd = new com.aatlas.teleport.command.AAtlasTeleportCommand(this);
            getCommand("aatlasteleport").setExecutor(mainCmd);
            getCommand("aatlasteleport").setTabCompleter(mainCmd);

            // Register TPA commands if enabled
            if (configManager.isTpaModuleEnabled()) {
                TPACommand command = new TPACommand(this);
                getCommand("tpa").setExecutor(command);
                getCommand("tpahere").setExecutor(command);
                getCommand("tpaccept").setExecutor(command);
                getCommand("tpadeny").setExecutor(command);
                getCommand("tpauto").setExecutor(command);
                getCommand("tpatoggle").setExecutor(command);
                getCommand("tpalist").setExecutor(command);

                getCommand("tpa").setTabCompleter(command);
                getCommand("tpahere").setTabCompleter(command);
                getCommand("tpaccept").setTabCompleter(command);
                getCommand("tpadeny").setTabCompleter(command);
                getCommand("tpatoggle").setTabCompleter(command);
            } else {
                unregisterCommand("tpa");
                unregisterCommand("tpahere");
                unregisterCommand("tpaccept");
                unregisterCommand("tpadeny");
                unregisterCommand("tpauto");
                unregisterCommand("tpatoggle");
                unregisterCommand("tpalist");
            }

            // Register RTP commands if enabled
            if (configManager.isRtpModuleEnabled()) {
                com.aatlas.teleport.command.RTPCommand rtpCmd = new com.aatlas.teleport.command.RTPCommand(this);
                getCommand("rtp").setExecutor(rtpCmd);
                getCommand("rtp").setTabCompleter(rtpCmd);
            } else {
                unregisterCommand("rtp");
            }

            getServer().getPluginManager().registerEvents(new TPAListener(this), this);
            getServer().getPluginManager().registerEvents(new InventoryListener(this), this);

            // Periodically clean up expired cooldowns to prevent memory leaks (every 5 minutes / 6000 ticks)
            getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
                if (cooldownUtil != null) {
                    cooldownUtil.cleanup();
                }
            }, 6000L, 6000L);

            // Phase 5: Ensure online players are loaded (for reloads)
            getServer().getOnlinePlayers().forEach(playerDataManager::loadPlayer);

            if (getConfigManager().isBStatsEnabled()) {
                new Metrics(this, 30943);
            }

            getLogger().info("§a✦ AAtlasTeleport 完全啟用｜Phase 5 儲存層與 RTP 模組已就緒！");
        } catch (Throwable t) {
            getLogger().severe("§cCRITICAL ERROR during onEnable: " + t.getMessage());
            t.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private void unregisterCommand(String commandName) {
        try {
            java.lang.reflect.Field commandMapField = getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            org.bukkit.command.SimpleCommandMap commandMap = (org.bukkit.command.SimpleCommandMap) commandMapField.get(getServer());
            
            java.lang.reflect.Field knownCommandsField = org.bukkit.command.SimpleCommandMap.class.getDeclaredField("knownCommands");
            knownCommandsField.setAccessible(true);
            java.util.Map<String, org.bukkit.command.Command> knownCommands = (java.util.Map<String, org.bukkit.command.Command>) knownCommandsField.get(commandMap);
            
            org.bukkit.command.Command cmd = knownCommands.remove(commandName);
            if (cmd != null) {
                cmd.unregister(commandMap);
            }
            knownCommands.remove(getName().toLowerCase() + ":" + commandName);
        } catch (Exception e) {
            getLogger().warning("Failed to unregister command /" + commandName + ": " + e.getMessage());
        }
    }

    @Override
    public void onDisable() {
        if (playerDataManager != null) {
            playerDataManager.close();
        }
        getLogger().info("§cAAtlasTeleport has been disabled.");
    }

    public static AAtlasTeleport getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public LanguageManager getLanguageManager() { return languageManager; }
    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public RequestManager getRequestManager() { return requestManager; }
    public TeleportManager getTeleportManager() { return teleportManager; }
    public GUIManager getGuiManager() { return guiManager; }
    public CooldownUtil getCooldownUtil() { return cooldownUtil; }
    public RTPManager getRtpManager() { return rtpManager; }
}
