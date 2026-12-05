package com.chigusa.jsncraft.network;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * サーバー → 本人：博徒の技の演出（画面の上に出る）。
 * kind 0 スロット（a, b, c）/ 1 ポーカー（5枚 + 役）/ 2 運命の賽（目を2つずつ）/ 3 セブンス・ヘヴン / 4 ジャックポット
 * / 5 コイントス（1=表）/ 6 宝くじ（等 0〜3、4=はずれ / 一攫千金なら1 / 当せん枚数）
 */
public record GamblerFxPayload(int kind, List<Integer> vals) implements CustomPacketPayload {
    public static final int SLOT = 0, POKER = 1, DICE = 2, SEVEN = 3, JACKPOT = 4, COIN = 5, LOTTERY = 6;

    public static final Type<GamblerFxPayload> TYPE = new Type<>(JsnCraft.id("gambler_fx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GamblerFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GamblerFxPayload::kind,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), GamblerFxPayload::vals,
            GamblerFxPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
