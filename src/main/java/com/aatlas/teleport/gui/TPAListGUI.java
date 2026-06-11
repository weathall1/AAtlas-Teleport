package com.aatlas.teleport.gui;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.LanguageManager;
import com.aatlas.teleport.manager.RequestManager;
import com.aatlas.teleport.model.TeleportRequest;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.inventory.InventoryHolder;

/**
 * TPAListGUI
 * 展示玩家收到的所有 TPA 請求列表
 */
public class TPAListGUI implements InventoryHolder {

    private final AAtlasTeleport plugin;
    private final LanguageManager lang;
    private final RequestManager requestManager;
    private Inventory inventory;

    public TPAListGUI(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLanguageManager();
        this.requestManager = plugin.getRequestManager();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open(Player player) {
        List<TeleportRequest> requests = requestManager.getRequestsForTarget(player);
        if (requests.isEmpty()) {
            player.sendMessage(lang.getMessage("tpalist-empty"));
            return;
        }

        // 建立 54 格 GUI，並將 this 作為 Holder 傳入
        this.inventory = Bukkit.createInventory(this, 54, lang.getMessage("tpalist-title"));

        for (int i = 0; i < Math.min(requests.size(), 45); i++) {
            TeleportRequest req = requests.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer(req.getRequesterUUID()));
                meta.setDisplayName("§e" + req.getRequesterName());
                
                List<String> lore = new ArrayList<>();
                lore.add("§7Type: §f" + (req.isTpHere() ? "/tpahere" : "/tpa"));
                lore.add("");
                lore.add("§a▶ Click to manage this request");
                meta.setLore(lore);
                
                head.setItemMeta(meta);
            }
            this.inventory.setItem(i, head);
        }

        // Add Accept All button
        ItemStack acceptAll = new ItemStack(Material.GREEN_STAINED_GLASS_PANE);
        org.bukkit.inventory.meta.ItemMeta acceptMeta = acceptAll.getItemMeta();
        if (acceptMeta != null) {
            acceptMeta.setDisplayName("§aAccept All");
            acceptAll.setItemMeta(acceptMeta);
        }
        this.inventory.setItem(51, acceptAll);

        // Add Deny All button
        ItemStack denyAll = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        org.bukkit.inventory.meta.ItemMeta denyMeta = denyAll.getItemMeta();
        if (denyMeta != null) {
            denyMeta.setDisplayName("§cDeny All");
            denyAll.setItemMeta(denyMeta);
        }
        this.inventory.setItem(47, denyAll);

        player.openInventory(this.inventory);
    }
}
