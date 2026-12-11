package com.chigusa.jsncraft.airship;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** 宇宙エンジン：行き先を選ぶ（サーバー → 画面：選べる行き先 / 画面 → サーバー：選んだ行き先） */
public final class SpacePayloads {
    /** 行き先の一覧（dims と names は同じ並び） */
    public record Choose(int entityId, List<String> dims, List<String> names) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(JsnCraft.id("space_choose"));
        public static final StreamCodec<ByteBuf, Choose> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Choose::entityId,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Choose::dims,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Choose::names, Choose::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Go(int entityId, String dim) implements CustomPacketPayload {
        public static final Type<Go> TYPE = new Type<>(JsnCraft.id("space_go"));
        public static final StreamCodec<ByteBuf, Go> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Go::entityId, ByteBufCodecs.STRING_UTF8, Go::dim, Go::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(ServerPlayer p, Go m) {
            if (p.level().getEntity(m.entityId) instanceof Airship a && a.getControllingPassenger() == p) a.spaceChosen(p, m.dim);
        }
    }

    private SpacePayloads() {}
}
