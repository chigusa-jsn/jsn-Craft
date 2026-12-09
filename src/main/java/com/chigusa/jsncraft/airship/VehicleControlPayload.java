package com.chigusa.jsncraft.airship;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** 乗っている人 → サーバー：ブーストの押す／離す、大砲を撃つ、席を移る */
public record VehicleControlPayload(int action, int value) implements CustomPacketPayload {
    public static final int BOOST = 0, FIRE = 1, SEAT = 2, THROTTLE = 3;
    public static final Type<VehicleControlPayload> TYPE = new Type<>(JsnCraft.id("vehicle_control"));
    public static final StreamCodec<ByteBuf, VehicleControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VehicleControlPayload::action, ByteBufCodecs.VAR_INT, VehicleControlPayload::value, VehicleControlPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerPlayer p, VehicleControlPayload m) {
        if (!(p.getVehicle() instanceof Airship a)) return;
        if (m.action == BOOST) a.setBoost(p, m.value != 0);
        else if (m.action == FIRE) a.fire(p);
        else if (m.action == SEAT) a.moveSeat(p);
        else if (m.action == THROTTLE) a.setThrottle(p, m.value);
    }
}
