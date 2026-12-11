package com.chigusa.jsncraft.moon;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * クレーター：おわん形にくぼませて、まわりを少し盛り上げる。大きめのクレーターは真ん中にメテオライト。
 * 地形生成は近くのチャンクまでしか書けないので、縁まで含めて半径16未満に収める。
 */
public class CraterFeature extends Feature<NoneFeatureConfiguration> {
    public CraterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int rad = r.nextInt(10) < 7 ? 3 + r.nextInt(4) : 7 + r.nextInt(5);   // 3〜11
        int rim = (int) Math.floor(rad * 1.35);
        int cy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ()) - 1;
        if (cy <= level.getMinBuildHeight() + 8) return false;
        boolean mare = level.getBlockState(new BlockPos(o.getX(), cy, o.getZ())).is(ModMoon.DARK_REGOLITH.get());
        BlockState floor = (mare ? ModMoon.DARK_REGOLITH : ModMoon.REGOLITH).get().defaultBlockState();
        double depthK = 0.45;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // 大きめのクレーターは、縁の一部（120°くらい）に三日月の形の岩
        boolean crescent = rad >= 5 && r.nextInt(2) == 0;
        double cAng = r.nextDouble() * Math.PI * 2;
        BlockState cres = ModMoon.CRESCENT_ROCK.get().defaultBlockState();
        // 中くらい以上のクレーターの半分は、日の当たらない底に氷の湖（月の湖氷）。ふちには霜
        boolean icy = rad >= 4 && r.nextInt(10) < 5;
        BlockState ice = ModMoon.LAKE_ICE.get().defaultBlockState();
        for (int dx = -rim; dx <= rim; dx++) {
            for (int dz = -rim; dz <= rim; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > rim) continue;
                int x = o.getX() + dx, z = o.getZ() + dz;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (d <= rad) {
                    int bowl = cy - (int) Math.round((1 - (d * d) / (rad * rad)) * rad * depthK) - 1;
                    for (int y = top; y > bowl; y--) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    level.setBlock(p.set(x, bowl, z), floor, 2);
                    if (icy && d <= rad * 0.85) {
                        for (int k = 0; k < 3; k++) level.setBlock(p.set(x, bowl - k, z), ice, 2);
                    } else if (icy) {
                        level.setBlock(p.set(x, bowl + 1, z), net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState(), 2);
                    }
                } else {
                    // 縁の盛り上がり（外へ行くほど低く）
                    int h = (int) Math.round((1 - (d - rad) / (rim - rad + 0.001)) * Math.max(1, rad * 0.2));
                    for (int k = 1; k <= h; k++) level.setBlock(p.set(x, top + k, z), floor, 2);
                    if (crescent && d <= rad + 1.6) {
                        double diff = Math.abs(Math.atan2(dz, dx) - cAng);
                        if (diff > Math.PI) diff = Math.PI * 2 - diff;
                        if (diff < Math.PI / 3) level.setBlock(p.set(x, top + h + 1, z), cres, 2);
                    }
                }
            }
        }
        // 底に星の茸がぽつぽつ
        if (!icy && rad >= 6 && r.nextInt(2) == 0) {
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                int x = o.getX() + r.nextInt(rad) - rad / 2, z = o.getZ() + r.nextInt(rad) - rad / 2;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                BlockPos q = new BlockPos(x, y, z);
                if (level.isEmptyBlock(q) && level.getBlockState(q.below()).isSolidRender(level, q.below()))
                    level.setBlock(q, ModMoon.STAR_MUSHROOM.get().defaultBlockState(), 2);
            }
        }
        // 大きめのクレーターは真ん中にメテオライト
        if (!icy && rad >= 6 && r.nextInt(3) > 0) {
            int bottom = cy - (int) Math.round(rad * depthK) - 1;
            BlockState met = ModMoon.METEORITE.get().defaultBlockState();
            int n = 2 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                level.setBlock(p.set(o.getX() + r.nextInt(3) - 1, bottom - r.nextInt(2), o.getZ() + r.nextInt(3) - 1), met, 2);
            }
            level.setBlock(p.set(o.getX(), bottom, o.getZ()), met, 2);
        }
        return true;
    }
}
