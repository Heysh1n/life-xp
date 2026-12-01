<div align="center">

# 🌟 LIFE-XP Challenge

[![Mod Loaders](https://img.shields.io/badge/Mod%20Loaders-Fabric%20%7C%20NeoForge-orange?logo=minecraft&logoColor=white)](https://modrinth.com)
[![Minecraft Versions](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.21.4%20%7C%2026.1%E2%80%9326.3-green?logo=minecraft&logoColor=white)](https://minecraft.net)
[![Mod Version](https://img.shields.io/badge/Version-1.6.4-blue?logo=semver&logoColor=white)](https://github.com/Heysh1n/life-xp/releases)
[![Wiki](https://img.shields.io/badge/Documentation-GitHub%20Wiki-purple?logo=gitbook&logoColor=white)](https://github.com/Heysh1n/life-xp/wiki)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

*Survive, scale, and conquer. Turn your experience points into your most vital survival resource.*

</div>

---

## 📖 What is LIFE-XP Challenge?

**LIFE-XP Challenge** is a hardcore progression and survival overhaul mod for **Minecraft 1.21.1, 1.21.4, and 26.1–26.3**, built on a unified **Architectury + Stonecutter** monorepo supporting both **Fabric** and **NeoForge** with 100% feature parity.

In vanilla Minecraft, experience levels are trivial—used merely for enchanting or anvil repairs, and mostly forgotten after reaching level 30. **LIFE-XP binds your entire physical existence to your XP bar:**

* You begin vulnerable and fragile (starting with as little as **0.5 hearts** in hardcore presets).
* Every single experience level dynamically enhances **15 player attributes** (Health, Speed, Attack Damage, Attack Speed, Toughness, Reach, Mining Speed, and more).
* Your experience functions as an active **Energy Shield**, absorbing incoming attacks before they damage your health via custom alchemy.
* Fishing becomes a **server-authoritative rhythm minigame** where XP is on the line and skill upgrades your catch.
* Combat streaks grant XP multipliers, while deaths impose a configurable **Death XP Tax** that heavily penalizes reckless mistakes.

---

## ✨ Key Features in v1.6.4

| Feature | Description |
| --- | --- |
| **🎵 Rhythm Fishing Minigame** | Server-authoritative 4-lane rhythm fishing (`D F J K`, rebindable) with XP-scaled hit windows, combo multipliers, XP stakes, biome Note Block timbres, and upgraded drops on Perfect catches. |
| **🎚️ Per-World Presets & Singleplayer UI** | Preset selection is stored per world (`LifeXpGlobalData`), enforced automatically on server start, and features a dedicated `SingleplayerPresetScreen` recommending `Vanilla+` alongside the full preset carousel. |
| **$O(1)$ Dynamic Scaling** | 15 player attributes smoothly scale using $O(1)$ piecewise-linear math with level caching. No server freezes, even if you receive thousands of levels at once. |
| **Clumps-Style XP Merging** | Nearby experience orbs dynamically merge to save server TPS while preserving fishing/ore source tags for advancements. |
| **Brewable XP-Shield** | Damage drains XP before health when protected by the custom **XP-Shield Potion** (up to 75% absorption at Level III). |
| **Custom Enchantments** | **Anomaly Angler** (unlocks anomalous fishing treasures: Life Bottle, Dynamic XP Bottle, Shield Core) and **XP Harvester** (bonus XP from crops, ores, and ancient debris). |
| **Graphical HUD & S2C Sync** | 10 XP progress orbs above the hunger bar, color-shifting vanilla level text, dynamic low-XP vignette & ambient ash particles—synchronized with the server's active `maxLevel`. |
| **JEI / EMI Integration** | Full in-game documentation for XP-Shield brewing tiers and utility items directly in your inventory. |
| **Kill Streak Multiplier** | Up to **+100% XP (2x multiplier)** gained from consecutive mob kills (configurable per preset). |

---

## 📦 Installation & Requirements

### System Requirements

* **Minecraft:** `26.3`, `26.2`, `26.1`, `1.21.4`, or `1.21.1`
* **Java:** `Java 25+` for Minecraft `26.x` (`26.1`–`26.3`) · `Java 21+` for Minecraft `1.21.x` (`1.21.1`, `1.21.4`)
* **Mod Loaders:** `Fabric Loader` or `NeoForge`

### Fabric Installation

1. Install **Fabric Loader** matching your target Minecraft version (e.g., `0.19.5` for `26.3`).
2. Place required dependencies into your `.minecraft/mods/` folder:
   * [Architectury API (Fabric)](https://modrinth.com/mod/architectury-api)
   * [Fabric API](https://modrinth.com/mod/fabric-api)
   * [YetAnotherConfigLib (YACL) v3](https://modrinth.com/mod/yacl)
   * *(Optional, Recommended)* [Mod Menu](https://modrinth.com/mod/modmenu), [JEI](https://modrinth.com/mod/jei), or [EMI](https://modrinth.com/mod/emi)
3. Drop `LifeXPChallenge-1.6.4-fabric-<mc_version>.jar` (for example, `LifeXPChallenge-1.6.4-fabric-26.3.jar`) into `mods/`.

### NeoForge Installation

1. Install **NeoForge** matching your target Minecraft version (e.g., `26.3.0.103` for `26.3`).
2. Place required dependencies into your `.minecraft/mods/` folder:
   * [Architectury API (NeoForge)](https://modrinth.com/mod/architectury-api)
   * [YetAnotherConfigLib (YACL) v3](https://modrinth.com/mod/yacl)
   * *(Optional, Recommended)* [JEI](https://modrinth.com/mod/jei) or [EMI](https://modrinth.com/mod/emi)
3. Drop `LifeXPChallenge-1.6.4-neoforge-<mc_version>.jar` (for example, `LifeXPChallenge-1.6.4-neoforge-26.3.jar`) into `mods/`.

---

## 🎣 Rhythm Fishing Minigame

Reeling in a biting bobber launches a live, non-pausing **rhythm minigame** right over the world (keeping the sides of the screen transparent so you can still watch for mobs):

* **4 Lanes & Rebindable Keys:** Notes fall top-to-bottom toward a glowing hit line across 4 lanes (configurable 2–6). Default keys are **`D`, `F`, `J`, `K`** (rebindable via standard Minecraft Controls under *LIFE-XP Rhythm Fishing*). Press **`Esc`** to give up and release the fish.
* **XP-Scaled Hit Windows & Grades:** Hits are judged as **Perfect**, **Good**, or **Miss**. Timing windows start at **±50 ms (Perfect)** / **±110 ms (Good)** at Level 0 and widen linearly as your XP level approaches `maxLevel`.
* **Combo Multiplier & XP as a Stake:**
  * Consecutive hits build a combo that scales your catch XP reward (up to **x2.0** by default, preset-dependent).
  * Every **Miss** deducts XP (never below 0; harsher on hardcore presets, gentler on `Vanilla+` / `BabyMode`).
  * **Outcomes:** **Fail** (fish escapes, no drop), **Success** (pre-rolled catch awarded), **Perfect** (bonus XP + chance for an upgraded bonus treasure drop).
* **Loot-Driven Patterns & Environment Timbres:**
  * Loot is pre-rolled via vanilla fishing loot tables (preserving *Luck of the Sea*, *Lure*, Open Water, and *Anomaly Angler*) and classified into **Junk**, **Common Fish**, **Treasure**, or **Rare Catch**, adjusting BPM, duration (15–30s), note density, syncopation, trap pauses, and mid-track tempo shifts.
  * Uses vanilla Note Block sounds mapped to the fishing environment (`ocean` → `bell`, `river` → `harp`, `swamp` → `bass`, `warm_water` → `flute`, `cave` → `chime`).
* **Server-Authoritative & Multiplayer Safe:**
  * Patterns are generated deterministically from a server-issued seed; the client submits keypresses in a single batch at the end and the server re-simulates and validates timing, cadence, and hit matching before awarding anything.
  * Nearby players see celebratory splash/bubble/note particles and hear a finale chord at the bobber (optional chat announcement for rare catches via `announceRareCatch`).
  * Taking damage aborts the session (`abortOnDamage`, enabled by default) without an extra XP abort penalty. Clients without the mod seamlessly fall back to vanilla fishing.
* **Full YACL Configuration:** All windows, XP stakes, tier patterns, timbres, network tolerances, and a **`allowInCreative`** flag (disabled by default; enables the minigame in Creative/Spectator for testing) are configurable in the **Rhythm Fishing** tab of the YACL settings screen.

---

## 🧬 Core Progression & Mechanics

### Mathematical Scaling Model

Attributes are recalculated dynamically across three anchor points: `startValue` (Lvl 0), `midValue` (Lvl `maxLevel / 2`), and `endValue` (Lvl `maxLevel`):

$$\text{Value}(L) = \begin{cases}  \text{start} + (\text{mid} - \text{start}) \times \frac{L}{\text{maxLevel} / 2}, & 0 \le L \le \frac{\text{maxLevel}}{2} \\  \text{mid} + (\text{end} - \text{mid}) \times \frac{L - \text{maxLevel}/2}{\text{maxLevel}/2}, & \frac{\text{maxLevel}}{2} < L \le \text{maxLevel} \\ \text{end}, & L > \text{maxLevel} \end{cases}$$

### Scaled Attributes

* **Combat:** Max Health (`max_health`), Attack Damage (`attack_damage`), Attack Speed (`attack_speed`), Sweeping Damage Ratio (`sweeping_damage_ratio`).
* **Defense & Agility:** Movement Speed (`movement_speed`), Sneak Speed (`sneaking_speed`), Armor Toughness (`armor_toughness`), Knockback Resistance (`knockback_resistance`), Safe Fall Distance (`safe_fall_distance`).
* **Utility & Survival:** Block Reach (`block_interaction_range`), Entity Reach (`entity_interaction_range`), Mining Speed (`block_break_speed`), Submerged Mining (`submerged_mining_speed`), Underwater Oxygen (`oxygen_bonus`), Fire Burning Duration (`burning_time`).

---

## ⚔️ Combat & Alchemy (XP-Shield)

### 🛡️ Potion-Based XP-Shield

Forget passive shields. Survival requires alchemy. The **XP-Shield** absorbs incoming damage *after* armor calculations by burning your experience points (1:1 ratio).

* **Brewing a Shield Core:** A custom crafting ingredient required to initiate the brewing process.
* **Level I (25% Absorption):** Awkward Potion + Shield Core (Base: 3:00 | Extended: 8:00 with Redstone).
* **Level II (50% Absorption):** Level I + Glowstone Dust (1:30).
* **Level III (75% Absorption):** Level II + Nether Star (1:00).
* *Warning:* If you take fatal damage and run out of XP, the shield breaks and the remaining damage hits your health pool.

---

## 🖥️ Client HUD & Visuals

* **Progress Bubbles:** 10 graphical XP orbs render directly above your hunger bar. Each filled orb represents 10% of your progress toward the server's active `maxLevel` cap (synchronized automatically on join and preset changes).
* **Dynamic XP Tint:** The vanilla experience level number shifts color to reflect your power:
  * **Green:** `< 50%` of cap.
  * **Aquamarine:** `≥ 50%` of cap.
  * **Gold:** `100%` (Maximum power reached).
* **Dynamic Vignette Overlay:** When low on experience (`< 50%` of `maxLevel`), a smooth vignette gradually darkens the edges of the screen, reaching full opacity at 0 XP.
* **Ambient Ash Particles:** At critical XP levels (`< 10%` of cap), dark ash particles (`minecraft:ash`) spawn around the player in a ~1.5-block radius with a 30% chance per client tick.

---

## 🧪 Utility Items & Recipes

### 1. Shield Core (`shield_core`)

* The core catalyst for brewing XP-Shield potions.

### 2. Life Bottle (`life_bottle`)

* Saves all **41 inventory slots** upon death into an invulnerable ground entity (3 durability uses).
* **Void Protection:** Rescues your inventory even if you fall into the End Void.
* Hold **Shift + Right-Click** to unpack equipment directly into their original slots.

### 3. Dynamic XP Bottle (`dynamic_xp_bottle`)

* Hold **Shift + Right-Click** to siphon player XP into the bottle (10% storage tax).
* Press **Right-Click** to instantly reclaim all stored XP.

---

## 🎚️ Difficulty Presets & Per-World Selection

Each world independently tracks whether a preset has been chosen (`WorldPresetChosen` & `WorldPresetName` inside `world/data/lifexp_players.dat`):

* **Singleplayer & Open to LAN (Integrated Server):**
  * When the **world owner (host)** first enters a world without a chosen preset (regardless of whether cheats are enabled), a dedicated unclosable **`SingleplayerPresetScreen`** opens recommending **`Vanilla+`**, with a **Select** button and an **Other Presets** button leading to the full preset carousel (with a **← Back** button).
  * Other players joining over LAN do **not** see the menu and cannot change the world preset.
* **Dedicated Server:**
  * No preset is auto-applied on startup; default config values remain active until an **operator (permission level 2)** joins and chooses a preset from the full `PresetSelectionScreen` carousel. Regular players do not see the menu.
* **Server-Start Enforcement & 72-Hour Lock:**
  * On every subsequent server start (and after `/lifexp reload`), the world's saved preset is re-applied before players join—overwriting preset gameplay values so manual edits to `life_xp_challenge.json` cannot bypass the world's difficulty, while keeping client/local settings (such as `showHudBubbles`, keybindings, and fishing client options) untouched.
  * Once selected via the GUI, preset changes are subject to a **72-hour cooldown lock** (and `/lifexp preset <name>` respects `lockPresetAfterSelection` / `PRESET_TAG`).

| Setting | ☠ `core` | 💚 `vanilla_plus` | 💎 `core_no_streaks` | ⚔️ `purist` | 🔥 `real_hardcore` | 🍼 `baby_mode` |
| --- | --- | --- | --- | --- | --- | --- |
| **Starting Health** | **1.0 HP** (0.5♥) | **6.0 HP** (3♥) | 1.0 HP (0.5♥) | 1.0 HP (0.5♥) | 1.0 HP (0.5♥) | **20.0 HP** (10♥) |
| **Max Health (at cap)** | 32.0 HP (16♥) | 24.0 HP (12♥) | 32.0 HP (16♥) | 32.0 HP (16♥) | 20.0 HP (10♥) | 60.0 HP (30♥) |
| **`maxLevel` Cap** | 1,000 | 500 | 1,000 | 1,000 | 10,000 | 200 |
| **Kill Streaks** | Enabled | Enabled | **Disabled** | **Disabled** | Enabled | Enabled |
| **Death XP Drop Ratio** | 50% | 50% | 50% | **100%** | 20% | 80% |
| **Fishing Miss Penalty** | -8 XP | -3 XP | -8 XP | -10 XP | -15 XP | -1 XP |

---

## 🏗️ Architecture

```text
LIFE-XP-Challenge-Architectury/
├── common/                        # Unified multi-loader core logic (Stonecutter 1.21.1–26.3)
│   ├── client/
│   │   ├── config/                # YACL v3 configuration screen (General, Attributes, Rhythm Fishing)
│   │   ├── fishing/               # FishingMinigameScreen, FishingKeyMappings, FishingSoundPlayer
│   │   ├── gui/                   # SingleplayerPresetScreen & PresetSelectionScreen
│   │   └── hud/                   # LifeXpHudOverlay (XP bubbles & streak HUD)
│   ├── command/                   # /lifexp command suite (preset, reload, status, get/set, top, export)
│   ├── compat/                    # JEI & EMI native integration plugins
│   ├── config/                    # LifeXpConfig, FishingMinigameConfig, LifeXpPresets
│   ├── data/                      # LifeXpGlobalData (per-world preset state & dual-key player storage)
│   ├── effect/                    # Custom MobEffects (XP-Shield)
│   ├── fishing/                   # FishingMinigameService, PatternGenerator, Validator, CatchTier, Timbre
│   ├── item/                      # LifeBottleItem, DynamicXpBottleItem, ShieldCoreItem
│   ├── loot/                      # AnomalyAnglerCondition & custom loot functions
│   ├── mixin/                     # FishingHook, XP orbs, damage shield, HUD tint, anvil, brewing
│   ├── network/                   # Architectury S2C/C2S payloads (presets, streaks, config sync, fishing)
│   └── service/                   # AttributeService, PresetManager, KillStreak, XpShield, Milestones, etc.
├── fabric/                        # Fabric Loader entrypoints & ModMenu integration
├── neoforge/                      # NeoForge entrypoints & IConfigScreenFactory
└── versions/                      # Per-MC-version Gradle properties (1.21.1, 1.21.4, 26.1, 26.2, 26.3)
```

---

## 📚 Documentation

For technical documentation, build architecture, mixin pipelines, and math references, see [docs/BUILD_ARCHITECTURE.md](docs/BUILD_ARCHITECTURE.md) and the **[GitHub Wiki](https://github.com/Heysh1n/life-xp/wiki)**!

---

## 📜 License

[MIT](LICENSE) — © 2026 [Heysh1n](https://github.com/Heysh1n)

<p align="center">
Made with ❤️ by Heysh1n
</p>
