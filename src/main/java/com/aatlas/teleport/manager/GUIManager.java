package com.aatlas.teleport.manager;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.gui.TPAGUI;
import org.bukkit.entity.Player;

/**
 * GUIManager（Phase 3 最終修正版）
 * 負責真正開啟 TPAGUI
 */
public class GUIManager {
    private final AAtlasTeleport plugin;

    public GUIManager(AAtlasTeleport plugin) {
        this.plugin = plugin;
        plugin.getLogger().info("§a[GUIManager] Initialized successfully.");
    }

    /**
     * 開啟 TPA 請求確認 GUI
     */
    public void openTPAGUI(Player player) {
        var req = plugin.getRequestManager().getLatestRequest(player);
        if (req != null) {
            new TPAGUI(plugin).openConfirmGUI(player, req);
        } else {
            player.sendMessage(plugin.getLanguageManager().getMessage("tpaccept-no-request"));
        }
    }

    /**
     * 開啟特定請求的確認 GUI
     */
    public void openConfirmGUI(Player player, com.aatlas.teleport.model.TeleportRequest req) {
        new TPAGUI(plugin).openConfirmGUI(player, req);
    }

    /**
     * 開啟請求列表 GUI
     */
    public void openListGUI(Player player) {
        new com.aatlas.teleport.gui.TPAListGUI(plugin).open(player);
    }
}
