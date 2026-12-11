package com.chigusa.jsncraft.moon;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 地下の大空洞（エリア）。kind 0 = 水晶の大空洞（クリスタル集め）、1 = 霜の大空洞（床が凍った地底湖・氷釣り）。
 * 楕円の空洞（横 半径11〜13・縦 半径6〜7）。地形生成は近くのチャンクまでしか書けないので、まわりの壁まで半径15以内。
 */
public class CavernFeature extends Feature<NoneFeatureConfiguration> {
    private final int kind;

    public CavernFeature(Codec<NoneFeatureConfiguration> codec, int kind) {
        super(codec);
        this.kind = kind;
    }

    private static BlockState s(net.neoforged.neoforge.registries.DeferredBlock<?> b) {
        return b.get().defaultBlockState();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        if (o.getY() < level.getMinBuildHeight() + 12) return false;
        int rx = 11 + r.nextInt(3), rz = 11 + r.nextInt(3), ry = 6 + r.nextInt(2);
        boolean crystal = kind == 0;
        int floorY = o.getY() - ry + 2;                                 // 床（湖）の高さ：底を平らにする
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        // 1) 壁と空洞
        for (int dx = -rx - 2; dx <= rx + 2; dx++) for (int dz = -rz - 2; dz <= rz + 2; dz++) for (int dy = -ry - 2; dy <= ry + 2; dy++) {
            double e = (double) (dx * dx) / (rx * rx) + (double) (dy * dy) / (ry * ry) + (double) (dz * dz) / (rz * rz);
            double shell = (double) (dx * dx) / ((rx + 2) * (rx + 2)) + (double) (dy * dy) / ((ry + 2) * (ry + 2)) + (double) (dz * dz) / ((rz + 2) * (rz + 2));
            p.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
            BlockState here = level.getBlockState(p);
            if (here.is(Blocks.BEDROCK)) continue;
            int y = o.getY() + dy;
            if (e <= 1.0) {
                if (y < floorY) level.setBlock(p, floorBlock(r, y == floorY - 1), 2);
                else level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            } else if (shell <= 1.0 && !here.isAir()) {
                level.setBlock(p, wallBlock(r), 2);
            }
        }
        // 2) 中身
        if (crystal) {
            // 真ん中の水晶の柱
            for (int y = floorY; y <= o.getY() + ry; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                if (Math.abs(dx) + Math.abs(dz) <= 1) level.setBlock(p.set(o.getX() + dx, y, o.getZ() + dz), s(ModMoon.CRYSTAL_BLOCK), 2);
            // 床の水晶の結晶と芽
            for (int i = 0; i < 40; i++) {
                int x = o.getX() + r.nextInt(rx * 2) - rx, z = o.getZ() + r.nextInt(rz * 2) - rz;
                p.set(x, floorY, z);
                if (!level.getBlockState(p).isAir() || level.getBlockState(p.below()).isAir()) continue;
                var bud = switch (r.nextInt(4)) { case 0 -> ModMoon.CRYSTAL_C; case 1 -> ModMoon.CRYSTAL_L; case 2 -> ModMoon.CRYSTAL_M; default -> ModMoon.CRYSTAL_S; };
                level.setBlock(p, bud.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP), 2);
            }
        } else {
            // 天井から下がるつらら（霜の結晶）
            for (int i = 0; i < 30; i++) {
                int x = o.getX() + r.nextInt(rx * 2) - rx, z = o.getZ() + r.nextInt(rz * 2) - rz;
                for (int y = o.getY() + ry; y > floorY; y--) {
                    p.set(x, y, z);
                    if (level.getBlockState(p).isAir() && !level.getBlockState(p.above()).isAir()) {
                        var bud = r.nextInt(3) == 0 ? ModMoon.FROST_C : ModMoon.FROST_L;
                        level.setBlock(p, bud.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN), 2);
                        break;
                    }
                }
            }
        }
        // 3) 天井から上へ、細い縦穴（上の洞窟とつながりやすく）
        int sx = o.getX() + r.nextInt(rx) - rx / 2, sz = o.getZ() + r.nextInt(rz) - rz / 2;
        for (int y = o.getY() + ry - 1; y <= o.getY() + ry + 10; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            p.set(sx + dx, y, sz + dz);
            if (!level.getBlockState(p).is(Blocks.BEDROCK)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        return true;
    }

    private BlockState floorBlock(RandomSource r, boolean top) {
        if (kind == 0) return top && r.nextInt(8) == 0 ? s(ModMoon.BUDDING_CRYSTAL) : s(ModMoon.CRYSTAL_BLOCK);
        return s(ModMoon.LAKE_ICE);                                     // 凍った地底湖
    }

    private BlockState wallBlock(RandomSource r) {
        int k = r.nextInt(100);
        if (k < 4) return s(ModMoon.MOONLIGHT_STONE);                   // ほんのり明るい
        if (kind == 0) return k < 18 ? s(ModMoon.BUDDING_CRYSTAL) : k < 75 ? s(ModMoon.CRYSTAL_BLOCK) : s(ModMoon.BASALT);
        return k < 45 ? s(ModMoon.MOON_ICE) : s(ModMoon.BASALT);
    }
}
