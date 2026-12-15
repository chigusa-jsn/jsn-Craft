package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.CasinoBlock;
import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.Chips;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** 新しいカジノのゲームの受け口：操作を各ゲームに振り分ける */
public final class MiniGames {

    public static void handle(ServerPlayer p, GamePayloads.Act act) {
        if (act.game() < 0 || act.game() >= CasinoGame.values().length) return;
        CasinoGame game = CasinoGame.values()[act.game()];
        // ショップのNPC（台の位置ではなく、NPC の番号で）
        if (game == CasinoGame.NPC_SHOP) {
            if (p.level().getEntity(act.data().getInt("eid")) instanceof com.chigusa.jsncraft.npc.ShopNpcEntity n && n.isAlive() && n.distanceToSqr(p) <= 100) {
                n.act(p, act.data());
                send(p, game, n.view(p));
            }
            return;
        }
        // みんなで囲む卓
        if (p.blockPosition().distSqr(act.pos()) <= 100 && p.level().getBlockEntity(act.pos()) instanceof com.chigusa.jsncraft.casino.table.CardTable t) {
            t.act(p, act.data());
            CompoundTag v = t.view(p);
            v.putLong("x", act.pos().asLong());
            send(p, game, v);
            return;
        }
        if (!near(p, act.pos(), game)) return;
        CompoundTag d = act.data();
        switch (game) {
            case LOTTERY -> Lottery.act(p, act.pos(), d);
            case HIGHLOW -> HighLow.act(p, d);
            case CRANE -> Crane.act(p, act.pos(), d);
            default -> {}
        }
    }

    /** 台を開いたとき */
    public static void open(ServerPlayer p, CasinoGame game, BlockPos pos) {
        switch (game) {
            case HIGHLOW -> HighLow.open(p);
            case CRANE -> Crane.open(p, pos);
            case HOLDEM, MAHJONG, PRIZE, STALL, GOLDFISH, SHOOTING, RINGTOSS, YOYO -> {
                if (p.level().getBlockEntity(pos) instanceof com.chigusa.jsncraft.casino.table.CardTable t) send(p, game, t.view(p));
            }
            default -> {}
        }
    }

    static boolean near(ServerPlayer p, BlockPos pos, CasinoGame game) {
        if (p.blockPosition().distSqr(pos) > 64) return false;
        return p.level().getBlockState(pos).getBlock() instanceof CasinoBlock b && b.game == game;
    }

    static void send(ServerPlayer p, CasinoGame game, CompoundTag d) {
        d.putLong("chips", Chips.count(p));
        PacketDistributor.sendToPlayer(p, new GamePayloads.State(game.ordinal(), d));
    }

    private MiniGames() {}
}
