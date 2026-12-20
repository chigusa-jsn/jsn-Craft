package com.chigusa.jsncraft.chohan;

import com.chigusa.jsncraft.casino.ChipBank;
import com.chigusa.jsncraft.casino.Chips;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 丁半博打。壺振り（中盆）は台が自動でやる。
 * 誰かがかけると「かける時間」が始まり、時間が来たら壺を振る → 開けて精算 → また次の人を待つ。
 * 2つのサイコロの合計が偶数なら「丁」、奇数なら「半」。当たれば2倍（勝った分から寺銭5%を引く）。
 */
public class ChohanTableBlockEntity extends BlockEntity {
    public static final int IDLE = 0, BETTING = 1, SHAKE = 2, RESULT = 3;
    public static final int BET_TICKS = 300, SHAKE_TICKS = 60, RESULT_TICKS = 120, MAX_BET = 50000, HISTORY = 16;
    /** 寺銭（勝った分から引く割合、％） */
    public static final int FEE = 5;

    public static final class Bet {
        public final String name;
        public final int side;
        public long amount, net;

        Bet(String name, int side, long amount) {
            this.name = name;
            this.side = side;
            this.amount = amount;
        }
    }

    final Map<UUID, Bet> bets = new LinkedHashMap<>();
    final List<Integer> history = new ArrayList<>();
    int phase = IDLE, timer, d1, d2, rollId;

    public ChohanTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModChohan.TABLE_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChohanTableBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (phase == IDLE) return;
        if (--timer > 0) return;
        switch (phase) {
            case BETTING -> {
                if (bets.isEmpty()) { phase = IDLE; return; }
                phase = SHAKE;
                timer = SHAKE_TICKS;
                d1 = 1 + level.random.nextInt(6);
                d2 = 1 + level.random.nextInt(6);
                rollId++;
                say(level, "§6「入ります！」§7― 壺が振られた", 12);
                level.playSound(null, worldPosition, SoundEvents.BAMBOO_WOOD_HIT, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            case SHAKE -> {
                phase = RESULT;
                timer = RESULT_TICKS;
                settle(level);
            }
            case RESULT -> {
                bets.clear();
                phase = IDLE;
            }
            default -> phase = IDLE;
        }
        setChanged();
    }

    private void settle(ServerLevel level) {
        int sum = d1 + d2, win = sum % 2 == 0 ? 0 : 1;
        history.add(0, sum);
        while (history.size() > HISTORY) history.remove(history.size() - 1);
        String res = (win == 0 ? "丁" : "半") + "（" + d1 + "・" + d2 + "）";
        long bigWin = 0;
        String bigName = null;
        for (var e : bets.entrySet()) {
            Bet b = e.getValue();
            if (b.side != win) { b.net = -b.amount; continue; }
            long fee = b.amount * FEE / 100;
            long payout = b.amount * 2 - fee;
            b.net = payout - b.amount;
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (p != null) Chips.win(p, payout, b.amount);
            else {   // いない人はスマホの中のチップへ
                ChipBank bank = ChipBank.get(level.getServer());
                bank.set(e.getKey(), bank.balance(e.getKey()) + payout);
            }
            if (b.net > bigWin) { bigWin = b.net; bigName = b.name; }
        }
        say(level, "§e§l" + res + "！", 12);
        level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6F, 1.2F);
        if (bigWin >= 10000 && bigName != null)
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("丁半博打で " + bigName + " が " + res + " を当てて +" + bigWin + " 枚！")
                    .withStyle(ChatFormatting.GOLD), false);
    }

    /** 近くの人の画面の上に出す */
    private void say(ServerLevel level, String msg, int range) {
        for (ServerPlayer p : level.players())
            if (p.blockPosition().closerThan(worldPosition, range)) p.displayClientMessage(Component.literal(msg), true);
    }

    void bet(ServerPlayer p, int side, int amount) {
        if (phase != IDLE && phase != BETTING) {
            p.displayClientMessage(Component.literal("§c今は勝負の最中。次の回を待ってね"), true);
            return;
        }
        if (amount <= 0) return;
        Bet old = bets.get(p.getUUID());
        if (old != null && old.side != side) {
            p.displayClientMessage(Component.literal("§cもう" + (old.side == 0 ? "丁" : "半") + "にかけている（変えるときは「やめる」）"), true);
            return;
        }
        long now = old == null ? 0 : old.amount;
        if (now + amount > MAX_BET) {
            p.displayClientMessage(Component.literal("§c1回にかけられるのは " + MAX_BET + " 枚まで"), true);
            return;
        }
        if (!Chips.take(p, amount)) {
            p.displayClientMessage(Component.literal("§cチップが足りない"), true);
            return;
        }
        if (old == null) bets.put(p.getUUID(), new Bet(p.getGameProfile().getName(), side, amount));
        else old.amount += amount;
        if (phase == IDLE) {
            phase = BETTING;
            timer = BET_TICKS;
            say((ServerLevel) level, "§6「さあ、張った張った！ 丁方ないか、半方ないか」", 16);
        }
        level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.6F);
        setChanged();
    }

    void cancel(ServerPlayer p) {
        if (phase != BETTING) return;
        Bet b = bets.remove(p.getUUID());
        if (b != null) Chips.give(p, b.amount);
        setChanged();
    }

    /** こわされたら、かけている人にチップを返す */
    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl && (phase == BETTING || phase == SHAKE)) {
            for (var e : bets.entrySet()) {
                ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
                if (p != null) Chips.give(p, e.getValue().amount);
                else {
                    ChipBank bank = ChipBank.get(sl.getServer());
                    bank.set(e.getKey(), bank.balance(e.getKey()) + e.getValue().amount);
                }
            }
            bets.clear();
        }
        super.setRemoved();
    }
}
