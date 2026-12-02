<div align="center">

# 🌟 LIFE-XP Challenge

[![Mod Version](https://img.shields.io/badge/Version-1.6.4-blue?logo=semver&logoColor=white)](https://github.com/Heysh1n/life-xp/releases)
[![Minecraft Versions](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.21.4%20%7C%2026.1%E2%80%9326.3-green?logo=minecraft&logoColor=white)](https://minecraft.net)
[![Mod Loaders](https://img.shields.io/badge/Mod%20Loaders-Fabric%20%7C%20NeoForge-orange?logo=minecraft&logoColor=white)](https://modrinth.com)

[![Wiki](https://img.shields.io/badge/Wikipedia%20(EN)-purple?logo=gitbook&logoColor=white)](https://github.com/Heysh1n/life-xp/wiki)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

🌐 **Language:** [English](README.md) | [Русский](README.ru.md) | [Türkçe](README.tr.md)

*Survive, scale, and conquer. Turn your experience points into your most vital survival resource.*

</div>

---

## 📖 What is LIFE-XP Challenge?

**LIFE-XP Challenge** is a hardcore progression and survival overhaul mod for **Minecraft 1.21.1, 1.21.4, 26.1, 26.2, and 26.3**, built on a unified **Architectury API + Stonecutter** monorepo supporting both **Fabric** and **NeoForge** with 100% feature parity.

In vanilla Minecraft, experience levels are mostly spent on enchanting and forgotten after level 30. **LIFE-XP binds your entire physical existence to your XP bar:**

* You start fragile (as low as **0.5 hearts** in hardcore presets) and grow steadily stronger with every level.
* Every experience level dynamically scales **15 player attributes** (Health, Speed, Attack Damage, Attack Speed, Toughness, Reach, Mining Speed, and more).
* Your XP doubles as an active **Energy Shield** through custom alchemy, absorbing incoming damage before it reaches your health.
* Fishing becomes a **server-authoritative multi-mode rhythm minigame** where skill multiplies your XP and upgrades your catch.
* Combat streaks boost XP gains up to **2x**, while deaths enforce a configurable **Death XP Tax**.

---

## ✨ Key Features in v1.6.4

| Feature | Description |
| --- | --- |
| **🎵 Rhythm Fishing Minigames** | Three server-authoritative modes (**Piano**, **osu! Circles**, and optional **Dance Duel**) with dynamic `0–100%` split-anchor distribution (global & per-tier), XP-scaled hit windows, combo multipliers, XP stakes, and upgraded Perfect drops. |
| **🎚️ World-Bound Presets & Singleplayer UI** | Per-world preset storage in `LifeXpGlobalData`, automatic enforcement on server start, `SingleplayerPresetScreen` recommending `Vanilla+`, and strict host/OP protection in `PresetManager`. |
| **🔗 Dual-Key Identity Linking** | `LifeXpGlobalData` maps player progression simultaneously by **UUID** and **username**, preventing data loss across hybrid/offline servers (e.g., Ely.by) and official username changes. |
| **$O(1)$ Dynamic Scaling** | 15 player attributes scale smoothly via $O(1)$ piecewise-linear interpolation with level caching—zero server lag even when gaining thousands of levels at once. |
| **Clumps-Style XP Merging** | Nearby experience orbs dynamically merge to protect TPS while preserving fishing/ore source tags for advancements. |
| **Brewable XP-Shield** | Damage drains XP before health while protected by the **XP-Shield Potion** (25% / 50% / 75% absorption across Levels I–III). |
| **Custom Enchantments** | **Anomaly Angler** (unlocks rare anomalous fishing treasures: Life Bottle, Dynamic XP Bottle, Shield Core) and **XP Harvester** (bonus XP from crops, ores, and ancient debris). |
| **Graphical HUD & S2C Sync** | 10 XP progress orbs above the hunger bar, color-shifting level readout, dynamic low-XP vignette, and ambient ash particles synchronized to the server's active `maxLevel`. |
| **JEI / EMI Integration** | Native in-game recipe and usage panels for XP-Shield brewing tiers and utility items. |
| **Kill Streak Multiplier** | Up to **+100% XP (2x multiplier)** from consecutive mob kills (configurable per preset). |

---

## 📸 Showcase

<table>
  <tr>
    <td align="center" width="50%">
      <img src=".github/media/fishing-osu.gif" alt="Rhythm Fishing: osu! Hit Circles mode" width="100%" /><br />
      <sub><b>Rhythm Fishing:</b> osu! Hit Circles mode</sub>
    </td>
    <td align="center" width="50%">
      <img src=".github/media/mining-vein.gif" alt="XP Harvester: Ore Vein Mining" width="100%" /><br />
      <sub><b>XP Harvester:</b> Ore Vein Mining</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src=".github/media/ui-preset-select.png" alt="World-Bound Preset Selection Screen" width="100%" /><br />
      <sub><b>World-Bound Presets:</b> First-Join Selection Screen</sub>
    </td>
    <td align="center" width="50%">
      <img src=".github/media/ui-config-anchors.png" alt="YACL Config: Dynamic Mode Anchors (0–100%)" width="100%" /><br />
      <sub><b>YACL Config:</b> Dynamic Mode Anchors (0–100%)</sub>
    </td>
  </tr>
</table>

<p align="center">
  📸 View all screenshots &amp; GIFs in the full <b><a href="https://github.com/Heysh1n/life-xp/wiki/Showcase-&amp;-Gallery">Showcase &amp; Gallery</a></b> on the GitHub Wiki.
</p>

---

## 📦 Installation & Requirements

### Supported Versions & Requirements

* **Minecraft Versions:** `1.21.1`, `1.21.4`, `26.1`, `26.2`, `26.3`
* **Mod Loaders:** `Fabric` and `NeoForge`
* **Java:** `Java 25+` for Minecraft `26.1`–`26.3` · `Java 21+` for Minecraft `1.21.1` / `1.21.4`

### Fabric Installation

1. Install **Fabric Loader** matching your target Minecraft version.
2. Place required dependencies into `.minecraft/mods/`:
   * [Architectury API (Fabric)](https://modrinth.com/mod/architectury-api)
   * [Fabric API](https://modrinth.com/mod/fabric-api)
   * [YetAnotherConfigLib (YACL) v3](https://modrinth.com/mod/yacl)
   * *(Optional, Recommended)* [Mod Menu](https://modrinth.com/mod/modmenu), [JEI](https://modrinth.com/mod/jei), or [EMI](https://modrinth.com/mod/emi)
3. Drop the mod JAR into `.minecraft/mods/`.

### NeoForge Installation

1. Install **NeoForge** matching your target Minecraft version.
2. Place required dependencies into `.minecraft/mods/`:
   * [Architectury API (NeoForge)](https://modrinth.com/mod/architectury-api)
   * [YetAnotherConfigLib (YACL) v3](https://modrinth.com/mod/yacl)
   * *(Optional, Recommended)* [JEI](https://modrinth.com/mod/jei) or [EMI](https://modrinth.com/mod/emi)
3. Drop the mod JAR into `.minecraft/mods/`.

---

## 🛠️ Building from Source

The project uses a unified **Stonecutter + Architectury Loom** multi-version build pipeline. Gradle automatically selects **Java 21** for `1.21.x` and **Java 25** for `26.x`.

```bash
# Build all 5 Minecraft versions (Fabric & NeoForge) in sequence
./gradlew build

# Switch the active Stonecutter workspace to a specific Minecraft version
./gradlew -to 26.3

# Build artifacts only for the currently active version
./gradlew -PsingleBuild=true build
```

Built JARs are exported to `releases/<minecraft_version>/<platform>/`. See [docs/BUILD_ARCHITECTURE.md](docs/BUILD_ARCHITECTURE.md) for full pipeline details and Mojang API migration notes.

---

## 🎣 Rhythm Fishing Minigames

Reeling in a biting bobber (or automatically on bite when `autoStartOnBite` is enabled) launches a live, non-pausing **rhythm minigame** over the world so you can still watch your surroundings.

### Modes Overview

| Mode | ID | Default Weight | Controls | Highlights |
| --- | --- | :---: | --- | --- |
| **Piano** | `piano` | **65** *(Active)* | `D`, `F`, `J`, `K` *(rebindable, 2–6 lanes)* | Classic top-to-bottom falling note bubbles toward a glowing hit line. |
| **osu! Circles** | `osu_circles` | **35** *(Active)* | Mouse hover + `LMB`/`RMB`, `Z`/`X`, or optional `D`/`F` | Deterministic **Hit Circles** with shrinking *approach* circles, combo-group numbering, *follow points*, and cursor window containment. |
| **Dance Duel** | `duel` | **0** *(Disabled by default)* | Arrow keys *(rebindable)* | Optional 4-direction parry & feint mode featuring translucent screen-edge glow bands, classic center rings (`legacyRings = true` by default), colorblind mode, and visual offset calibration. |

### Key Mechanics & Configuration

* **Default Active Pair:** **Piano + osu! Circles (`65% / 35%`)** are enabled out of the box; **Dance Duel** remains fully available as an optional mode (`duel.enabled = false`, `legacyRings = true` by default).
* **Dynamic Mode Distribution Anchors (0–100%):** Mode selection chances (`Piano` / `osu! Circles` / `Dance Duel`) are configured in the **Rhythm Fishing** tab (for both global and per-tier overrides across **Junk**, **Common Fish**, **Treasure**, and **Rare Catch**). Toggling `osu! Circles` or `Dance Duel` on the **Modes: osu! & Duel** tab dynamically adds or hides anchors in real time:
  * **No extra modes enabled:** No anchor sliders are shown (`100% Piano`).
  * **1 extra mode enabled (`osu! Circles` or `Dance Duel`):** Displays **1 split anchor** on the `0–100%` scale (default: `65% Piano / 35% osu!`; setting `0%` guarantees the extra mode with zero fallback to Piano).
  * **Both extra modes enabled:** Displays **2 linked anchors** (`0 <= split1 <= split2 <= 100`) dividing the `0–100%` scale across Piano (`0..split1`), osu! Circles (`split1..split2`), and Dance Duel (`split2..100`).
* **Start Countdown, Auto-Start & Junk Skip:**
  * Configurable pre-start countdown (`3 → 2 → 1 → GO!`, default `3s`) prevents accidental misses on catch.
  * Optional `autoStartOnBite` starts the session immediately when a fish bites.
  * The **Junk** tier has the minigame **disabled by default**—pre-rolled junk loot is awarded instantly like vanilla without rerolling loot tables.
* **XP-Scaled Hit Windows & Stakes:**
  * Timing windows scale with your XP level (default Level 0: **±50 ms Perfect** / **±110 ms Good**).
  * Combos boost catch XP up to **2.0x**; misses deduct XP (never below 0); **Perfect** outcomes grant bonus XP and can upgrade drops with bonus treasure.
* **Server-Authoritative & Multiplayer Safe:**
  * Loot is pre-rolled via vanilla fishing loot tables (preserving *Luck of the Sea*, *Lure*, Open Water, and *Anomaly Angler*), and environment-mapped Note Block timbres play (`ocean` → `bell`, `river` → `harp`, `swamp` → `bass`, `warm_water` → `flute`, `cave` → `chime`).
  * Patterns are deterministic from a server seed; the server re-simulates and validates batched inputs, freezes the bobber with a soft water grace check, aborts safely on damage (`abortOnDamage`), and falls back cleanly to vanilla fishing for clients without the mod.
  * Configured across two dedicated YACL v3 tabs: **Rhythm Fishing** (general settings, dynamic `0–100%` mode distribution anchors, hit windows, rewards, timbres, and per-tier patterns) and **Modes: osu! & Duel** (mode toggles and per-mode gameplay/visual settings).

---

## 🎚️ World-Bound Presets, Singleplayer Screen & Identity Linking

### World-Bound Presets & Singleplayer UI

Each world stores its own preset state (`WorldPresetChosen` and `WorldPresetName`) inside `world/data/lifexp_players.dat` via `LifeXpGlobalData`:

* **Singleplayer & Open to LAN (Integrated Server):** On first entry into a world without a chosen preset, the **world owner (host)**—regardless of cheat settings—is shown the dedicated **`SingleplayerPresetScreen`** recommending **`Vanilla+`**, with a quick **Select** action and an **Other Presets** button opening the full preset carousel. Other LAN guests cannot alter the world preset.
* **Dedicated Server:** Default config values remain active until an **operator (permission level 2)** joins and picks a preset via `PresetSelectionScreen`. All authorization checks are enforced server-side in `PresetManager`.
* **Server-Start Enforcement & Cooldown Lock:** On every server start and `/lifexp reload`, `PresetManager.enforceWorldPreset` re-applies the world's bound preset over gameplay balance fields (preventing manual JSON tampering) while leaving client/local preferences untouched. GUI preset changes enforce a **72-hour cooldown lock**.

| Setting | ☠ `core` | 💚 `vanilla_plus` | 💎 `core_no_streaks` | ⚔️ `purist` | 🔥 `real_hardcore` | 🍼 `baby_mode` |
| --- | --- | --- | --- | --- | --- | --- |
| **Starting Health** | **1.0 HP** (0.5♥) | **6.0 HP** (3♥) | 1.0 HP (0.5♥) | 1.0 HP (0.5♥) | 1.0 HP (0.5♥) | **20.0 HP** (10♥) |
| **Max Health (at cap)** | 32.0 HP (16♥) | 24.0 HP (12♥) | 32.0 HP (16♥) | 32.0 HP (16♥) | 20.0 HP (10♥) | 60.0 HP (30♥) |
| **`maxLevel` Cap** | 1,000 | 500 | 1,000 | 1,000 | 10,000 | 200 |
| **Kill Streaks** | Enabled | Enabled | **Disabled** | **Disabled** | Enabled | Enabled |
| **Death XP Drop Ratio** | 50% | 50% | 50% | **100%** | 20% | 80% |
| **Fishing Miss Penalty** | -8 XP | -3 XP | -8 XP | -10 XP | -15 XP | -1 XP |

### Dual-Key Identity Linking (`LifeXpGlobalData`)

Player progression data is indexed using **Dual-Key Identity Linking** (linking each internal account to both **UUID** and lowercased **username**). If a player changes their Mojang username or plays across hybrid/offline authentication providers (such as Ely.by) where UUIDs differ, their LIFE-XP progression, milestones, and records seamlessly stay linked without data loss.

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

## ⚔️ Combat, Alchemy & Utility Items

### 🛡️ Brewable XP-Shield

The **XP-Shield** absorbs incoming damage *after* armor calculations by burning experience points (1:1 ratio):

* **Level I (25% Absorption):** Awkward Potion + **Shield Core** (3:00 base / 8:00 with Redstone).
* **Level II (50% Absorption):** Level I + Glowstone Dust (1:30).
* **Level III (75% Absorption):** Level II + Nether Star (1:00).

### 🧪 Utility Items

* **Shield Core (`shield_core`):** Custom brewing catalyst for XP-Shield potions.
* **Life Bottle (`life_bottle`):** Preserves all **41 inventory slots** on death in an invulnerable ground entity (3 durability uses, Void protection; **Shift + Right-Click** unpacks directly into original slots).
* **Dynamic XP Bottle (`dynamic_xp_bottle`):** **Shift + Right-Click** stores player XP (10% storage tax); **Right-Click** reclaims all stored XP instantly.

### 🖥️ Client HUD & Visuals

* **Progress Bubbles:** 10 graphical XP orbs above the hunger bar (each orb = 10% toward the server's `maxLevel`).
* **Dynamic XP Tint:** Vanilla XP level readout shifts from **Green** (`< 50%`) to **Aquamarine** (`≥ 50%`) to **Gold** (`100%`).
* **Low-XP Vignette & Ash:** Smooth screen vignette below `50%` of `maxLevel`, plus ambient `minecraft:ash` particles below `10%`.

---

## 🏗️ Architecture & Project Structure

```text
LIFE-XP-Challenge-Architectury/
├── .github/media/                 # Showcase GIFs, UI screenshots & item/recipe media
├── common/src/main/java/com/hs1n/lifeXp_challenge/
│   ├── client/
│   │   ├── config/                # 5 YACL v3 tabs: LifeXpConfigScreen (live rebuild), ConfigPresetsGeneralTab,
│   │   │                          # ConfigAttributesTab, ConfigFishingTab (dynamic 0–100% anchors), ConfigFishingDuelTab
│   │   ├── fishing/               # FishingDrawCanvas, FishingCommonWidgets, ClientFishingScreenFactory,
│   │   │   │                      # ActiveFishingScreen, FishingMinigameScreen, OsuFishingScreen
│   │   │   │                      # (cursor clamping via GLFW < 26.3 / SDL3 org.lwjgl.sdl >= 26.3),
│   │   │   │                      # DuelFishingScreen, FishingKeyMappings, FishingSoundPlayer
│   │   │   ├── piano/             # PianoBoardRenderer
│   │   │   ├── osu/               # OsuArenaRenderer, OsuSessionController, OsuPalette, OsuVisualConfigSnapshot
│   │   │   └── duel/              # DuelEdgeBandRenderer, DuelEffectsRenderer, DuelHudRenderer,
│   │   │                          # DuelSessionController, DuelVisualSchedule, DuelPalette, DuelVisualConfigSnapshot
│   │   ├── gui/                   # SingleplayerPresetScreen & PresetSelectionScreen
│   │   └── hud/                   # LifeXpHudOverlay (XP bubbles & streak HUD)
│   ├── command/                   # /lifexp command suite (preset, reload, status, get/set, top, export)
│   ├── compat/                    # JEI & EMI native integration plugins
│   ├── config/                    # LifeXpConfig, FishingMinigameConfig, LifeXpPresets, AttributeConfigNode
│   │   └── fishing/               # FishingConfigCodec (v1–v5), FishingConfigDefaults,
│   │                              # DuelSectionConfig, OsuSectionConfig
│   ├── data/                      # LifeXpGlobalData (world-bound preset & Dual-Key Identity Linking)
│   ├── effect/                    # Custom MobEffects (XP-Shield)
│   ├── fishing/                   # FishingMinigameService, FishingModeRegistry, FishingModeHandler,
│   │   │                          # PianoModeHandler, DuelModeHandler, OsuModeHandler,
│   │   │                          # FishingPatternGenerator, DuelPatternGenerator, OsuPatternGenerator,
│   │   │                          # FishingMinigameValidator, FishingCatchTier, FishingSoundTimbre
│   │   └── session/               # FishingSession, FishingLootHelper, FishingEffectsHelper,
│   │                              # FishingRewardDistributor, FishingSessionTickValidator
│   ├── item/                      # LifeBottleItem, DynamicXpBottleItem, ShieldCoreItem
│   ├── loot/                      # AnomalyAnglerCondition & custom loot functions
│   ├── mixin/                     # FishingHook, XP orbs, damage shield, HUD tint, anvil, brewing
│   ├── network/                   # Architectury S2C/C2S payloads (presets, streaks, config sync, fishing)
│   └── service/                   # PresetManager, StoryEventManager, XpHarvesterService, OreVeinMinerService,
│                                  # DeathTaxService, KillStreakService, AttributeService, XpShieldService, etc.
├── docs/                          # Build architecture & Mojang API migration reference
├── fabric/                        # Fabric Loader entrypoints & Mod Menu integration
├── neoforge/                      # NeoForge entrypoints & IConfigScreenFactory
└── versions/                      # Stonecutter version properties (1.21.1, 1.21.4, 26.1, 26.2, 26.3)
```

---

## 📚 Documentation

Explore the full documentation on the **[GitHub Wiki](https://github.com/Heysh1n/life-xp/wiki)**:

* **[Wiki Home](https://github.com/Heysh1n/life-xp/wiki)** — Overview, installation, quick reference, and FAQ
* **[Showcase & Gallery](https://github.com/Heysh1n/life-xp/wiki/Showcase-&-Gallery)** — Full gallery of gameplay GIFs and UI screenshots
* **[Mechanics & Combat](https://github.com/Heysh1n/life-xp/wiki/Mechanics-&-Combat)** — Attribute scaling math, Rhythm Fishing, XP-Shield alchemy, Kill Streaks, Smart Death Tax, and HUD
* **[Items & Artifacts](https://github.com/Heysh1n/life-xp/wiki/Items-&-Artifacts)** — Shield Core, Life Bottle, and Dynamic XP Bottle recipes & mechanics
* **[Configuration & Presets](https://github.com/Heysh1n/life-xp/wiki/Configuration-&-Presets)** — World-bound presets, first-join UI, YACL settings, and JSON schema
* **[Developer Internals](https://github.com/Heysh1n/life-xp/wiki/Developer-Internals)** — Multi-loader architecture, mixin pipeline, networking, and rhythm fishing internals
* **[Build Architecture](docs/BUILD_ARCHITECTURE.md)** — Stonecutter matrix build pipeline and Mojang API migration map

---

## 📜 License

[MIT](LICENSE) — © 2026 [Heysh1n](https://github.com/Heysh1n)

<p align="center">
Made with ❤️ by Heysh1n
</p>
