package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;
import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
//? if >= 26.1 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
//?}

/**
 * Настраиваемые клавиши для ритм-рыбалки:
 * - PIANO: 4 дорожки (по умолчанию D, F, J, K; расширяются до 6 через конфиг);
 * - DUEL: 4 направления (по умолчанию стрелки ВЛЕВО, ВВЕРХ, ВНИЗ, ВПРАВО; всегда 4 направления).
 */
public final class FishingKeyMappings {

    private static final String CATEGORY_KEY = "key.category." + LifeXpChallenge.MOD_ID + ".fishing";
    private static final String[] DUEL_DIR_IDS = {"left", "up", "down", "right"};
    private static final String[] DUEL_ARROW_GLYPHS = {"←", "↑", "↓", "→"};

    private static KeyMapping[] laneKeys;
    private static KeyMapping[] duelKeys;
    private static boolean registered = false;

    private FishingKeyMappings() {}

    private static InputConstants.Type keyboardType() {
//? if >= 26.3 {
        /*return InputConstants.Type.KEYBOARD;*/
//?} else {
      return InputConstants.Type.KEYSYM;
//?}
    }

    public static void register() {
        if (registered) return;
        registered = true;

        int[] pianoDefaults = {
                InputConstants.KEY_D,
                InputConstants.KEY_F,
                InputConstants.KEY_J,
                InputConstants.KEY_K
        };

        int[] duelDefaults = {
                InputConstants.KEY_LEFT,
                InputConstants.KEY_UP,
                InputConstants.KEY_DOWN,
                InputConstants.KEY_RIGHT
        };

//? if >= 26.1 {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, "fishing"));
//?}

        laneKeys = new KeyMapping[pianoDefaults.length];
        for (int i = 0; i < pianoDefaults.length; i++) {
            String keyId = "key." + LifeXpChallenge.MOD_ID + ".fishing_lane_" + (i + 1);
//? if >= 26.1 {
            laneKeys[i] = new KeyMapping(keyId, pianoDefaults[i], category);
//?} else {
          /*laneKeys[i] = new KeyMapping(keyId, pianoDefaults[i], CATEGORY_KEY);*/
//?}
            KeyMappingRegistry.register(laneKeys[i]);
        }

        duelKeys = new KeyMapping[duelDefaults.length];
        for (int i = 0; i < duelDefaults.length; i++) {
            String keyId = "key." + LifeXpChallenge.MOD_ID + ".fishing_duel_" + DUEL_DIR_IDS[i];
//? if >= 26.1 {
            duelKeys[i] = new KeyMapping(keyId, duelDefaults[i], category);
//?} else {
          /*duelKeys[i] = new KeyMapping(keyId, duelDefaults[i], CATEGORY_KEY);*/
//?}
            KeyMappingRegistry.register(duelKeys[i]);
        }
    }

    private static InputConstants.Key parseConfigKey(String keyName) {
        try {
            return InputConstants.getKey(keyName);
        } catch (IllegalArgumentException ignored) {
            return InputConstants.UNKNOWN;
        }
    }

//? if >= 26.1 {
    public static int resolveLaneForKey(KeyEvent event, int laneCount) {
        if (laneKeys != null) {
            int check = Math.min(laneCount, laneKeys.length);
            for (int i = 0; i < check; i++) {
                if (laneKeys[i] != null && laneKeys[i].matches(event)) {
                    return i;
                }
            }
        }
        int keyCode = event.key();
        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        int startIdx = (laneKeys != null) ? laneKeys.length : 0;
        for (int i = startIdx; i < laneCount; i++) {
            if (fcfg.getLaneKeyCode(i) == keyCode) {
                return i;
            }
        }
        return -1;
    }

