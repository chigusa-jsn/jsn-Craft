package com.chigusa.jsncraft.network;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** サーバー → 本人：自分が作ったことのある分岐ツリーの武器（JEI とスマホの図鑑で「？？？」を外すのに使う） */
public record EvoKnownPayload(List<String> ids) implements CustomPacketPayload {
    public static final Type<EvoKnownPayload> TYPE = new Type<>(JsnCraft.id("evo_known"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EvoKnownPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), EvoKnownPayload::ids, EvoKnownPayload::new);

    /** クライアントで知っている武器 */
    public static volatile Set<String> client = Set.of();

    public static void receive(EvoKnownPayload p) {
        client = new HashSet<>(p.ids());
        com.chigusa.jsncraft.compat.JeiHook.evoChanged();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
