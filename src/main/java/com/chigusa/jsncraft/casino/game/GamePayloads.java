package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 新しいカジノのゲーム（福引き・ハイ＆ローなど）で共通に使う通信。中身は CompoundTag で自由に入れる。 */
public final class GamePayloads {
    /** 画面 → サーバー：台の位置、ゲームの種類（CasinoGame の番号）、操作 */
    public record Act(BlockPos pos, int game, CompoundTag data) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(JsnCraft.id("minigame_act"));
        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Act::pos,
                ByteBufCodecs.VAR_INT, Act::game, ByteBufCodecs.COMPOUND_TAG, Act::data, Act::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** サーバー → 画面：ゲームの様子 */
    public record State(int game, CompoundTag data) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(JsnCraft.id("minigame_state"));
        public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::game, ByteBufCodecs.COMPOUND_TAG, State::data, State::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private GamePayloads() {}
}
