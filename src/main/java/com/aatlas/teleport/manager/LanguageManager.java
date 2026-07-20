package com.aatlas.teleport.manager;

import com.aatlas.teleport.AAtlasTeleport;
import com.aatlas.teleport.util.ColorUtil;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * LanguageManager
 * 負責處理多語言、PAPI 佔位符與 HEX 顏色 (修正版)
 */
public class LanguageManager {
    private final AAtlasTeleport plugin;
    private YamlConfiguration lang;

    public LanguageManager(AAtlasTeleport plugin) {
        this.plugin = plugin;
        loadLanguage();
    }

    public void loadLanguage() {
        String langFileName = plugin.getConfigManager().getDefaultLanguage() + ".yml";
        String langFile = "lang/" + langFileName;

        File file = new File(plugin.getDataFolder(), langFile);

        if (!file.exists()) {
            plugin.saveResource(langFile, false);
        }

        lang = YamlConfiguration.loadConfiguration(file);

        try (InputStream defStream = plugin.getResource("lang/en_US.yml")) {
            if (defStream != null) {
                YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defStream, StandardCharsets.UTF_8));
                lang.setDefaults(defConfig);
            }
        }

        plugin.getLogger().info("§a[LanguageManager] Language file loaded: " + langFileName);
    }

    public String getMessage(String key, Player player) {
        String msg = lang.getString(key, "&cMissing language key: " + key);
        String prefix = lang.getString("prefix", "");

        // 先取代 PAPI
        if (player != null && plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            msg = PlaceholderAPI.setPlaceholders(player, msg);
        }

        // 如果是 prefix 本身，直接返回彩虹色
        if (key.equalsIgnoreCase("prefix")) {
            return ColorUtil.colorize(msg);
        }

        // 核心邏輯：將 prefix 插入到訊息中的 %prefix% 位置，並在後方強加 &r 重置顏色
        // 這樣可以防止 prefix 的顏色滲透到後面的訊息中
        String combined = msg.replace("%prefix%", prefix + "&r");
        
        // 最後統一進行色彩翻譯（包含 HEX）
        return ColorUtil.colorize(combined);
    }

    public String getMessage(String key) {
        return getMessage(key, null);
    }

    public void reload() {
        loadLanguage();
    }
}
