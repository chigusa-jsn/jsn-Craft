package com.chigusa.jsncraft.client.race;

import com.chigusa.jsncraft.race.RaceNames;
import com.chigusa.jsncraft.race.RacePayloads;
import com.chigusa.jsncraft.race.RaceSim;
import net.minecraft.client.Minecraft;

/** 大型モニター用：サーバーから届いたレースの様子を覚えておく（画面側） */
public final class RaceBoard {
    public static RacePayloads.Board board;
    static long receivedAt;          // 届いたときのワールドの時間
    static long horseSeed = Long.MIN_VALUE, raceSeed;
    public static String[] names;
    public static RaceSim.Horse[] horses;
    public static RaceSim.Result sim;

    public static void onBoard(RacePayloads.Board b) {
        board = b;
        Minecraft mc = Minecraft.getInstance();
        receivedAt = mc.level == null ? 0 : mc.level.getGameTime();
        if (b.horseSeed() != horseSeed) {
            horseSeed = b.horseSeed();
            names = RaceNames.pick(horseSeed);
            horses = RaceSim.horses(horseSeed);
            sim = null;
            raceSeed = 0;
        }
        if (b.raceSeed() != 0 && b.raceSeed() != raceSeed) {
            raceSeed = b.raceSeed();
            sim = RaceSim.run(horses, raceSeed);
        }
    }

    /** いまのフェーズに入ってからのティック（届いてからの時間をたす） */
    public static double elapsed(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (board == null || mc.level == null) return 0;
        return board.elapsed() + Math.max(0, mc.level.getGameTime() - receivedAt) + partial;
    }

    public static int ticksLeft() {
        Minecraft mc = Minecraft.getInstance();
        if (board == null || mc.level == null) return 0;
        return (int) Math.max(0, board.ticksLeft() - Math.max(0, mc.level.getGameTime() - receivedAt));
    }

    private RaceBoard() {}
}
