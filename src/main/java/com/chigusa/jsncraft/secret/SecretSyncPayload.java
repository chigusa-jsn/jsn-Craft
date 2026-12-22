package com.chigusa.jsncraft.secret;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 本人が解放したかくし職業の一覧（サーバー → クライアント）。ほかの人の分は送らない */
public record SecretSyncPayload(List<String> unlocked) implements CustomPacketPayload {
    public static final Type<SecretSyncPayload> TYPE = new Type<>(JsnCraft.id("secret_sync"));
    public static final StreamCodec<ByteBuf, SecretSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SecretSyncPayload::unlocked, SecretSyncPayload::new);

    /** クライアントで解放している職業 */
    public static volatile Set<String> client = Set.of();

    public static void receive(SecretSyncPayload p) {
        client = new HashSet<>(p.unlocked());
        com.chigusa.jsncraft.compat.JeiHook.evoChanged();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
