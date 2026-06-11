package com.aatlas.teleport.command;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.manager.GUIManager;
import com.aatlas.teleport.manager.LanguageManager;
import com.aatlas.teleport.manager.PlayerDataManager;
import com.aatlas.teleport.manager.RequestManager;
import com.aatlas.teleport.manager.TeleportManager;
import com.aatlas.teleport.model.TeleportLog;
import com.aatlas.teleport.model.TeleportRequest;
import com.aatlas.teleport.util.CooldownUtil;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * TPACommand - 核心指令處理器
 */
public class TPACommand implements CommandExecutor, TabCompleter {

    private final AAtlasTeleport plugin;
    private final LanguageManager lang;
    private final RequestManager requestManager;
    private final PlayerDataManager playerDataManager;
    private final GUIManager guiManager;
    private final TeleportManager teleportManager;
    private final CooldownUtil cooldownUtil;

    public TPACommand(AAtlasTeleport plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLanguageManager();
        this.requestManager = plugin.getRequestManager();
        this.playerDataManager = plugin.getPlayerDataManager();
        this.guiManager = plugin.getGuiManager();
        this.teleportManager = plugin.getTeleportManager();
        this.cooldownUtil = plugin.getCooldownUtil();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(lang.getMessage("no-permission"));
            return true;
        }

