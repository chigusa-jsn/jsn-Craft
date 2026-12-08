package com.chigusa.jsncraft.down;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** ダウン・墓の通信（サーバー → 本人） */
public final class DownPayloads {
    /** ダウン中か・あと何 tick・起こしてもらっている進み具合（0〜1、-1 = だれも起こしていない） */
    public record State(boolean down, int ticks, float revive) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(JsnCraft.id("down_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, State::down, ByteBufCodecs.VAR_INT, State::ticks, ByteBufCodecs.FLOAT, State::revive, State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 自分の墓の場所（"ディメンション|x|y|z|死んだ時刻(ミリ秒)"） */
    public record Graves(List<String> graves) implements CustomPacketPayload {
        public static final Type<Graves> TYPE = new Type<>(JsnCraft.id("graves"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Graves> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64)), Graves::graves, Graves::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private DownPayloads() {}
}
