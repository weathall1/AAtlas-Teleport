package com.aatlas.teleport.manager;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.model.TeleportLog;
import com.aatlas.teleport.model.TeleportRequest;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * RequestManager（Phase 5 效能優化版）
 * 使用 ConcurrentHashMap<TargetUUID, List<Request>> 優化查詢速度
 */
public class RequestManager {
    private final AAtlasTeleport plugin;
    // 使用 Map 優化：Key 是目標玩家 (Target) 的 UUID
    private final Map<UUID, List<TeleportRequest>> requestsByTarget = new ConcurrentHashMap<>();

    public RequestManager(AAtlasTeleport plugin) {
        this.plugin = plugin;
        startActiveCleanup();
    }

    private void startActiveCleanup() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            requestsByTarget.values().forEach(list -> {
                list.removeIf(req -> {
                    if (req.isExpired()) {
                        plugin.getPlayerDataManager().logTeleport(new TeleportLog(
                                req.getRequesterUUID(), req.getTargetUUID(), req.getType().name(), "EXPIRED"
                        ));
                        notifyExpiration(req);
                        return true;
                    }
                    return false;
                });
            });
            // 移除空的 List 節點
            requestsByTarget.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        }, 20L, 20L);
    }

    private void notifyExpiration(TeleportRequest req) {
        Player target = Bukkit.getPlayer(req.getTargetUUID());
        if (target != null && target.isOnline()) {
            String title = target.getOpenInventory().getTitle();
            String expected = plugin.getLanguageManager().getMessage("tpaccept-gui-title");
            if (title.equals(expected)) {
                target.closeInventory();
                target.sendMessage(plugin.getLanguageManager().getMessage("request-expired"));
            }
        }
    }

    public void addRequest(TeleportRequest request) {
        List<TeleportRequest> list = requestsByTarget.computeIfAbsent(request.getTargetUUID(), k -> new CopyOnWriteArrayList<>());
        
        // 防止重複請求：如果 A 已經對 B 發過請求，移除舊的
        list.removeIf(req -> req.getRequesterUUID().equals(request.getRequesterUUID()));
        list.add(request);
    }

    public boolean hasActiveRequest(UUID requester, UUID target) {
        List<TeleportRequest> list = requestsByTarget.get(target);
        if (list == null) return false;
        return list.stream().anyMatch(req -> req.getRequesterUUID().equals(requester) && !req.isExpired());
    }

    public List<TeleportRequest> getRequestsForTarget(Player target) {
        List<TeleportRequest> list = requestsByTarget.get(target.getUniqueId());
        return list != null ? new ArrayList<>(list) : Collections.emptyList();
    }

    public TeleportRequest getLatestRequest(Player target) {
        List<TeleportRequest> list = requestsByTarget.get(target.getUniqueId());
        if (list == null || list.isEmpty()) return null;
        return list.get(list.size() - 1);
    }

    public TeleportRequest getRequestByRequester(Player target, String requesterName) {
        List<TeleportRequest> list = requestsByTarget.get(target.getUniqueId());
        if (list == null) return null;
        return list.stream()
                .filter(req -> req.getRequesterName().equalsIgnoreCase(requesterName))
                .findFirst()
                .orElse(null);
    }

    public void removeRequest(TeleportRequest request) {
        List<TeleportRequest> list = requestsByTarget.get(request.getTargetUUID());
        if (list != null) {
            list.remove(request);
        }
    }

    public void removeAllRequestsForTarget(Player target) {
        requestsByTarget.remove(target.getUniqueId());
    }

    public void clearAll() {
        requestsByTarget.clear();
    }

    public List<TeleportRequest> getAllRequests() {
        List<TeleportRequest> all = new ArrayList<>();
        requestsByTarget.values().forEach(all::addAll);
        return all;
    }
}
