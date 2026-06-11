package com.aatlas.teleport.manager;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.TeleportRequest;
import com.aatlas.teleport.util.CooldownUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * TeleportManager - 負責處理傳送倒數、聲音、粒子與最終執行
 */
public class TeleportManager {
    private final AAtlasTeleport plugin;
    private final Map<UUID, BukkitTask> activeTeleports = new HashMap<>();
    private final Map<UUID, Location> initialLocations = new HashMap<>();
    private final java.util.Set<UUID> activeRtp = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());
    private final CooldownUtil cooldownUtil;

    public TeleportManager(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.cooldownUtil = plugin.getCooldownUtil();
    }

    public void executeTeleport(TeleportRequest req) {
        Player requester = Bukkit.getPlayer(req.getRequesterUUID());
        Player target = Bukkit.getPlayer(req.getTargetUUID());
        Player traveler = req.isTpHere() ? target : requester;
        Player destination = req.isTpHere() ? requester : target;

        if (traveler == null || !traveler.isOnline()) return;
        if (destination == null || !destination.isOnline()) {
            traveler.sendMessage(plugin.getLanguageManager().getMessage("player-offline"));
            return;
        }

        // 播放接受傳送的聲音與粒子
        playEffects(traveler, plugin.getConfigManager().getSoundAccept(), plugin.getConfigManager().getParticleAccept());

        // 如果有權限繞過延遲
        if (traveler.isOp() || traveler.hasPermission("aatlasteleport.bypass.delay") || traveler.hasPermission("aatlasteleport.bypass.delay.tpa")) {
            performFinalTeleport(traveler, destination, req);
            return;
        }

        initialLocations.put(traveler.getUniqueId(), traveler.getLocation().clone());
        
        // 使用 BukkitRunnable 取代普通的 Runnable，實現自我取消，防止無限傳送 Bug
        BukkitRunnable task = new BukkitRunnable() {
            int seconds = plugin.getConfigManager().getTeleportDelay();

            @Override
            public void run() {
                // 檢查玩家是否離線
                if (!traveler.isOnline()) {
                    cancelTeleport(traveler, null);
                    this.cancel();
                    return;
                }

                if (seconds <= 0) {
                    performFinalTeleport(traveler, destination, req);
                    // 執行成功後，先清理 Map 再自我取消
                    cancelTeleport(traveler, null);
                    this.cancel(); 
                    return;
                }

                // 倒數時的小聲音提示
                com.aatlas.teleport.util.SoundUtil.playSound(traveler, plugin.getConfigManager().getSoundCountdown());

                String msg = plugin.getLanguageManager().getMessage("teleport-actionbar-countdown")
                        .replace("%seconds%", String.valueOf(seconds));
                traveler.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, 
                        new net.md_5.bungee.api.chat.TextComponent(msg));
                
                seconds--;
            }
        };

        // 啟動任務並存入 Map
        activeTeleports.put(traveler.getUniqueId(), task.runTaskTimer(plugin, 0L, 20L));
    }

    private void performFinalTeleport(Player traveler, Player destination, TeleportRequest req) {
        if (destination == null || !destination.isOnline()) {
            traveler.sendMessage(plugin.getLanguageManager().getMessage("player-offline"));
            return;
        }

        traveler.teleport(destination.getLocation());
        traveler.sendMessage(plugin.getLanguageManager().getMessage("teleport-success"));
        
        // 播放傳送成功的聲音與粒子
        playEffects(traveler, plugin.getConfigManager().getSoundTeleport(), plugin.getConfigManager().getParticleTeleport());
        
        // 規則 1B: 成功抵達後設置冷卻 (針對請求者)
        Player requester = Bukkit.getPlayer(req.getRequesterUUID());
        if (requester != null) {
            cooldownUtil.setCooldown(requester);
        }
    }

    public void executeRtpTeleport(Player player, Location targetLoc) {
        if (player == null || !player.isOnline()) return;

        // If delay is bypassed
        if (player.isOp() || player.hasPermission("aatlasteleport.bypass.delay") || player.hasPermission("aatlasteleport.bypass.delay.rtp")) {
            performFinalRtpTeleport(player, targetLoc);
            return;
        }

        activeRtp.add(player.getUniqueId());
        initialLocations.put(player.getUniqueId(), player.getLocation().clone());

        BukkitRunnable task = new BukkitRunnable() {
            int seconds = plugin.getConfigManager().getRtpTeleportDelay();

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancelTeleport(player, null);
                    this.cancel();
                    return;
                }

                if (seconds <= 0) {
                    performFinalRtpTeleport(player, targetLoc);
                    cancelTeleport(player, null);
                    this.cancel();
                    return;
                }

                com.aatlas.teleport.util.SoundUtil.playSound(player, plugin.getConfigManager().getRtpSoundCountdown());

                String msg = plugin.getLanguageManager().getMessage("teleport-actionbar-countdown")
                        .replace("%seconds%", String.valueOf(seconds));
                player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, 
                        new net.md_5.bungee.api.chat.TextComponent(msg));

                seconds--;
            }
        };

        activeTeleports.put(player.getUniqueId(), task.runTaskTimer(plugin, 0L, 20L));
    }

    private void performFinalRtpTeleport(Player player, Location targetLoc) {
        player.teleport(targetLoc);
        
        String msg = plugin.getLanguageManager().getMessage("rtp-success")
                .replace("%x%", String.format("%.1f", targetLoc.getX()))
                .replace("%y%", String.format("%.1f", targetLoc.getY()))
                .replace("%z%", String.format("%.1f", targetLoc.getZ()));
        player.sendMessage(msg);

        playEffects(player, plugin.getConfigManager().getRtpSoundTeleport(), plugin.getConfigManager().getRtpParticleTeleport());
        
        // 設置 RTP 冷卻
        cooldownUtil.setRtpCooldown(player);
    }

    private void playEffects(Player player, String soundName, String particleName) {
        com.aatlas.teleport.util.SoundUtil.playSound(player, soundName);
        if (particleName != null && !particleName.equalsIgnoreCase("NONE")) {
            try {
                player.getWorld().spawnParticle(org.bukkit.Particle.valueOf(particleName), player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
            } catch (Exception ignored) {}
        }
    }

    public void cancelTeleport(Player player, String reasonKey) {
        BukkitTask task = activeTeleports.remove(player.getUniqueId());
        initialLocations.remove(player.getUniqueId());
        boolean wasRtp = activeRtp.remove(player.getUniqueId());
        
        if (task != null) {
            task.cancel();
            if (reasonKey != null) {
                player.sendMessage(plugin.getLanguageManager().getMessage(reasonKey));
                String cancelSound = wasRtp ? plugin.getConfigManager().getRtpSoundCancel() : plugin.getConfigManager().getSoundCancel();
                com.aatlas.teleport.util.SoundUtil.playSound(player, cancelSound);
            }
        }
    }

    public boolean isTeleporting(Player player) {
        return activeTeleports.containsKey(player.getUniqueId());
    }

    public Location getInitialLocation(Player player) {
        return initialLocations.get(player.getUniqueId());
    }
}
