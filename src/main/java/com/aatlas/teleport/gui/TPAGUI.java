package com.aatlas.teleport.gui;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.LanguageManager;
import com.aatlas.teleport.manager.RequestManager;
import com.aatlas.teleport.model.TeleportRequest;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * TPAGUI（Phase 4 優化版）
 * 實作：使用 InventoryHolder 優化安全性
 */
public class TPAGUI implements InventoryHolder {

    private final AAtlasTeleport plugin;
    private final LanguageManager lang;
    private final RequestManager requestManager;
    private Inventory inventory;

    public TPAGUI(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLanguageManager();
        this.requestManager = plugin.getRequestManager();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void openConfirmGUI(Player player, TeleportRequest req) {
        if (req == null) {
            player.sendMessage(lang.getMessage("tpaccept-no-request"));
            return;
        }

        this.inventory = Bukkit.createInventory(this, 9, lang.getMessage("tpaccept-gui-title"));

        // ====================== 中央：請求者頭顱 ======================
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta) head.getItemMeta();
        if (skullMeta != null) {
            skullMeta.setOwningPlayer(Bukkit.getOfflinePlayer(req.getRequesterUUID()));
            skullMeta.setDisplayName(lang.getMessage("gui-requester").replace("%player%", req.getRequesterName()));
            
            List<String> lore = new ArrayList<>();
            lore.add("§7Type: §f" + (req.isTpHere() ? "/tpahere" : "/tpa"));
            lore.add("§7Status: §aPending");
            skullMeta.setLore(lore);
            
            head.setItemMeta(skullMeta);
        }
        this.inventory.setItem(4, head);

        // ====================== 左：Accept (綠玻璃) ======================
        ItemStack accept = new ItemStack(Material.GREEN_STAINED_GLASS_PANE);
        ItemMeta acceptMeta = accept.getItemMeta();
        if (acceptMeta != null) {
            acceptMeta.setDisplayName(lang.getMessage("gui-accept"));
            accept.setItemMeta(acceptMeta);
        }
        this.inventory.setItem(6, accept);

        // ====================== 右：Reject (紅玻璃) ======================
        ItemStack reject = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta rejectMeta = reject.getItemMeta();
        if (rejectMeta != null) {
            rejectMeta.setDisplayName(lang.getMessage("gui-reject"));
            reject.setItemMeta(rejectMeta);
        }
        this.inventory.setItem(2, reject);

        player.openInventory(this.inventory);
    }
}
