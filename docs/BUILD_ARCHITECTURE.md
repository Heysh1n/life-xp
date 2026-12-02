# Build Architecture: LIFE-XP Challenge (Stonecutter + Architectury)

**Tags:** `#MinecraftModding`, `#Gradle`, `#Stonecutter`, `#Architectury`, `#Java_Toolchain`, `#MultiVersion`

---

## 1. Architecture Overview

The project uses a monorepo structure with a shared source codebase to support multiple Minecraft versions (**1.21.1, 1.21.4, 26.1, 26.2, 26.3**) and two primary platforms (**Fabric** and **NeoForge**) with 100% feature parity.

Version control, dependency configuration, and conditional compilation are handled through **Stonecutter v0.5.1** and the **Architectury Plugin/Loom**:
* **Shared source code (Single Source of Truth):** `common/src/main/java`.
* **Platform-specific code:** `fabric/` and `neoforge/`.
* **Version property management:** isolated in `versions/<version>/gradle.properties`.
* **Comment preprocessing:** custom preprocessor `gradle/stonecutter-processor.gradle`, supporting comparison operators (`>=`, `<=`, `>`, `<`, `==`, `!=`) and logical operators (`&&`, `||`).

---

## 2. Dynamic Java Toolchain

The Gradle build environment automatically configures the Java Toolchain and the `--release` compiler flag based on the target Minecraft version:
* **Java 21:** `1.21.x` branch (`1.21.1`, `1.21.4`).
* **Java 25:** `26.x` branch (`26.1`, `26.2`, `26.3`).

The target version is determined during Gradle configuration:
```groovy
def mcVersion = rootProject.findProperty("minecraft_version") ?: ""
def targetJavaVersion = mcVersion.startsWith("26.") ? 25 : 21

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(targetJavaVersion)
    }
}
tasks.withType(JavaCompile).configureEach {
    options.release = targetJavaVersion
}
```

---

## 3. Matrix Build Pipeline and CLI Commands

### 3.1. Primary Developer Commands

| Command | Description |
|---|---|
| `./gradlew build` | Runs an automatic **multi-build for all five versions in sequence** and produces a final console report. |
| `./gradlew -to <version>` | Switches the IDE workspace and active context to the specified version (for example, `./gradlew -to 1.21.1`). |
| `./gradlew to <version>` | Alternative syntax for switching versions (for example, `./gradlew to 26.2`). |
| `./gradlew -PsingleBuild=true build` | Builds artifacts **only for the currently active version**. |

### 3.2. Multi-Build Logic (`runMultiBuild`)
1. The builder switches project properties sequentially using `to <ver>`.
2. It compiles the project with the appropriate Java Toolchain.
3. It applies the correct Loom mappings:
   - For obfuscated versions (`1.21.x`): `apply plugin: "dev.architectury.loom"`, `mappings loom.officialMojangMappings()`, `remapJar`.
   - For unobfuscated versions (`26.x`): `apply plugin: "dev.architectury.loom-no-remap"`, `shadowJar`.
4. **Artifact Export and Routing:**
   Completed `.jar` files are automatically renamed and stored using the following pattern:
   ```text
   releases/<minecraft_version>/<platform>/LifeXPChallenge-<mod_version>-<platform>-<minecraft_version>.jar
   ```
5. **Fault Tolerance:** Failure to build one version does not stop the remaining builds; a final status table is displayed at the end (`[✓] SUCCESS` / `[✗] ERROR`).
6. **Environment Restoration:** After the build cycle completes, the workspace is restored to the originally active version.

---

## 4. Mojang API Migration Map and Known Differences

When writing shared code with the Stonecutter `//? if` preprocessor, account for the following major API differences between `1.21.x` and `26.x`:

| API Aspect | 1.21.1 | 1.21.4 | 26.x (26.1 / 26.2 / 26.3) |
|---|---|---|---|
| **Identifiers** | `ResourceLocation` | `ResourceLocation` | `Identifier` (`Identifier` replaces `ResourceLocation` in 26.x) |
| **Item use interaction (`use`)** | `InteractionResultHolder<ItemStack>` | `InteractionResult` | `InteractionResult` |
| **Use animation** | `UseAnim` | `ItemUseAnimation` | `ItemUseAnimation` |
| **Tooltips (`appendHoverText`)** | `(ItemStack, TooltipContext, List<Component>, TooltipFlag)` | `(ItemStack, TooltipContext, List<Component>, TooltipFlag)` | `(ItemStack, TooltipContext, TooltipDisplay, Consumer<Component>, TooltipFlag)` |
| **Shift key held** | `Screen.hasShiftDown()` | `Screen.hasShiftDown()` | `Minecraft.getInstance().hasShiftDown()` |
| **World height** | `level.getMinBuildHeight()` | `level.getMinY()` | `level.getMinY()` |
| **GameRules** | `level.getGameRules().getBoolean(...)` | `serverLevel.getGameRules().getBoolean(...)` | `serverLevel.getGameRules().get(GameRules.KEEP_INVENTORY)` |
| **Chat message delivery** | `player.displayClientMessage(..., false)` | `player.displayClientMessage(..., false)` | `player.sendSystemMessage(...)` |
| **GUI vignette rendering** | `RenderSystem.enableBlend()` + `guiGraphics.blit(...)` | `guiGraphics.blit(RenderType::guiTextured, ...)` | `guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ...)` |
| **LootContext parameters** | `context.getParamOrNull(...)` | `context.getOptionalParameter(...)` | `getOptionalParameter` (26.1/26.2), `getOptional` (>= 26.3) |
| **Loot Type / Codec** | `getType()` (`LootItemConditionType`) | `getType()` (`LootItemConditionType`) | `codec()` (`MapCodec`) |
| **Architectury RIGHT_CLICK_BLOCK** | Returns `EventResult` | Returns `InteractionResult` (`.asMinecraft()`) | Returns `EventResult` |

---

## 5. Stonecutter Preprocessor Rules

1. **No nested conditions:** Stonecutter and the built-in parser process code line by line. Nested `//? if` blocks break comment boundaries. Any variant calls must be implemented in separate, flat helper methods (`isShiftDown()`, `getLootParam()`, `renderVignette()`).
2. **Logical operators supported:** Conditions such as `//? if >= 1.21.4 && < 26.3 {` are supported by the updated `StonecutterProcessor.evalCondition` handler.
3. **Strict branch independence:** Every comment branch (`/* ... */`) must be syntactically valid for its target Java/Minecraft version.
