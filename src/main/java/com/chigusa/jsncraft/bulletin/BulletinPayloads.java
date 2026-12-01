package com.chigusa.jsncraft.bulletin;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 掲示板の通信 */
public final class BulletinPayloads {

    /** 一覧の1件 */
    public record View(long id, String poster, boolean mine, ItemStack wanted, int count, List<ItemStack> rewards, long chips, long remainMs, String note) {}

    /** サーバー → 本人：掲示板の今の様子 */
    public record State(List<View> views, List<ItemStack> pickupItems, long pickupChips, long myChips, int myCount, int maxPer, String msg, boolean error)
            implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(JsnCraft.id("bulletin_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.of(State::write, State::read);

        private static void write(RegistryFriendlyByteBuf b, State s) {
            b.writeVarInt(s.views.size());
            for (View v : s.views) {
                b.writeVarLong(v.id);
                b.writeUtf(v.poster);
                b.writeBoolean(v.mine);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(b, v.wanted);
                b.writeVarInt(v.count);
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(b, v.rewards);
                b.writeVarLong(v.chips);
                b.writeVarLong(v.remainMs);
                b.writeUtf(v.note);
            }
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(b, s.pickupItems);
            b.writeVarLong(s.pickupChips);
            b.writeVarLong(s.myChips);
            b.writeVarInt(s.myCount);
            b.writeVarInt(s.maxPer);
            b.writeUtf(s.msg);
            b.writeBoolean(s.error);
        }

        private static State read(RegistryFriendlyByteBuf b) {
            int n = b.readVarInt();
            List<View> views = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                views.add(new View(b.readVarLong(), b.readUtf(), b.readBoolean(), ItemStack.OPTIONAL_STREAM_CODEC.decode(b), b.readVarInt(),
                        ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(b), b.readVarLong(), b.readVarLong(), b.readUtf()));
            }
            return new State(views, ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(b), b.readVarLong(), b.readVarLong(), b.readVarInt(), b.readVarInt(),
                    b.readUtf(), b.readBoolean());
        }

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public static final int POST = 0, DELIVER = 1, CANCEL = 2, COLLECT = 3, REFRESH = 4;

    /** 本人 → サーバー：貼る・納品・取り下げ・受け取り */
    public record Action(int action, long id, ItemStack wanted, int count, long chips, int days, String note) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(JsnCraft.id("bulletin_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> STREAM_CODEC = StreamCodec.of((b, a) -> {
            b.writeVarInt(a.action);
            b.writeVarLong(a.id);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(b, a.wanted);
            b.writeVarInt(a.count);
            b.writeVarLong(a.chips);
            b.writeVarInt(a.days);
            b.writeUtf(a.note, 64);
        }, b -> new Action(b.readVarInt(), b.readVarLong(), ItemStack.OPTIONAL_STREAM_CODEC.decode(b), b.readVarInt(), b.readVarLong(), b.readVarInt(), b.readUtf(64)));

        public static Action simple(int action, long id) {
            return new Action(action, id, ItemStack.EMPTY, 0, 0, 0, "");
        }

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    private BulletinPayloads() {}
}
