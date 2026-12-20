package com.chigusa.jsncraft.chohan;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class ChohanPayloads {
    /** action：0=様子 1=丁にかける(value) 2=半にかける(value) 3=やめる（かけたチップを返す） */
    public record Act(BlockPos pos, int action, int value) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(JsnCraft.MODID, "chohan_act"));
        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Act::pos,
                ByteBufCodecs.VAR_INT, Act::action, ByteBufCodecs.VAR_INT, Act::value, Act::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /**
     * phase / timer / d1 / d2 / rollId、history（これまでの出目の合計、新しい順）、
     * かけている人：names / sides(0=丁 1=半) / amounts / nets（精算のときの増減）、mine（自分の番号、なければ -1）
     */
    public record State(BlockPos pos, int phase, int timer, int d1, int d2, int rollId, List<Integer> history,
                        List<String> names, List<Integer> sides, List<Long> amounts, List<Long> nets, int mine, long chips) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(JsnCraft.MODID, "chohan_state"));
        public static final StreamCodec<FriendlyByteBuf, State> STREAM_CODEC = StreamCodec.of((b, s) -> {
            b.writeBlockPos(s.pos());
            for (int v : new int[]{s.phase(), s.timer(), s.d1(), s.d2(), s.rollId(), s.mine() + 1}) b.writeVarInt(v);
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).encode(b, s.history());
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(b, s.names());
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).encode(b, s.sides());
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).encode(b, s.amounts());
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).encode(b, s.nets());
            b.writeVarLong(s.chips());
        }, b -> {
            BlockPos pos = b.readBlockPos();
            int phase = b.readVarInt(), timer = b.readVarInt(), d1 = b.readVarInt(), d2 = b.readVarInt(), roll = b.readVarInt(), mine = b.readVarInt() - 1;
            List<Integer> hist = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).decode(b);
            List<String> names = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(b);
            List<Integer> sides = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).decode(b);
            List<Long> amounts = ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).decode(b);
            List<Long> nets = ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).decode(b);
            return new State(pos, phase, timer, d1, d2, roll, hist, names, sides, amounts, nets, mine, b.readVarLong());
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private ChohanPayloads() {}
}
