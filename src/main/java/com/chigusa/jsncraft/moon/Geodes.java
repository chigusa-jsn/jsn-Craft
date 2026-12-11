package com.chigusa.jsncraft.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** 晶洞さがし（読み込まれているチャンクだけ。チャンクの区切りごとに「中身に月の氷・水晶があるか」で早めに飛ばす） */
public final class Geodes {
    /** 0 = 霜の晶洞（月の氷）、1 = 水晶の晶洞 */
    public static BlockPos nearest(ServerLevel level, BlockPos from, int radius, int kind) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        int cr = radius >> 4;
        for (int cx = -cr; cx <= cr; cx++) for (int cz = -cr; cz <= cr; cz++) {
            int chx = (from.getX() >> 4) + cx, chz = (from.getZ() >> 4) + cz;
            if (!level.hasChunk(chx, chz)) continue;
            LevelChunk ch = level.getChunk(chx, chz);
            LevelChunkSection[] secs = ch.getSections();
            for (int si = 0; si < secs.length; si++) {
                LevelChunkSection sec = secs[si];
                if (sec == null || sec.hasOnlyAir()) continue;
                if (!sec.getStates().maybeHas(s -> match(s, kind))) continue;
                int baseY = level.getSectionYFromSectionIndex(si) << 4;
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    if (!match(sec.getBlockState(x, y, z), kind)) continue;
                    BlockPos p = new BlockPos((chx << 4) + x, baseY + y, (chz << 4) + z);
                    double d = p.distSqr(from);
                    if (d < bestD) { bestD = d; best = p; }
                }
            }
        }
        return best;
    }

    private static boolean match(BlockState s, int kind) {
        return kind == 0 ? s.is(ModMoon.MOON_ICE.get()) : (s.is(ModMoon.BUDDING_CRYSTAL.get()) || s.is(ModMoon.CRYSTAL_BLOCK.get()));
    }

    public static String report(ServerLevel level, BlockPos from, int radius) {
        StringBuilder sb = new StringBuilder("読み込まれている範囲（約" + radius + "ブロック）の晶洞：");
        String[] names = {"霜の晶洞", "水晶の晶洞"};
        for (int k = 0; k < 2; k++) {
            BlockPos p = nearest(level, from, radius, k);
            sb.append("\n").append(names[k]).append("：");
            if (p == null) sb.append("見つからない");
            else sb.append(p.getX()).append(" ").append(p.getY()).append(" ").append(p.getZ())
                    .append("（約").append((int) Math.sqrt(p.distSqr(from))).append("ブロック）");
        }
        return sb.toString();
    }

    private Geodes() {}
}
