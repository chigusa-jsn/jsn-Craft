package com.chigusa.jsncraft.moon.city;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** 月の都（プログラムで組み立てる）。large＝かぐや姫の祭壇がある大きな都 */
public class MoonCityStructure extends Structure {
    public static final MapCodec<MoonCityStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.BOOL.fieldOf("large").forGetter(s -> s.large)
    ).apply(i, MoonCityStructure::new));

    final boolean large;

    public MoonCityStructure(StructureSettings settings, boolean large) {
        super(settings);
        this.large = large;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        int h = large ? 30 : 20;
        // 四すみと真ん中の高さの平均に建てる（丘の上でも谷でも、だいたい地面の高さ）
        int sum = 0;
        int[][] pts = {{0, 0}, {-h, -h}, {h, -h}, {-h, h}, {h, h}};
        for (int[] p : pts)
            sum += ctx.chunkGenerator().getFirstOccupiedHeight(x + p[0], z + p[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int y = sum / pts.length;
        if (y <= ctx.heightAccessor().getMinBuildHeight() + 30) return Optional.empty();
        BlockPos pos = new BlockPos(x, y, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(pos, b -> b.addPiece(new MoonCityPiece(pos, large, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModMoonCity.CITY.get();
    }
}
