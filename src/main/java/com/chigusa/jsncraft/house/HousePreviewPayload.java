package com.chigusa.jsncraft.house;

import com.chigusa.jsncraft.JsnCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** 家の完成予想（枠・ドアの位置・じゃまなブロック） */
public record HousePreviewPayload(BlockPos min, BlockPos max, BlockPos door, boolean ok, List<BlockPos> blocked) implements CustomPacketPayload {
    public static final Type<HousePreviewPayload> TYPE = new Type<>(JsnCraft.id("house_preview"));
    public static final StreamCodec<ByteBuf, HousePreviewPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HousePreviewPayload::min, BlockPos.STREAM_CODEC, HousePreviewPayload::max, BlockPos.STREAM_CODEC, HousePreviewPayload::door,
            ByteBufCodecs.BOOL, HousePreviewPayload::ok, BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(64)), HousePreviewPayload::blocked,
            HousePreviewPayload::new);

    @Override
    public Type<HousePreviewPayload> type() {
        return TYPE;
    }
}
