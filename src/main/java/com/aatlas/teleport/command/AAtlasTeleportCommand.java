package com.aatlas.teleport.command;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.LanguageManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class AAtlasTeleportCommand implements CommandExecutor, TabCompleter {
    private final AAtlasTeleport plugin;
    private final LanguageManager lang;

    public AAtlasTeleportCommand(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLanguageManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("aatlasteleport.command.reload")) {
                sender.sendMessage(lang.getMessage("no-permission"));
                return true;
            }
            plugin.getConfigManager().reloadConfig();
            plugin.getLanguageManager().reload();
            plugin.getPlayerDataManager().reload();
            plugin.getRequestManager().clearAll();
            sender.sendMessage(lang.getMessage("reload-success"));
            return true;
        }

        // Show help/version info
        sender.sendMessage("§e=== §6AAtlasTeleport v" + plugin.getDescription().getVersion() + " §e===");
        sender.sendMessage("§f/aatlasteleport reload §7- Reload the plugin config & database.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            suggestions.add("reload");
        }
        return suggestions;
    }
}
