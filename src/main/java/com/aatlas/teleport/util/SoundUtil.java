package com.aatlas.teleport.util;

import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * SoundUtil
 * 負責處理音效播放，支援 SOUND_NAME:VOLUME:PITCH 格式
 */
public class SoundUtil {

    public static void playSound(Player player, String soundString) {
        if (player == null || soundString == null || soundString.equalsIgnoreCase("NONE")) return;

        try {
            String[] parts = soundString.split(":");
            String soundName = parts[0];
            float volume = parts.length > 1 ? Float.parseFloat(parts[1]) : 1.0f;
            float pitch = parts.length > 2 ? Float.parseFloat(parts[2]) : 1.0f;

            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (Exception e) {
            // Ignored, fallback silently or log if needed
        }
    }
}
