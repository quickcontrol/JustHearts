# JustHearts - will make it more interesting!

![Скриншот](https://cdn.modrinth.com/data/JVwJk9JU/images/4bef1aec8cf1987179ea2c929b829413b4ce9d45.gif)

---

### 🧾 Description
**JustHearts** is a lightweight Paper/Spigot plugin that rewards players with extra **hearts (HP)** for leveling up.  
It includes **permanent heart storage**, **configurable effects**, and an optimized caching system.

---

### ⚙️ Features
- Gain hearts for player XP levels
- PvP Steal hearts mechanics
- Permanent and cached heart data
- Custom sounds and particles for heart changes
- Lightweight and performance-optimized
- Simple configuration (`config.yml`)
- Supports Paper, Purpur, Bukkit and Spigot 1.20.5+

---

### 📜 Commands
- `/justhearts add <player> <amount>` → Adds hearts to a player
- `/justhearts remove <player> <amount>` → Removes hearts from a player
- `/justhearts info <player>` → Shows permanent hearts, level bonus, and total HP
- `/justhearts checkup` → Forces update hearts and level bonuses for all online players
- `/justhearts reload` → Reloads the plugin configuration

---

### 🔑 Permissions
- `justhearts.info` → Allows using `/justhearts info <player>` (default: op)
- `justhearts.checkup` → Allows using `/justhearts checkup` (default: op)
- `justhearts.*` → Full access to `/justhearts` commands

---

### 🛠 Configuration
All settings are configurable in `config.yml`:

- **max-hearts** → Maximum hearts a player can have
- **level-hearts** → Level-based bonus hearts
- **pvp-steal** → PvP steal mechanics (enabled, amount, chance, feedback)
- **sounds & particles** → Visual and sound effects for gain/lose events
- **autosave** → Enable/disable automatic saving of `data.yml` and interval in minutes

---

![GitHub release (latest by date)](https://img.shields.io/github/v/release/quickcontrol/JustHearts?style=for-the-badge)
![Minecraft Version](https://img.shields.io/badge/Minecraft-1.20.5%2B-green?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-21-orange?style=for-the-badge)
[![Buy me a Ko-fi](https://img.shields.io/badge/Ko--fi-☕-ff5e5e?styl)]()