        switch (label.toLowerCase()) {
            case "tpa" -> handleTPA(player, args, false);
            case "tpahere" -> handleTPA(player, args, true);
            case "tpaccept" -> handleAccept(player, args);
            case "tpadeny" -> handleDeny(player, args);
            case "tpauto" -> handleAuto(player);
            case "tpatoggle" -> handleToggleSetting(player, args);
            case "tpalist" -> handleList(player);
            default -> player.sendMessage(lang.getMessage("error"));
        }
        return true;
    }

    private void handleTPA(Player requester, String[] args, boolean isTpHere) {
        if (args.length != 1) {
            requester.sendMessage(lang.getMessage(isTpHere ? "tpahere-usage" : "tpa-usage"));
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline() || target == requester) {
            requester.sendMessage(lang.getMessage("player-not-found"));
            return;
        }

        // 規則 3: 發送前檢查冷卻，此時不設置冷卻 (符合 1B)
        if (!cooldownUtil.checkCooldown(requester)) return;

        // 規則 並發限制: 檢查是否正在傳送中
        if (teleportManager.isTeleporting(requester)) {
            requester.sendMessage(lang.getMessage("teleport-already-in-progress"));
            return;
        }

        if (requestManager.hasActiveRequest(requester.getUniqueId(), target.getUniqueId())) {
            requester.sendMessage(lang.getMessage("tpa-already-sent"));
            return;
        }

        if (!isTpHere && !playerDataManager.isTpaEnabled(target)) {
            requester.sendMessage(lang.getMessage("target-tpa-disabled"));
            return;
        }

        if (isTpHere && !playerDataManager.isTpaHereEnabled(target)) {
            requester.sendMessage(lang.getMessage("target-tpahere-disabled"));
            return;
        }

        TeleportRequest request = new TeleportRequest(requester, target, isTpHere, plugin.getConfigManager().getRequestExpire());
        requestManager.addRequest(request);

        requester.sendMessage(lang.getMessage(isTpHere ? "tpahere-sent" : "tpa-sent").replace("%player%", target.getName()));
        
        // 播放發送請求的聲音
        com.aatlas.teleport.util.SoundUtil.playSound(requester, plugin.getConfigManager().getSoundRequest());

        // 如果是自動接受
        if (!isTpHere && playerDataManager.isAutoAccept(target)) {
            target.sendMessage(lang.getMessage("tpa-received").replace("%player%", requester.getName()));
            executeAcceptLogic(target, request);
            return;
        }

        sendInteractiveRequest(target, requester, isTpHere);
    }

    private void handleAccept(Player player, String[] args) {
        if (args.length == 0) {
            List<TeleportRequest> reqs = requestManager.getRequestsForTarget(player);
            if (reqs.size() > 1) {
                guiManager.openListGUI(player);
            } else {
                guiManager.openTPAGUI(player);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("gui")) {
            TeleportRequest req = requestManager.getRequestByRequester(player, args[1]);
            if (req != null) {
                guiManager.openConfirmGUI(player, req);
            } else {
                player.sendMessage(lang.getMessage("tpaccept-no-request"));
            }
        } else {
            TeleportRequest req = requestManager.getRequestByRequester(player, args[0]);
            if (req == null) {
                player.sendMessage(lang.getMessage("tpaccept-no-request"));
                return;
            }
            executeAcceptLogic(player, req);
        }
    }

    private void executeAcceptLogic(Player targetPlayer, TeleportRequest req) {
        Player requester = Bukkit.getPlayer(req.getRequesterUUID());
        Player traveler = req.isTpHere() ? targetPlayer : requester;

        if (traveler == null || !traveler.isOnline()) {
            targetPlayer.sendMessage(lang.getMessage("player-offline"));
            return;
        }

        // 規則 並發限制: 檢查即將移動的玩家是否已經在傳送倒數中
        if (teleportManager.isTeleporting(traveler)) {
            targetPlayer.sendMessage(lang.getMessage("teleport-already-in-progress-traveler"));
            return;
        }

        // 冷卻現在由 TeleportManager 在成功傳送後處理
        plugin.getPlayerDataManager().logTeleport(new TeleportLog(
                req.getRequesterUUID(), req.getTargetUUID(), req.getType().name(), "ACCEPTED"
        ));

        targetPlayer.sendMessage(lang.getMessage("tpaccept-received-success"));
        requestManager.removeRequest(req);
        teleportManager.executeTeleport(req);
    }

    private void handleDeny(Player player, String[] args) {
        TeleportRequest req = (args.length == 0) ? requestManager.getLatestRequest(player) : requestManager.getRequestByRequester(player, args[0]);

        if (req == null) {
            player.sendMessage(lang.getMessage("tpaccept-no-request"));
            return;
        }

        plugin.getPlayerDataManager().logTeleport(new TeleportLog(
                req.getRequesterUUID(), req.getTargetUUID(), req.getType().name(), "DENIED"
        ));

        Player requester = Bukkit.getPlayer(req.getRequesterUUID());
        if (requester != null && requester.isOnline()) {
            requester.sendMessage(lang.getMessage("tpadeny-requester-notification").replace("%player%", player.getName()));
        }

        requestManager.removeRequest(req);
        player.sendMessage(lang.getMessage("tpadeny-success"));
    }

    private void sendInteractiveRequest(Player target, Player requester, boolean isTpHere) {
        String baseMsg = lang.getMessage(isTpHere ? "tpahere-received" : "tpa-received")
                .replace("%player%", requester.getName());
        target.sendMessage(baseMsg);

        TextComponent acceptBtn = new TextComponent(lang.getMessage("chat-accept-button"));
        acceptBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpaccept gui " + requester.getName()));
        acceptBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(lang.getMessage("chat-accept-hover").replace("%player%", requester.getName()))));

        TextComponent denyBtn = new TextComponent(lang.getMessage("chat-deny-button"));
        denyBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpadeny " + requester.getName()));
        denyBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(lang.getMessage("chat-deny-hover").replace("%player%", requester.getName()))));

        target.spigot().sendMessage(new TextComponent("  "), acceptBtn, new TextComponent("  "), denyBtn);
    }

    private void handleAuto(Player player) {
        boolean current = playerDataManager.isAutoAccept(player);
        playerDataManager.setAutoAccept(player, !current);
        player.sendMessage(lang.getMessage(current ? "tpauto-disabled" : "tpauto-enabled"));
    }

    private void handleToggleSetting(Player player, String[] args) {
        if (args.length < 1) {
            player.sendMessage(lang.getMessage("tpatoggle-usage"));
            return;
        }

        String type = args[0].toLowerCase();
        if (!type.equals("tpa") && !type.equals("tpahere")) {
            player.sendMessage(lang.getMessage("tpatoggle-usage"));
            return;
        }

        String mode = (args.length > 1) ? args[1].toLowerCase() : "toggle";
        boolean enabled;

        if (type.equals("tpa")) {
            switch (mode) {
                case "on" -> enabled = true;
                case "off" -> enabled = false;
                case "toggle" -> enabled = !playerDataManager.isTpaEnabled(player);
                default -> {
                    player.sendMessage(lang.getMessage("tpatoggle-usage"));
                    return;
                }
            }
            playerDataManager.setTpaEnabled(player, enabled);
            player.sendMessage(lang.getMessage(enabled ? "tpa-enabled" : "tpa-disabled"));
        } else {
            switch (mode) {
                case "on" -> enabled = true;
                case "off" -> enabled = false;
                case "toggle" -> enabled = !playerDataManager.isTpaHereEnabled(player);
                default -> {
                    player.sendMessage(lang.getMessage("tpatoggle-usage"));
                    return;
                }
            }
            playerDataManager.setTpaHereEnabled(player, enabled);
            player.sendMessage(lang.getMessage(enabled ? "tpahere-enabled" : "tpahere-disabled"));
        }
    }

    private void handleList(Player player) {
        guiManager.openListGUI(player);
    }



    private void senderNoPermission(Player player) {
        player.sendMessage(lang.getMessage("no-permission"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return new ArrayList<>();
        List<String> completions = new ArrayList<>();
        String input = args[args.length - 1].toLowerCase();

        if (label.equalsIgnoreCase("tpa") || label.equalsIgnoreCase("tpahere")) {
            if (args.length == 1) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(input))
                        .collect(Collectors.toList());
            }
        } else if (label.equalsIgnoreCase("tpaccept") || label.equalsIgnoreCase("tpadeny")) {
            if (args.length == 1) {
                return requestManager.getRequestsForTarget(player).stream()
                        .map(TeleportRequest::getRequesterName)
                        .filter(name -> name.toLowerCase().startsWith(input))
                        .collect(Collectors.toList());
            }
        } else if (label.equalsIgnoreCase("tpatoggle")) {
            if (args.length == 1) {
                List.of("tpa", "tpahere").stream().filter(s -> s.startsWith(input)).forEach(completions::add);
                return completions;
            } else if (args.length == 2) {
                List.of("on", "off", "toggle").stream().filter(s -> s.startsWith(input)).forEach(completions::add);
                return completions;
            }
        }
        return completions;
    }
}
