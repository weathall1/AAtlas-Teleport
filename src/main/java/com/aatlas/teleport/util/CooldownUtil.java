package com.aatlas.teleport.util;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.LanguageManager;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CooldownUtil
 * 實現 1B, 2, 3, 4, 5 核心規範
 */
public class CooldownUtil {
    private final AAtlasTeleport plugin;
    private final LanguageManager lang;
    
    // 使用 ConcurrentHashMap 共享冷卻狀態，Key 為發起者 UUID
    private final Map<UUID, Long> cooldownMap = new ConcurrentHashMap<>();
    private final Map<UUID, Long> rtpCooldownMap = new ConcurrentHashMap<>();
 
     public CooldownUtil(AAtlasTeleport plugin) {
         this.plugin = plugin;
         this.lang = plugin.getLanguageManager();
     }
 
     /**
      * 檢查玩家是否在冷卻中
      * 規則 4: 最短優先
      */
     public boolean checkCooldown(Player player) {
         if (player.isOp() || player.hasPermission("aatlasteleport.bypass.cooldown") || player.hasPermission("aatlasteleport.bypass.cooldown.tpa")) return true;
 
         long now = System.currentTimeMillis();
         long lastUse = cooldownMap.getOrDefault(player.getUniqueId(), 0L);
 
         // 規則 4: 從配置中獲取所有冷卻組，並尋找該玩家擁有的最短時間
         int minCooldown = plugin.getConfigManager().getCooldownSeconds("default");
         Map<String, Integer> perms = plugin.getConfigManager().getCooldownMap();
 
         for (Map.Entry<String, Integer> entry : perms.entrySet()) {
             if (entry.getKey().equalsIgnoreCase("default")) continue;
             
             String permNode = "aatlasteleport.cooldown." + entry.getKey(); // 自動補上 aatlasteleport.cooldown. 前綴
             if (player.hasPermission(permNode)) {
                 // 如果該組時間比當前最小值還短，則更新
                 if (entry.getValue() < minCooldown) {
                     minCooldown = entry.getValue();
                 }
             }
         }
 
         if (now - lastUse < minCooldown * 1000L) {
             long remaining = (minCooldown * 1000L - (now - lastUse)) / 1000;
             player.sendMessage(lang.getMessage("cooldown-active").replace("%seconds%", String.valueOf(remaining)));
             return false;
         }
         return true;
     }
 
     /**
      * 規則 1B: 在傳送成功後設置冷卻
      */
     public void setCooldown(Player player) {
         if (player.isOp() || player.hasPermission("aatlasteleport.bypass.cooldown") || player.hasPermission("aatlasteleport.bypass.cooldown.tpa")) return;
         cooldownMap.put(player.getUniqueId(), System.currentTimeMillis());
     }
     
     /**
      * 規則 2: 提供手動清除冷卻的方法（如果需要）
      */
     public void clearCooldown(Player player) {
         cooldownMap.remove(player.getUniqueId());
     }

     /**
      * 檢查玩家是否在 RTP 冷卻中
      */
     public boolean checkRtpCooldown(Player player) {
         if (player.isOp() || player.hasPermission("aatlasteleport.bypass.cooldown") || player.hasPermission("aatlasteleport.bypass.cooldown.rtp")) return true;

         long now = System.currentTimeMillis();
         long lastUse;
         if (plugin.getConfigManager().isRtpUseGlobalCooldown()) {
             lastUse = cooldownMap.getOrDefault(player.getUniqueId(), 0L);
         } else {
             lastUse = rtpCooldownMap.getOrDefault(player.getUniqueId(), 0L);
         }

         int minCooldown = plugin.getConfigManager().getRtpCooldownSeconds("default");
         Map<String, Integer> perms = plugin.getConfigManager().getRtpCooldownMap();

         for (Map.Entry<String, Integer> entry : perms.entrySet()) {
             if (entry.getKey().equalsIgnoreCase("default")) continue;
             
             String permNode = "aatlasteleport.cooldown.rtp." + entry.getKey();
             if (player.hasPermission(permNode)) {
                 if (entry.getValue() < minCooldown) {
                     minCooldown = entry.getValue();
                 }
             }
         }

         if (now - lastUse < minCooldown * 1000L) {
             long remaining = (minCooldown * 1000L - (now - lastUse)) / 1000;
             player.sendMessage(lang.getMessage("rtp-cooldown-active").replace("%seconds%", String.valueOf(remaining)));
             return false;
         }
         return true;
     }

     /**
      * 設置 RTP 冷卻
      */
     public void setRtpCooldown(Player player) {
         if (player.isOp() || player.hasPermission("aatlasteleport.bypass.cooldown") || player.hasPermission("aatlasteleport.bypass.cooldown.rtp")) return;
         long now = System.currentTimeMillis();
         if (plugin.getConfigManager().isRtpUseGlobalCooldown()) {
             cooldownMap.put(player.getUniqueId(), now);
         } else {
             rtpCooldownMap.put(player.getUniqueId(), now);
         }
     }

     /**
      * 清除 RTP 冷卻
      */
     public void clearRtpCooldown(Player player) {
         if (plugin.getConfigManager().isRtpUseGlobalCooldown()) {
             cooldownMap.remove(player.getUniqueId());
         } else {
             rtpCooldownMap.remove(player.getUniqueId());
         }
     }

    /**
     * 清理過期的冷卻記錄（例如超過 10 分鐘前的值）以防止記憶體洩漏
     */
    public void cleanup() {
        long now = System.currentTimeMillis();
        // 清理 10 分鐘 (600,000 毫秒) 以前的記錄
        cooldownMap.entrySet().removeIf(entry -> now - entry.getValue() > 600000L);
        rtpCooldownMap.entrySet().removeIf(entry -> now - entry.getValue() > 600000L);
    }
}
