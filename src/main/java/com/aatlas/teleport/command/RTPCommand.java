package com.aatlas.teleport.command;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.gui.RTPGUI;
import com.aatlas.teleport.manager.LanguageManager;
import com.aatlas.teleport.manager.TeleportManager;
import com.aatlas.teleport.util.CooldownUtil;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class RTPCommand implements CommandExecutor, TabCompleter {
    private final AAtlasTeleport plugin;
    private final LanguageManager lang;
    private final TeleportManager teleportManager;
    private final CooldownUtil cooldownUtil;

    public RTPCommand(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLanguageManager();
        this.teleportManager = plugin.getTeleportManager();
        this.cooldownUtil = plugin.getCooldownUtil();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        if (!player.hasPermission("aatlasteleport.command.rtp")) {
            player.sendMessage(lang.getMessage("no-permission"));
            return true;
        }

        if (teleportManager.isTeleporting(player)) {
            player.sendMessage(lang.getMessage("teleport-already-in-progress"));
            return true;
        }

        if (args.length == 0) {
            // Open RTP GUI
            if (cooldownUtil.checkRtpCooldown(player)) {
                new RTPGUI(plugin).open(player);
            }
            return true;
        }

        // Direct command teleport: /rtp <overworld|nether|end>
        String sub = args[0].toLowerCase();
        World.Environment env = null;

        if (sub.equals("overworld") || sub.equals("normal") || sub.equals("world")) {
            env = World.Environment.NORMAL;
        } else if (sub.equals("nether") || sub.equals("world_nether")) {
            env = World.Environment.NETHER;
        } else if (sub.equals("end") || sub.equals("the_end") || sub.equals("world_the_end")) {
            env = World.Environment.THE_END;
        }

        if (env == null) {
            player.sendMessage(lang.getMessage("rtp-usage"));
            return true;
        }

        if (cooldownUtil.checkRtpCooldown(player)) {
            plugin.getRtpManager().startRtp(player, env);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            suggestions.add("overworld");
            suggestions.add("nether");
            suggestions.add("end");
        }
        return suggestions;
    }
}
