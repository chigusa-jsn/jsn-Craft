package com.chigusa.jsncraft.airship;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** 画面 → サーバー：自動操縦（0 座標へ出発 / 1 今いる場所を登録） */
public record AutopilotPayload(int entityId, int action, int x, int z) implements CustomPacketPayload {
    public static final int GO = 0, SAVE = 1;
    public static final Type<AutopilotPayload> TYPE = new Type<>(JsnCraft.id("autopilot"));
    public static final StreamCodec<ByteBuf, AutopilotPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AutopilotPayload::entityId, ByteBufCodecs.VAR_INT, AutopilotPayload::action,
            ByteBufCodecs.VAR_INT, AutopilotPayload::x, ByteBufCodecs.VAR_INT, AutopilotPayload::z, AutopilotPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerPlayer p, AutopilotPayload m) {
        if (!(p.level().getEntity(m.entityId) instanceof Airship a) || p.distanceToSqr(a) > 100) return;
        if (m.action == GO) a.autopilotTo(p, m.x, m.z);
        else if (m.action == SAVE) a.autopilotSave(p);
    }
}
