package com.chigusa.jsncraft.tower;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * 試練の塔（プログラムで組み立てる）。theme：overworld / nether / end、size：0 見張り / 1 魔導 / 2 牢獄
 */
public class TowerStructure extends Structure {
    public static final MapCodec<TowerStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.fieldOf("theme").forGetter(s -> s.theme),
            Codec.INT.fieldOf("size").forGetter(s -> s.size)
    ).apply(i, TowerStructure::new));

    final String theme;
    final int size;

    public TowerStructure(StructureSettings settings, String theme, int size) {
        super(settings);
        this.theme = theme;
        this.size = size;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        int y;
        if (theme.equals("nether")) {
            NoiseColumn col = ctx.chunkGenerator().getBaseColumn(x, z, ctx.heightAccessor(), ctx.randomState());
            y = -1;
            for (int yy = 32; yy < 100; yy++) {
                BlockState below = col.getBlock(yy - 1), here = col.getBlock(yy), up = col.getBlock(yy + 4);
                if (!below.isAir() && below.getFluidState().isEmpty() && here.isAir() && up.isAir()) {
                    y = yy;
                    break;
                }
            }
            if (y < 0) return Optional.empty();
        } else {
            y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (y <= ctx.heightAccessor().getMinBuildHeight() + 8) return Optional.empty();   // 奈落（エンドの島の外）
            NoiseColumn col = ctx.chunkGenerator().getBaseColumn(x, z, ctx.heightAccessor(), ctx.randomState());
            if (!col.getBlock(y - 1).getFluidState().isEmpty()) return Optional.empty();   // 水の上には建てない
        }
        BlockPos pos = new BlockPos(x, y, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(pos, b -> b.addPiece(new TowerPiece(pos, theme, size, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModTowers.TOWER.get();
    }
}
