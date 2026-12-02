package com.hs1n.lifeXp_challenge.network;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if >= 26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}

import java.util.ArrayList;
import java.util.List;

/**
 * Сетевые пакеты для ритм-мини-игры рыбалки (S2C и C2S).
 */
public final class FishingMinigamePayloads {

    private static final int MAX_ENCODED_INPUTS = 1024;

    private FishingMinigamePayloads() {}

//? if >= 26.1 {
    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, name);
    }
//?} else {
  /*private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, name);
    }*/
//?}

    /**
     * S2C: Сервер запускает ритм-мини-игру на клиенте с детерминированным сидом, режимом, отсчётом и параметрами.
     */
    public record StartFishingMinigamePayload(
            long sessionId,
            long seed,
            String modeId,
            double modeExtraParam,
            int tierOrdinal,
            String timbreName,
            FishingPatternGenerator.PatternParams patternParams,
            double perfectWindowMs,
            double goodWindowMs,
            double comboMultiplierStep,
            double maxRewardMultiplier,
            int xpLossPerMiss,
            int baseCatchXp,
            int perfectBonusXp,
            int noteScrollTimeMs,
            int countdownMs,
            long serverStartTimeMs
    ) implements CustomPacketPayload {

        public static final Type<StartFishingMinigamePayload> TYPE = new Type<>(id("fishing_start"));

        public static final StreamCodec<FriendlyByteBuf, StartFishingMinigamePayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeLong(p.sessionId);
                            buf.writeLong(p.seed);
                            buf.writeUtf(p.modeId == null ? "piano" : p.modeId, 32);
                            buf.writeDouble(p.modeExtraParam);
                            buf.writeVarInt(p.tierOrdinal);
                            buf.writeUtf(p.timbreName, 64);

                            FishingPatternGenerator.PatternParams pp = p.patternParams;
                            buf.writeDouble(pp.bpm());
                            buf.writeVarInt(pp.durationSec());
                            buf.writeDouble(pp.noteDensity());
                            buf.writeDouble(pp.syncopationRatio());
                            buf.writeBoolean(pp.tempoChanges());
                            buf.writeDouble(pp.tempoChangeMultiplier());
                            buf.writeDouble(pp.trapPauseChance());
                            buf.writeVarInt(pp.laneCount());
                            buf.writeVarInt(pp.activeLanes());

                            buf.writeDouble(p.perfectWindowMs);
                            buf.writeDouble(p.goodWindowMs);
                            buf.writeDouble(p.comboMultiplierStep);
                            buf.writeDouble(p.maxRewardMultiplier);
                            buf.writeVarInt(p.xpLossPerMiss);
                            buf.writeVarInt(p.baseCatchXp);
                            buf.writeVarInt(p.perfectBonusXp);
                            buf.writeVarInt(p.noteScrollTimeMs);
                            buf.writeVarInt(p.countdownMs);
                            buf.writeLong(p.serverStartTimeMs);
                        },
                        buf -> {
                            long sessionId = buf.readLong();
                            long seed = buf.readLong();
                            String modeId = buf.readUtf(32);
                            double modeExtraParam = buf.readDouble();
                            int tierOrdinal = buf.readVarInt();
                            String timbreName = buf.readUtf(64);

                            FishingPatternGenerator.PatternParams pp = new FishingPatternGenerator.PatternParams(
                                    buf.readDouble(),
                                    buf.readVarInt(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readBoolean(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readVarInt(),
                                    buf.readVarInt()
                            );

                            return new StartFishingMinigamePayload(
                                    sessionId,
                                    seed,
                                    modeId,
                                    modeExtraParam,
                                    tierOrdinal,
                                    timbreName,
                                    pp,
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readVarInt(),
                                    buf.readVarInt(),
                                    buf.readVarInt(),
                                    buf.readVarInt(),
                                    buf.readVarInt(),
                                    buf.readLong()
                            );
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * C2S: Клиент отправляет одной пачкой все нажатия после окончания трека.
     * clientElapsedMs и timeMs в inputs отсчитываются от начала паттерна (после обратного отсчёта).
     */
    public record FinishFishingMinigamePayload(
            long sessionId,
            int clientElapsedMs,
            List<FishingMinigameValidator.NoteHitInput> inputs
    ) implements CustomPacketPayload {

        public static final Type<FinishFishingMinigamePayload> TYPE = new Type<>(id("fishing_finish"));

        public static final StreamCodec<FriendlyByteBuf, FinishFishingMinigamePayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeLong(p.sessionId);
                            buf.writeVarInt(p.clientElapsedMs);
                            int count = Math.min(p.inputs.size(), MAX_ENCODED_INPUTS);
                            buf.writeVarInt(count);
                            for (int i = 0; i < count; i++) {
                                FishingMinigameValidator.NoteHitInput in = p.inputs.get(i);
                                buf.writeVarInt(in.lane());
                                buf.writeVarInt(in.timeMs());
                            }
                        },
                        buf -> {
                            long sessionId = buf.readLong();
                            int clientElapsedMs = buf.readVarInt();
                            int count = Math.max(0, Math.min(buf.readVarInt(), MAX_ENCODED_INPUTS));
                            List<FishingMinigameValidator.NoteHitInput> list = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) {
                                int lane = buf.readVarInt();
                                int timeMs = buf.readVarInt();
                                list.add(new FishingMinigameValidator.NoteHitInput(lane, timeMs));
                            }
                            return new FinishFishingMinigamePayload(sessionId, clientElapsedMs, list);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * C2S: Клиент добровольно сдаётся (Esc / закрытие экрана).
     */
    public record ClientAbortFishingPayload(long sessionId) implements CustomPacketPayload {
        public static final Type<ClientAbortFishingPayload> TYPE = new Type<>(id("fishing_abort_c2s"));

        public static final StreamCodec<FriendlyByteBuf, ClientAbortFishingPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> buf.writeLong(p.sessionId),
                        buf -> new ClientAbortFishingPayload(buf.readLong())
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * S2C: Сервер принудительно прерывает сессию (урон, потеря поплавка, смена слота, таймаут).
     */
    public record ServerAbortFishingPayload(long sessionId, String reasonKey) implements CustomPacketPayload {
        public static final Type<ServerAbortFishingPayload> TYPE = new Type<>(id("fishing_abort_s2c"));

        public static final StreamCodec<FriendlyByteBuf, ServerAbortFishingPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeLong(p.sessionId);
                            buf.writeUtf(p.reasonKey == null ? "" : p.reasonKey, 128);
                        },
                        buf -> new ServerAbortFishingPayload(buf.readLong(), buf.readUtf(128))
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * S2C: Авторитетный итог мини-игры для отображения на экране результатов.
     */
    public record FishingMinigameResultPayload(
            long sessionId,
            int outcomeOrdinal,
            int tierOrdinal,
            int totalNotes,
            int perfectCount,
            int goodCount,
            int missCount,
            int maxCombo,
            double accuracy,
            double rewardMultiplier,
            int xpGained,
            int xpLost,
            String caughtSummary,
            boolean upgradedDrop
    ) implements CustomPacketPayload {

        public static final Type<FishingMinigameResultPayload> TYPE = new Type<>(id("fishing_result"));

        public static final StreamCodec<FriendlyByteBuf, FishingMinigameResultPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeLong(p.sessionId);
                            buf.writeVarInt(p.outcomeOrdinal);
                            buf.writeVarInt(p.tierOrdinal);
                            buf.writeVarInt(p.totalNotes);
                            buf.writeVarInt(p.perfectCount);
                            buf.writeVarInt(p.goodCount);
                            buf.writeVarInt(p.missCount);
                            buf.writeVarInt(p.maxCombo);
                            buf.writeDouble(p.accuracy);
                            buf.writeDouble(p.rewardMultiplier);
                            buf.writeVarInt(p.xpGained);
                            buf.writeVarInt(p.xpLost);
                            buf.writeUtf(p.caughtSummary == null ? "" : p.caughtSummary, 256);
                            buf.writeBoolean(p.upgradedDrop);
                        },
                        buf -> new FishingMinigameResultPayload(
                                buf.readLong(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readDouble(),
                                buf.readDouble(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readUtf(256),
                                buf.readBoolean()
                        )
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
