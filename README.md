# 🌀 AAtlas Teleport

![Version](https://img.shields.io/badge/version-1.1.0-green.svg)
![Platform](https://img.shields.io/badge/platform-Paper%20/%20Spigot-gold.svg)
![Java](https://img.shields.io/badge/java-21%2B-orange.svg)

**AAtlas Teleport** is a high-performance, feature-rich teleportation plugin designed for modern Minecraft servers. It introduces an advanced Teleport-Ask (TPA) request system, a robust Random Teleport (RTP) engine, sleek custom GUIs, visual/audio effects, and deep permission-based cooldown controls.

---

## ✨ Features

- **Advanced TPA System**: Send and receive teleport requests with a secure confirmation flow.
- **Robust RTP Engine**: Safely teleport to random locations across Overworld, Nether, and The End with intelligent void/lava protection.
- **Interactive GUIs**: Manage pending requests and select RTP worlds via clean, intuitive inventory menus.
- **Dynamic Cooldowns**: Permission-based cooldown groups that automatically apply the shortest duration for your donors.
- **Visual & Audio Polish**: Customizable particle effects and sound feedback for every teleportation stage.
- **Cross-World Support**: Fully configurable cross-world teleportation logic.

---

## 🎮 Commands & Permissions

| Command | Description | Permission Node | Default |
| :--- | :--- | :--- | :--- |
| `/tpa <player>` | Send a teleport request to a player | `aatlasteleport.command.tpa` | `true` |
| `/tpahere <player>` | Request a player to teleport to you | `aatlasteleport.command.tpahere` | `true` |
| `/tpaccept` | Accept the latest pending request | `aatlasteleport.command.tpaccept` | `true` |
| `/tpadeny` | Deny a pending teleport request | `aatlasteleport.command.tpadeny` | `true` |
| `/tpalist` | Open the pending request list GUI | `aatlasteleport.command.tpalist` | `true` |
| `/rtp` | Open the Random Teleport world selector | `aatlasteleport.command.rtp` | `true` |
| `/aatlasteleport reload` | Reload the plugin configuration | `aatlasteleport.command.reload` | `op` |

---

## 🔑 Permissions Reference

### Cooldown Groups
Define custom cooldown times for groups in `config.yml`.
*   `aatlasteleport.cooldown.<name>` - Cooldown for TPA requests.
*   `aatlasteleport.cooldown.rtp.<name>` - Cooldown for RTP requests.

### Bypass Nodes
*   `aatlasteleport.bypass.cooldown` - Bypass all cooldowns.
*   `aatlasteleport.bypass.delay` - Bypass all teleport countdowns.

---

## 📊 Placeholders

If **PlaceholderAPI** is installed, you can use:
- `%aatlasteleport_tpa_cooldown%`: Remaining TPA cooldown time.
- `%aatlasteleport_rtp_cooldown%`: Remaining RTP cooldown time.

---

## 🛠️ Installation

1. Download the latest `.jar` file.
2. Place it in your server's `plugins` folder.
3. Restart the server.
4. Configure your preferences in `plugins/AAtlas-Teleport/config.yml`.
