package com.chigusa.jsncraft.moon;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 月の飾り：
 * 0 = 洞窟の天井に月光石のかたまり（グロウストーンみたいに垂れ下がる）
 * 1 = 洞窟の床に月の茸
 * 2 = 地上の竹林（月光の竹と筍。まれに光る竹）
 */
public class MoonDecorFeature extends Feature<NoneFeatureConfiguration> {
    private final int kind;

    public MoonDecorFeature(Codec<NoneFeatureConfiguration> codec, int kind) {
        super(codec);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        return switch (kind) {
            case 0 -> ceiling(ctx.level(), ctx.random(), ctx.origin());
            case 1 -> floor(ctx.level(), ctx.random(), ctx.origin());
            default -> grove(ctx.level(), ctx.random(), ctx.origin());
        };
    }

    private static boolean solid(WorldGenLevel l, BlockPos p) {
        return l.getBlockState(p).isSolidRender(l, p);
    }

    private boolean ceiling(WorldGenLevel l, RandomSource r, BlockPos o) {
        BlockPos.MutableBlockPos p = o.mutable();
        for (int i = 0; i < 16 && !(l.isEmptyBlock(p) && solid(l, p.above())); i++) p.move(0, 1, 0);
        if (!(l.isEmptyBlock(p) && solid(l, p.above()))) return false;
        BlockState st = ModMoon.MOONLIGHT_STONE.get().defaultBlockState();
        BlockPos top = p.immutable();
        l.setBlock(top, st, 2);
        int n = 6 + r.nextInt(10);
        for (int i = 0; i < n; i++) {
            BlockPos q = top.offset(r.nextInt(5) - 2, -r.nextInt(4), r.nextInt(5) - 2);
            if (!l.isEmptyBlock(q)) continue;
            int near = 0;
            for (var d : net.minecraft.core.Direction.values()) if (l.getBlockState(q.relative(d)).is(st.getBlock())) near++;
            if (near == 1) l.setBlock(q, st, 2);
        }
        return true;
    }

    private boolean floor(WorldGenLevel l, RandomSource r, BlockPos o) {
        BlockPos.MutableBlockPos p = o.mutable();
        for (int i = 0; i < 16 && !(l.isEmptyBlock(p) && solid(l, p.below())); i++) p.move(0, -1, 0);
        if (!(l.isEmptyBlock(p) && solid(l, p.below()))) return false;
        if (l.canSeeSkyFromBelowWater(p)) return false;   // 洞窟の中だけ
        BlockState m = ModMoon.MOON_MUSHROOM.get().defaultBlockState();
        int placed = 0;
        for (int i = 0; i < 10; i++) {
            BlockPos q = p.offset(r.nextInt(7) - 3, r.nextInt(3) - 1, r.nextInt(7) - 3);
            if (l.isEmptyBlock(q) && solid(l, q.below())) {
                l.setBlock(q, m, 2);
                placed++;
            }
        }
        return placed > 0;
    }

    private boolean grove(WorldGenLevel l, RandomSource r, BlockPos o) {
        int placed = 0;
        for (int i = 0; i < 28; i++) {
            int x = o.getX() + r.nextInt(11) - 5, z = o.getZ() + r.nextInt(11) - 5;
            int y = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos q = new BlockPos(x, y, z);
            if (!l.isEmptyBlock(q) || !MoonPlants.moonSoil(l.getBlockState(q.below()))) continue;
            if (r.nextInt(4) == 0) {
                l.setBlock(q, ModMoon.BAMBOO_SHOOT.get().defaultBlockState(), 2);
            } else {
                int h = 3 + r.nextInt(4);
                for (int k = 0; k < h; k++) {
                    boolean shine = k == h - 1 && r.nextInt(12) == 0;
                    l.setBlock(q.above(k), (shine ? ModMoon.SHINING_BAMBOO : ModMoon.MOON_BAMBOO).get().defaultBlockState(), 2);
                }
            }
            placed++;
        }
        return placed > 0;
    }
}
