# 🌀 AAtlasTeleport (formerly FancyTPA)

![License](https://img.shields.io/badge/license-MIT-blue.svg)
![Version](https://img.shields.io/badge/version-1.1.0-green.svg)
![Platform](https://img.shields.io/badge/platform-Paper%20/%20Spigot-gold.svg)
![Java](https://img.shields.io/badge/java-21%2B-orange.svg)

**AAtlasTeleport** is a high-performance, feature-rich teleportation plugin designed for modern Minecraft servers. It introduces an advanced Teleport-Ask (TPA) request system, a robust Random Teleport (RTP) engine, sleek custom GUIs, visual/audio effects, and deep permission-based cooldown controls.

---

## ✨ Features

*   **🧩 Modular Control**: Enable or disable the TPA or RTP module independently in `config.yml`. Disabled modules will have their commands completely unregistered from the server's command map at runtime.
*   **🌍 Intelligent Random Teleport (RTP)**:
    *   **Overworld**: Generates random X/Z coordinates, resolves the highest Y-level block, and verifies safety (avoiding water, lava, fire, etc.).
    *   **Nether**: Scans Y-levels 10-115 to find a safe 2-block high air gap on a solid block (avoiding ceiling bedrock and lava pools).
    *   **The End**: Resolves block height and verifies that the player lands on solid ground (avoiding the void or falling off outer islands).
*   **⏳ Advanced Cooldown System**:
    *   **Post-Success Trigger**: Cooldown timers start only after a successful teleport. Discarded, cancelled, or denied teleports are refunded instantly.
    *   **Shortest Priority**: Evaluates all permission-based cooldown groups a player has and automatically applies the shortest cooldown.
    *   **Global Cooldown Toggle**: Choose whether RTP shares the same cooldown timer as TPA or operates independently.
*   **🛡️ Enhanced Security**:
    *   Uses custom `InventoryHolder` verification for GUIs to prevent title-based inventory spoofing exploits.
    *   Ensures mandatory data flush to YAML/SQLite/MySQL on plugin shutdown (`onDisable`), protecting logs and configurations.
*   **🎨 Premium Presentation**:
    *   Supports hex color codes (`&#RRGGBB` or `<#RRGGBB>`) and PlaceholderAPI placeholders.
    *   Fully configurable sound effects and particle animations at every stage of the teleport sequence.
*   **📋 Mass Actions GUI**:
    *   Provides `/tpalist` to manage pending requests visually with "Accept All" and "Deny All" options.

---

## 🎮 Commands & Permissions

| Command | Description | Permission Node | Default |
| :--- | :--- | :--- | :--- |
| `/tpa <player>` | Send a teleport request to a player | `aatlasteleport.command.tpa` | `true` |
| `/tpahere <player>` | Request a player to teleport to you | `aatlasteleport.command.tpahere` | `true` |
| `/tpaccept [player]` | Accept the latest request, or open confirm GUI | `aatlasteleport.command.tpaccept` | `true` |
| `/tpadeny [player]` | Deny a teleport request | `aatlasteleport.command.tpadeny` | `true` |
| `/tpalist` | Open the pending request list GUI | `aatlasteleport.command.tpalist` | `true` |
| `/tpauto` | Toggle auto-accepting `/tpa` requests | `aatlasteleport.command.tpauto` | `true` |
| `/tpatoggle <tpa\|tpahere>` | Toggle whether you receive TPA/TPAHere requests | `aatlasteleport.command.tpatoggle` | `true` |
| `/aatlasteleport reload` (or `/ftp reload`) | Reload the configuration and languages | `aatlasteleport.command.reload` | `op` |
| `/rtp [world]` | Open the RTP world selector GUI, or RTP directly | `aatlasteleport.command.rtp` | `true` |

---

## 🔑 Permissions Reference

### Cooldown Groups
Define custom cooldown times for groups in `config.yml`. The plugin dynamically registers:
*   `aatlasteleport.cooldown.<group_name>` - Cooldown for TPA requests (e.g. `aatlasteleport.cooldown.vip1`).
*   `aatlasteleport.cooldown.rtp.<group_name>` - Cooldown for RTP requests (e.g. `aatlasteleport.cooldown.rtp.vip1`).

### Bypass Nodes
*   `aatlasteleport.bypass.cooldown` - Bypass all cooldowns (both TPA and RTP).
*   `aatlasteleport.bypass.cooldown.tpa` / `aatlasteleport.bypass.cooldown.rtp` - Bypass TPA or RTP cooldowns individually.
*   `aatlasteleport.bypass.delay` - Bypass all teleport wait delays.
*   `aatlasteleport.bypass.delay.tpa` / `aatlasteleport.bypass.delay.rtp` - Bypass TPA or RTP delays individually.

---

## ⚡ Performance & RTP Best Practices

### 🔒 Spigot Safety & Anti-Deadlock Check
To guarantee maximum server performance and stability on both **Spigot** and **Paper** environments:
* **Anti-Deadlock Design**: The plugin uses native `world.isChunkGenerated` checks to verify whether a chunk has already been generated before attempting to load it. Chunks that have not yet been generated are skipped, avoiding cascading chunk loads or terrain generation deadlocks (such as those triggered by large dripstone or feature placement) that cause main-thread freezing.
* **Tick-Distributed Processing**: If a randomly selected target location is unsafe, the next search attempt is scheduled for the **subsequent tick** (`1-tick delay`). This distributes chunk loading and block safety scanning smoothly over time, ensuring the main thread remains at a stable `20.0 TPS`.

### 🗺️ Pre-Generating Worlds (Highly Recommended)
Because the plugin ignores ungenerated chunks to protect the main thread, it is **highly recommended** to pre-generate your worlds using a plugin like **[Chunky](https://www.spigotmc.org/resources/chunky.81534/)** within your configured RTP boundaries.
* **Instant Teleportation**: With a fully pre-generated world, `isChunkGenerated` will pass instantly, meaning the plugin can locate a safe block and execute the teleport within **1 single tick**.
* **Searching Delay**: If the world is not pre-generated, the plugin will skip ungenerated spots, which can cause the search sequence to take slightly longer (displaying `Searching...` for a few extra ticks) until a previously-generated chunk is randomly selected.

---

## ⚙️ Configuration Setup

### Module Configuration
Enable or disable features inside [config.yml](src/main/resources/config.yml):
```yaml
modules:
  tpa: true
  rtp: true
```

### Cooldown Setup
```yaml
# TPA Cooldown Groups
cooldowns:
  default: 75
  vip1: 45
  vip2: 15

# RTP Settings & Cooldowns
rtp:
  min-range: 1000
  max-range: 5000
  use-global-cooldown: false
  cooldowns:
    default: 120
    vip1: 60
    vip2: 15
```

---

## 📄 License
This project is licensed under the [MIT License](LICENSE).

---
*Developed with excellence for Minecraft Server Operators.*
