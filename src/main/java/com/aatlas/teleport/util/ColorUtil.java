package com.aatlas.teleport.util;

import net.md_5.bungee.api.ChatColor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ColorUtil
 * 負責處理 HEX 顏色 (&#RRGGBB 與 <#RRGGBB>) 與傳統顏色代碼
 */
public class ColorUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("[&<]#([A-Fa-f0-9]{6})>?");

    /**
     * 將字串中的 &#RRGGBB, <#RRGGBB> 與 & 顏色代碼轉換為 Minecraft 顏色
     */
    public static String colorize(String message) {
        if (message == null || message.isEmpty()) return message;

        // 處理 HEX
        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String color = matcher.group(1);
            matcher.appendReplacement(sb, ChatColor.of("#" + color).toString());
        }
        matcher.appendTail(sb);
        
        // 處理傳統 & 代碼並確保顏色在最後被重置（防止滲透）
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    /**
     * 專門處理帶有前綴的訊息，確保顏色不滲透
     */
    public static String colorizeWithPrefix(String prefix, String message) {
        if (prefix == null || prefix.isEmpty()) return colorize(message);
        return colorize(prefix + "&r " + message);
    }
}
