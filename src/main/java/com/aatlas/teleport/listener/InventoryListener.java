package com.aatlas.teleport.listener;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.RequestManager;
import com.aatlas.teleport.manager.TeleportManager;
import com.aatlas.teleport.model.TeleportRequest;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.aatlas.teleport.gui.TPAGUI;
import com.aatlas.teleport.gui.TPAListGUI;
import com.aatlas.teleport.gui.RTPGUI;
import org.bukkit.inventory.InventoryHolder;

/**
 * InventoryListener（多重請求優化版）
 * 處理 TPAListGUI 與 TPAGUI 的點擊邏輯
 */
public class InventoryListener implements Listener {

    private final AAtlasTeleport plugin;
    private final RequestManager requestManager;
    private final TeleportManager teleportManager;

    public InventoryListener(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.requestManager = plugin.getRequestManager();
        this.teleportManager = plugin.getTeleportManager();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;

        InventoryHolder holder = e.getInventory().getHolder();

        if (holder instanceof TPAListGUI) {
            handleListClick(e, player);
            return;
        }

        if (holder instanceof TPAGUI) {
            handleConfirmClick(e, player);
            return;
        }

        if (holder instanceof RTPGUI) {
            handleRtpClick(e, player);
            return;
        }
    }

    private void handleListClick(InventoryClickEvent e, Player player) {
        e.setCancelled(true);
        ItemStack item = e.getCurrentItem();
        if (item == null) {
            return;
        }

        if (item.getType() == Material.GREEN_WOOL) {
            // Accept all
            java.util.List<TeleportRequest> requests = requestManager.getRequestsForTarget(player);
            if (!requests.isEmpty()) {
                for (TeleportRequest req : requests) {
                    Player requester = Bukkit.getPlayer(req.getRequesterUUID());
                    Player target = Bukkit.getPlayer(req.getTargetUUID());
                    Player traveler = req.isTpHere() ? target : requester;

                    if (traveler != null && traveler.isOnline()) {
                        // 規則 並發限制: 檢查即將移動的玩家是否已經在傳送倒數中
                        if (teleportManager.isTeleporting(traveler)) {
                            // 跳過正在傳送中的玩家
                            continue;
                        }

                        traveler.sendMessage(plugin.getLanguageManager().getMessage("tpaccept-success")
                                .replace("%delay%", String.valueOf(plugin.getConfigManager().getTeleportDelay())));
                    }
                    requestManager.removeRequest(req);
                    teleportManager.executeTeleport(req);
                }
                player.sendMessage(plugin.getLanguageManager().getMessage("tpaccept-received-success"));
            }
            player.closeInventory();
            return;
        } else if (item.getType() == Material.RED_WOOL) {
            // Deny all
            java.util.List<TeleportRequest> requests = requestManager.getRequestsForTarget(player);
            if (!requests.isEmpty()) {
                for (TeleportRequest req : requests) {
                    Player requester = Bukkit.getPlayer(req.getRequesterUUID());
                    if (requester != null && requester.isOnline()) {
                        requester.sendMessage(plugin.getLanguageManager().getMessage("tpadeny-requester-notification").replace("%player%", player.getName()));
                    }
                    requestManager.removeRequest(req);
                }
                player.sendMessage(plugin.getLanguageManager().getMessage("tpadeny-success"));
            }
            player.closeInventory();
            return;
        }

        if (item.getType() != Material.PLAYER_HEAD) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        String displayName = meta.getDisplayName();
        String requesterName = org.bukkit.ChatColor.stripColor(displayName);

        TeleportRequest req = requestManager.getRequestByRequester(player, requesterName);
        if (req != null) {
            plugin.getGuiManager().openConfirmGUI(player, req);
        } else {
            player.sendMessage(plugin.getLanguageManager().getMessage("request-expired"));
            player.closeInventory();
        }
    }

    private void handleConfirmClick(InventoryClickEvent e, Player player) {
        e.setCancelled(true);
        ItemStack item = e.getCurrentItem();
        if (item == null || item.getType() == Material.AIR) return;

        ItemStack head = e.getInventory().getItem(4);
        if (head == null || head.getType() != Material.PLAYER_HEAD) return;
        
        ItemMeta headMeta = head.getItemMeta();
        if (headMeta == null) {
            return;
        }
        String displayName = headMeta.getDisplayName();
        String rawName = org.bukkit.ChatColor.stripColor(displayName);
        
        TeleportRequest req = null;
        for (TeleportRequest r : requestManager.getRequestsForTarget(player)) {
            if (rawName.contains(r.getRequesterName())) {
                req = r;
                break;
            }
        }

        if (req == null) {
            player.sendMessage(plugin.getLanguageManager().getMessage("request-expired"));
            player.closeInventory();
            return;
        }

        if (item.getType() == Material.GREEN_STAINED_GLASS_PANE) {
            Player requester = Bukkit.getPlayer(req.getRequesterUUID());
            Player target = Bukkit.getPlayer(req.getTargetUUID());
            Player traveler = req.isTpHere() ? target : requester;

            if (traveler == null || !traveler.isOnline()) {
                player.sendMessage(plugin.getLanguageManager().getMessage("player-offline"));
                player.closeInventory();
                return;
            }

            // 規則 並發限制: 檢查即將移動的玩家是否已經在傳送倒數中
            if (teleportManager.isTeleporting(traveler)) {
                player.sendMessage(plugin.getLanguageManager().getMessage("teleport-already-in-progress-traveler"));
                player.closeInventory();
                return;
            }

            traveler.sendMessage(plugin.getLanguageManager().getMessage("tpaccept-success")
                    .replace("%delay%", String.valueOf(plugin.getConfigManager().getTeleportDelay())));
            player.sendMessage(plugin.getLanguageManager().getMessage("tpaccept-received-success"));

            requestManager.removeRequest(req);
            teleportManager.executeTeleport(req);
            player.closeInventory();
        } else if (item.getType() == Material.RED_STAINED_GLASS_PANE) {
            // Reject
            Player requester = Bukkit.getPlayer(req.getRequesterUUID());
            if (requester != null && requester.isOnline()) {
                requester.sendMessage(plugin.getLanguageManager().getMessage("tpadeny-requester-notification").replace("%player%", player.getName()));
            }

            requestManager.removeRequest(req);
            player.sendMessage(plugin.getLanguageManager().getMessage("tpadeny-success"));
            player.closeInventory();
        }
    }

    private void handleRtpClick(InventoryClickEvent e, Player player) {
        e.setCancelled(true);
        ItemStack item = e.getCurrentItem();
        if (item == null || item.getType() == Material.AIR) return;

        org.bukkit.World.Environment env = null;
        if (item.getType() == Material.GRASS_BLOCK) {
            env = org.bukkit.World.Environment.NORMAL;
        } else if (item.getType() == Material.NETHERRACK) {
            env = org.bukkit.World.Environment.NETHER;
        } else if (item.getType() == Material.END_STONE) {
            env = org.bukkit.World.Environment.THE_END;
        }

        if (env != null) {
            player.closeInventory();
            if (plugin.getCooldownUtil().checkRtpCooldown(player)) {
                plugin.getRtpManager().startRtp(player, env);
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        InventoryHolder holder = e.getInventory().getHolder();
        if (holder instanceof TPAListGUI || holder instanceof TPAGUI || holder instanceof RTPGUI) {
            e.setCancelled(true);
        }
    }
}
