package com.chigusa.jsncraft.network;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 本人 → サーバー：バフ・回復の相手にする仲間（空 = 目線の先にもどす） */
public record SelectAllyPayload(String uuid) implements CustomPacketPayload {
    public static final Type<SelectAllyPayload> TYPE = new Type<>(JsnCraft.id("select_ally"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectAllyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectAllyPayload::uuid, SelectAllyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