    public static int resolveDuelDirectionForKey(KeyEvent event) {
        if (duelKeys != null) {
            for (int i = 0; i < DuelPatternGenerator.DIRECTION_COUNT; i++) {
                if (duelKeys[i] != null && !duelKeys[i].isUnbound() && duelKeys[i].matches(event)) {
                    return i;
                }
            }
        }
        // Фолбэк на конфиг (если бинд в настройках отвязан или переопределён через JSON/YACL)
        InputConstants.Key pressed = InputConstants.getKey(event);
        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        for (int i = 0; i < DuelPatternGenerator.DIRECTION_COUNT; i++) {
            if (duelKeys != null && duelKeys[i] != null && !duelKeys[i].isUnbound() && !duelKeys[i].isDefault()) {
                continue;
            }
            InputConstants.Key cfgKey = parseConfigKey(fcfg.getDuelKeyName(i));
            if (cfgKey != InputConstants.UNKNOWN && cfgKey.equals(pressed)) {
                return i;
            }
        }
        return -1;
    }
//?} else {
  /*public static int resolveLaneForKey(int keyCode, int scanCode, int laneCount) {
        if (laneKeys != null) {
            int check = Math.min(laneCount, laneKeys.length);
            for (int i = 0; i < check; i++) {
                if (laneKeys[i] != null && laneKeys[i].matches(keyCode, scanCode)) {
                    return i;
                }
            }
        }
        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        int startIdx = (laneKeys != null) ? laneKeys.length : 0;
        for (int i = startIdx; i < laneCount; i++) {
            if (fcfg.getLaneKeyCode(i) == keyCode) {
                return i;
            }
        }
        return -1;
    }

    public static int resolveDuelDirectionForKey(int keyCode, int scanCode) {
        if (duelKeys != null) {
            for (int i = 0; i < DuelPatternGenerator.DIRECTION_COUNT; i++) {
                if (duelKeys[i] != null && !duelKeys[i].isUnbound() && duelKeys[i].matches(keyCode, scanCode)) {
                    return i;
                }
            }
        }
        InputConstants.Key pressed = InputConstants.getKey(keyCode, scanCode);
        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        for (int i = 0; i < DuelPatternGenerator.DIRECTION_COUNT; i++) {
            if (duelKeys != null && duelKeys[i] != null && !duelKeys[i].isUnbound() && !duelKeys[i].isDefault()) {
                continue;
            }
            InputConstants.Key cfgKey = parseConfigKey(fcfg.getDuelKeyName(i));
            if (cfgKey != InputConstants.UNKNOWN && cfgKey.equals(pressed)) {
                return i;
            }
        }
        return -1;
    }*/
//?}

    public static String getLaneKeyLabel(int lane) {
        if (laneKeys != null && lane >= 0 && lane < laneKeys.length && laneKeys[lane] != null && !laneKeys[lane].isUnbound()) {
            return laneKeys[lane].getTranslatedKeyMessage().getString().toUpperCase();
        }
        int code = LifeXpConfig.INSTANCE.getFishing().getLaneKeyCode(lane);
        InputConstants.Key key = keyboardType().getOrCreate(code);
        return key.getDisplayName().getString().toUpperCase();
    }

    public static String getDuelDirectionKeyLabel(int direction) {
        if (direction < 0 || direction >= DuelPatternGenerator.DIRECTION_COUNT) return "?";
        if (duelKeys != null && duelKeys[direction] != null && !duelKeys[direction].isUnbound()) {
            if (duelKeys[direction].isDefault()) {
                // Проверяем, не задал ли игрок кастомную клавишу в конфиге
                String cfgName = LifeXpConfig.INSTANCE.getFishing().getDuelKeyName(direction);
                String defaultName = "key.keyboard." + DUEL_DIR_IDS[direction];
                if (defaultName.equalsIgnoreCase(cfgName)) {
                    return DUEL_ARROW_GLYPHS[direction];
                }
                InputConstants.Key cfgKey = parseConfigKey(cfgName);
                if (cfgKey != InputConstants.UNKNOWN) {
                    return compactKeyLabel(cfgKey.getDisplayName().getString());
                }
                return DUEL_ARROW_GLYPHS[direction];
            }
            return compactKeyLabel(duelKeys[direction].getTranslatedKeyMessage().getString());
        }
        InputConstants.Key cfgKey = parseConfigKey(LifeXpConfig.INSTANCE.getFishing().getDuelKeyName(direction));
        if (cfgKey != InputConstants.UNKNOWN) {
            return compactKeyLabel(cfgKey.getDisplayName().getString());
        }
        return DUEL_ARROW_GLYPHS[direction];
    }

    /** Возвращает значок стрелки и актуальную клавишу (например «←» для стрелки или «← A» при переназначении). */
    public static String getDuelDirectionBadgeText(int direction) {
        if (direction < 0 || direction >= DuelPatternGenerator.DIRECTION_COUNT) return "?";
        String arrow = DUEL_ARROW_GLYPHS[direction];
        String label = getDuelDirectionKeyLabel(direction);
        if (arrow.equals(label)) {
            return arrow;
        }
        return arrow + " " + label;
    }

    private static String compactKeyLabel(String label) {
        if (label == null || label.isEmpty()) return "?";
        String upper = label.trim().toUpperCase();
        return upper.length() > 5 ? upper.substring(0, 5) : upper;
    }
}
