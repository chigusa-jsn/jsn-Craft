package com.chigusa.jsncraft.chohan;

import com.chigusa.jsncraft.casino.Chips;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class ChohanService {

    public static void handle(ServerPlayer p, ChohanPayloads.Act a) {
        if (p.blockPosition().distSqr(a.pos()) > 144 || !(p.level().getBlockEntity(a.pos()) instanceof ChohanTableBlockEntity t)) return;
        switch (a.action()) {
            case 1 -> t.bet(p, 0, a.value());
            case 2 -> t.bet(p, 1, a.value());
            case 3 -> t.cancel(p);
            default -> {}
        }
        send(p, t);
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        handle(p, new ChohanPayloads.Act(pos, 0, 0));
    }

    static void send(ServerPlayer p, ChohanTableBlockEntity t) {
        List<String> names = new ArrayList<>();
        List<Integer> sides = new ArrayList<>();
        List<Long> amounts = new ArrayList<>(), nets = new ArrayList<>();
        int mine = -1, i = 0;
        for (var e : t.bets.entrySet()) {
            var b = e.getValue();
            if (e.getKey().equals(p.getUUID())) mine = i;
            names.add(b.name);
            sides.add(b.side);
            amounts.add(b.amount);
            nets.add(t.phase == ChohanTableBlockEntity.RESULT ? b.net : 0L);
            i++;
        }
        boolean hide = t.phase == ChohanTableBlockEntity.SHAKE || t.phase == ChohanTableBlockEntity.BETTING;
        PacketDistributor.sendToPlayer(p, new ChohanPayloads.State(t.getBlockPos(), t.phase, t.timer, hide ? 0 : t.d1, hide ? 0 : t.d2,
                t.rollId, new ArrayList<>(t.history), names, sides, amounts, nets, mine, Chips.count(p)));
    }

    private ChohanService() {}
}
