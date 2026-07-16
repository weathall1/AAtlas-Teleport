package com.aatlas.teleport.listener;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.PlayerDataManager;
import com.aatlas.teleport.manager.RequestManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * TPAListener（Phase 5 儲存重構 & 效能優化版）
 */
public class TPAListener implements Listener {

    private final AAtlasTeleport plugin;
    private final PlayerDataManager playerDataManager;
    private final RequestManager requestManager;

    public TPAListener(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.playerDataManager = plugin.getPlayerDataManager();
        this.requestManager = plugin.getRequestManager();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        playerDataManager.loadPlayer(e.getPlayer());
        
        // Phase 5 Optimization: Login reminder for auto-accept (Repeated for visibility)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player player = e.getPlayer();
            if (player.isOnline() && playerDataManager.isAutoAccept(player)) {
                String msg = plugin.getLanguageManager().getMessage("tpauto-reminder");
                
                // 傳送 3 次，每次間隔 2 秒 (40 ticks)，總共持續約 6 秒
                new org.bukkit.scheduler.BukkitRunnable() {
                    int count = 0;
                    @Override
                    public void run() {
                        if (!player.isOnline() || count >= 3) {
                            this.cancel();
                            return;
                        }
                        player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, 
                            new net.md_5.bungee.api.chat.TextComponent(msg));
                        count++;
                    }
                }.runTaskTimer(plugin, 0L, 40L);
            }
        }, 40L); 
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        requestManager.removeAllRequestsForTarget(e.getPlayer());
        plugin.getTeleportManager().cancelTeleport(e.getPlayer(), "error");
        playerDataManager.unloadPlayer(e.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (plugin.getPlayerDataManager().isAutoAccept(e.getEntity())) {
            plugin.getPlayerDataManager().setAutoAccept(e.getEntity(), false);
        }
        plugin.getTeleportManager().cancelTeleport(e.getEntity(), "error");
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player player = e.getPlayer();
        if (!plugin.getTeleportManager().isTeleporting(player)) return;

        boolean isRtp = plugin.getTeleportManager().activeRtp.contains(player.getUniqueId());
        
        if (isRtp) {
            if (!plugin.getConfigManager().isRtpCancelOnMove()) return;
        } else {
            if (!plugin.getConfigManager().isCancelOnMove()) return;
        }

        Location from = plugin.getTeleportManager().getInitialLocation(player);
        Location to = e.getTo();
        if (to == null || from == null) return;
        
        // 如果跨世界，直接判定為移動（取消傳送）
        if (!from.getWorld().equals(to.getWorld())) {
            plugin.getTeleportManager().cancelTeleport(player, "teleport-cancelled-move");
            return;
        }

        // Optimization: Early exit if only head rotation (Yaw/Pitch)
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) return;

        // Optimization: use distanceSquared to avoid Math.sqrt()
        double threshold = isRtp ? 
            plugin.getConfigManager().getRtpMoveThreshold() : 
            plugin.getConfigManager().getMoveThreshold();
        if (from.distanceSquared(to) > (threshold * threshold)) {
            plugin.getTeleportManager().cancelTeleport(player, "teleport-cancelled-move");
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        if (!plugin.getTeleportManager().isTeleporting(player)) return;

        boolean isRtp = plugin.getTeleportManager().activeRtp.contains(player.getUniqueId());
        
        if (isRtp) {
            if (!plugin.getConfigManager().isRtpCancelOnDamage()) return;
        } else {
            if (!plugin.getConfigManager().isCancelOnDamage()) return;
        }

        // Optimization: Do not cancel teleport if the damage event is cancelled or has 0 damage
        if (e.isCancelled() || e.getFinalDamage() <= 0) return;

        plugin.getTeleportManager().cancelTeleport(player, "teleport-cancelled-damage");
    }
}
