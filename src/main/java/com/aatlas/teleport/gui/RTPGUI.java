package com.aatlas.teleport.gui;

import com.aatlas.teleport.AAtlasTeleport;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class RTPGUI implements InventoryHolder {
    private final AAtlasTeleport plugin;
    private Inventory inventory;

    public RTPGUI(AAtlasTeleport plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        String title = plugin.getLanguageManager().getMessage("rtp-gui-title");
        this.inventory = Bukkit.createInventory(this, 9, title);

        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            fillerMeta.setDisplayName(" ");
            filler.setItemMeta(fillerMeta);
        }

        // Fill background
        for (int i = 0; i < 9; i++) {
            this.inventory.setItem(i, filler);
        }

        // Slot 2: Overworld
        ItemStack overworld = new ItemStack(Material.GRASS_BLOCK);
        ItemMeta owMeta = overworld.getItemMeta();
        if (owMeta != null) {
            owMeta.setDisplayName(plugin.getLanguageManager().getMessage("rtp-gui-overworld-name"));
            List<String> lore = new ArrayList<>();
            lore.add(plugin.getLanguageManager().getMessage("rtp-gui-overworld-lore"));
            owMeta.setLore(lore);
            overworld.setItemMeta(owMeta);
        }
        this.inventory.setItem(2, overworld);

        // Slot 4: Nether
        ItemStack nether = new ItemStack(Material.NETHERRACK);
        ItemMeta netherMeta = nether.getItemMeta();
        if (netherMeta != null) {
            netherMeta.setDisplayName(plugin.getLanguageManager().getMessage("rtp-gui-nether-name"));
            List<String> lore = new ArrayList<>();
            lore.add(plugin.getLanguageManager().getMessage("rtp-gui-nether-lore"));
            netherMeta.setLore(lore);
            nether.setItemMeta(netherMeta);
        }
        this.inventory.setItem(4, nether);

        // Slot 6: The End
        ItemStack end = new ItemStack(Material.END_STONE);
        ItemMeta endMeta = end.getItemMeta();
        if (endMeta != null) {
            endMeta.setDisplayName(plugin.getLanguageManager().getMessage("rtp-gui-end-name"));
            List<String> lore = new ArrayList<>();
            lore.add(plugin.getLanguageManager().getMessage("rtp-gui-end-lore"));
            endMeta.setLore(lore);
            end.setItemMeta(endMeta);
        }
        this.inventory.setItem(6, end);

        player.openInventory(this.inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
