package com.hs1n.lifeXp_challenge.network;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if >= 26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}

public final class FishingPayloads {

    private FishingPayloads() {}

//? if >= 26.1 {
    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, name);
    }
//?} else {
  /*private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, name);
    }*/
//?}

    public record StartPayload(
            long sessionId,
            long seed,
            int tierOrdinal,
            float catchZone,
            float fishSpeed,
            float tensionRate,
            int maxDurationMs
    ) implements CustomPacketPayload {

        public static final Type<StartPayload> TYPE = new Type<>(id("fishing_start"));

        public static final StreamCodec<FriendlyByteBuf, StartPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeLong(p.sessionId);
                    buf.writeLong(p.seed);
                    buf.writeVarInt(p.tierOrdinal);
                    buf.writeFloat(p.catchZone);
                    buf.writeFloat(p.fishSpeed);
                    buf.writeFloat(p.tensionRate);
                    buf.writeVarInt(p.maxDurationMs);
                },
                buf -> new StartPayload(
                        buf.readLong(),
                        buf.readLong(),
                        buf.readVarInt(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readVarInt()
                )
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FinishPayload(
            long sessionId,
            boolean caught,
            boolean perfect,
            int elapsedMs,
            int strikesLanded,
            int strikesMissed
    ) implements CustomPacketPayload {

        public static final Type<FinishPayload> TYPE = new Type<>(id("fishing_finish"));

        public static final StreamCodec<FriendlyByteBuf, FinishPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeLong(p.sessionId);
                    buf.writeBoolean(p.caught);
                    buf.writeBoolean(p.perfect);
                    buf.writeVarInt(p.elapsedMs);
                    buf.writeVarInt(p.strikesLanded);
                    buf.writeVarInt(p.strikesMissed);
                },
                buf -> new FinishPayload(
                        buf.readLong(),
                        buf.readBoolean(),
                        buf.readBoolean(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt()
                )
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ClientAbortPayload(long sessionId) implements CustomPacketPayload {
        public static final Type<ClientAbortPayload> TYPE = new Type<>(id("fishing_abort_c2s"));

        public static final StreamCodec<FriendlyByteBuf, ClientAbortPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> buf.writeLong(p.sessionId),
                buf -> new ClientAbortPayload(buf.readLong())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ServerAbortPayload(long sessionId, String reasonKey) implements CustomPacketPayload {
        public static final Type<ServerAbortPayload> TYPE = new Type<>(id("fishing_abort_s2c"));

        public static final StreamCodec<FriendlyByteBuf, ServerAbortPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeLong(p.sessionId);
                    buf.writeUtf(p.reasonKey == null ? "" : p.reasonKey, 128);
                },
                buf -> new ServerAbortPayload(buf.readLong(), buf.readUtf(128))
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ResultPayload(
            long sessionId,
            int outcomeOrdinal,
            int tierOrdinal,
            int strikesLanded,
            int xpGained,
            int xpLost,
            String caughtSummary,
            boolean bonusDrop
    ) implements CustomPacketPayload {

        public static final Type<ResultPayload> TYPE = new Type<>(id("fishing_result"));

        public static final StreamCodec<FriendlyByteBuf, ResultPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeLong(p.sessionId);
                    buf.writeVarInt(p.outcomeOrdinal);
                    buf.writeVarInt(p.tierOrdinal);
                    buf.writeVarInt(p.strikesLanded);
                    buf.writeVarInt(p.xpGained);
                    buf.writeVarInt(p.xpLost);
                    buf.writeUtf(p.caughtSummary == null ? "" : p.caughtSummary, 256);
                    buf.writeBoolean(p.bonusDrop);
                },
                buf -> new ResultPayload(
                        buf.readLong(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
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
