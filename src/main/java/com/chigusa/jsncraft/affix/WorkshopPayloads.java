package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 工房の画面の通信 */
public final class WorkshopPayloads {
    /** サーバー → 本人：画面の中身（JSON） */
    public record State(String json, boolean open) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(JsnCraft.id("workshop_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, State::json, ByteBufCodecs.BOOL, State::open, State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 本人 → サーバー：操作（0 鑑定 / 1 かけら / 2 振り直し(arg=何番目) / 3 格上げ / 4 作る(item) / 5 更新 / 6 作るタブの表示 / 7 まとめて鑑定） */
    public record Action(int action, int arg, String item) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(JsnCraft.id("workshop_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::action, ByteBufCodecs.VAR_INT, Action::arg, ByteBufCodecs.STRING_UTF8, Action::item, Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private WorkshopPayloads() {}
}
