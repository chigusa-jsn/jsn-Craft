package com.chigusa.jsncraft.endworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * エンドの外側の島の建物（プログラムで組み立てる）。
 * kind：shrine 虚ろの社 / garden 浮き庭 / fort 虚ろの砦（中ボス） / pagoda 天空の塔（五重塔・ボス） / grove 紫晶の森（中ボス）
 */
public class EndStructure extends Structure {
    public static final MapCodec<EndStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.fieldOf("kind").forGetter(s -> s.kind)
    ).apply(i, EndStructure::new));

    final String kind;

    public EndStructure(StructureSettings settings, String kind) {
        super(settings);
        this.kind = kind;
    }

    /** 建物の半分の幅（島がこれだけ広くないと建てない） */
    static int half(String kind) {
        return switch (kind) {
            case "pagoda" -> 15;
            case "fort" -> 12;
            case "garden" -> 7;
            case "grove" -> 12;
            default -> 5;
        };
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        int min = ctx.heightAccessor().getMinBuildHeight() + 8;
        int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y <= min) return Optional.empty();   // 奈落
        // 四すみも島の上で、高さがそろっていること
        int h = half(kind);
        int lo = y, hi = y;
        for (int[] d : new int[][]{{-h, -h}, {h, -h}, {-h, h}, {h, h}, {0, h}, {0, -h}, {h, 0}, {-h, 0}}) {
            int yy = ctx.chunkGenerator().getFirstOccupiedHeight(x + d[0], z + d[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (yy <= min) return Optional.empty();
            lo = Math.min(lo, yy);
            hi = Math.max(hi, yy);
        }
        if (hi - lo > 8) return Optional.empty();
        BlockPos pos = new BlockPos(x, Math.min(y, lo + 2), z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(pos, b -> b.addPiece(new EndPiece(pos, kind, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModEndStructures.END_STRUCTURE.get();
    }
}
