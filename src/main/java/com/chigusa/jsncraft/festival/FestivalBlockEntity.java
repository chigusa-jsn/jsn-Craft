package com.chigusa.jsncraft.festival;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.Money;
import com.chigusa.jsncraft.casino.table.CardTable;
import com.chigusa.jsncraft.npc.FestivalFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 縁日の遊び屋台（金魚すくい・射的・輪投げ・ヨーヨー釣り）。1回の値段は OP が決める（お金）。
 * 遊んだ結果は画面から届く（景品は安いので、上限だけ決めて信じる）。
 * 射的と輪投げの景品は、OP が台に入れたもの（スニーク＋右クリック）。空なら屋台の食べ物。
 */
public class FestivalBlockEntity extends BlockEntity implements CardTable {
    public final SimpleContainer items = new SimpleContainer(27) {
        @Override
        public void setChanged() {
            super.setChanged();
            FestivalBlockEntity.this.setChanged();
        }
    };
    int price = 10;

    record Session(long seed, long start) {}

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, String> results = new ConcurrentHashMap<>();

    public FestivalBlockEntity(BlockPos pos, BlockState state) {
        super(ModFestival.BE.get(), pos, state);
    }

    public CasinoGame game() {
        return getBlockState().getBlock() instanceof FestivalBlock b ? b.game : CasinoGame.GOLDFISH;
    }

    @Override
    public void act(ServerPlayer p, CompoundTag d) {
        String op = d.getString("op");
        CompoundTag out = new CompoundTag();
        switch (op) {
            case "start" -> {
                if (!Money.pay(p, price)) {
                    p.displayClientMessage(Component.literal("§cお金が足りません（" + Money.text(price) + "）"), true);
                    return;
                }
                long seed = p.getRandom().nextLong();
                sessions.put(p.getUUID(), new Session(seed, level.getGameTime()));
                level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6F, 1.5F);
            }
            case "finish" -> finish(p, d);
            case "price" -> {
                if (p.hasPermissions(2)) {
                    price = Math.max(1, Math.min(1_000_000, d.getInt("price")));
                    setChanged();
                }
            }
            default -> {}
        }
    }

    private void finish(ServerPlayer p, CompoundTag d) {
        Session s = sessions.remove(p.getUUID());
        if (s == null) return;
        long played = level.getGameTime() - s.start();
        RandomSource r = p.getRandom();
        List<ItemStack> prizes = new ArrayList<>();
        String msg;
        switch (game()) {
            case GOLDFISH -> {
                int[] fish = d.getIntArray("fish");
                int n = Math.min(fish.length, (int) Math.min(10, played / 30));   // すくえるのは 1.5秒に1匹まで・最大10匹
                for (int i = 0; i < n; i++) prizes.add(new ItemStack(ModFestival.goldfish(Math.floorMod(fish[i], 3))));
                msg = n == 0 ? "§7ポイが破れた… 1匹もすくえなかった" : "§a金魚を " + n + "匹 すくった！";
            }
            case YOYO -> {
                int n = Math.min(d.getInt("count"), (int) Math.min(6, played / 40));
                for (int i = 0; i < n; i++) prizes.add(new ItemStack(ModFestival.yoyo(r.nextInt(4))));
                msg = n == 0 ? "§7こよりが切れた… 釣れなかった" : "§a水ヨーヨーを " + n + "個 釣った！";
            }
            case SHOOTING -> {
                // hits：当たったところのずれ（0=まんなか〜100=はし）。上のほうに当たるほど倒れやすい
                int[] hits = d.getIntArray("hits");
                int won = 0;
                for (int i = 0; i < Math.min(3, hits.length); i++) {
                    double off = Math.max(0, Math.min(100, hits[i])) / 100.0;
                    if (r.nextDouble() < 0.18 + 0.37 * (1 - off)) won++;
                }
                for (int i = 0; i < won; i++) prizes.add(prize(r));
                msg = won == 0 ? "§7当たったけど、倒れなかった…" : "§a景品を " + won + "個 倒した！";
            }
            case RINGTOSS -> {
                // rings：入ったら棒の番号（0=手前 1=まんなか 2=おく）、はずれは -1。err：ずれ（0〜100）
                int[] rings = d.getIntArray("rings"), err = d.getIntArray("err");
                int won = 0;
                for (int i = 0; i < Math.min(3, rings.length); i++) {
                    if (rings[i] < 0) continue;
                    double e = i < err.length ? Math.max(0, Math.min(100, err[i])) / 100.0 : 1;
                    double pIn = (0.75 - rings[i] * 0.15) * (1 - e * 0.6);
                    if (r.nextDouble() < pIn) won += rings[i] == 2 ? 2 : 1;
                }
                for (int i = 0; i < won; i++) prizes.add(prize(r));
                msg = won == 0 ? "§7おしい！ 入らなかった…" : "§a輪が入った！ 景品 " + won + "個";
            }
            default -> msg = "";
        }
        for (ItemStack it : prizes) if (!p.getInventory().add(it)) p.drop(it, false);
        if (!prizes.isEmpty()) level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.5F, 1.5F);
        p.displayClientMessage(Component.literal(msg), true);
        results.put(p.getUUID(), msg);
    }

    /** 景品：台に入っていればそこから1つ。なければ屋台の食べ物 */
    private ItemStack prize(RandomSource r) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < items.getContainerSize(); i++) if (!items.getItem(i).isEmpty()) slots.add(i);
        if (!slots.isEmpty()) {
            int i = slots.get(r.nextInt(slots.size()));
            ItemStack one = items.getItem(i).split(1);
            items.setChanged();
            return one;
        }
        Item[] foods = {FestivalFoods.TAKOYAKI.get(), FestivalFoods.RINGO_AME.get(), FestivalFoods.WATAAME.get(), FestivalFoods.RAMUNE.get(),
                FestivalFoods.CHOCO_BANANA.get(), FestivalFoods.TAIYAKI.get(), FestivalFoods.KAKIGORI.get()};
        return new ItemStack(foods[r.nextInt(foods.length)]);
    }

    @Override
    public CompoundTag view(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putInt("price", price);
        t.putString("priceText", Money.text(price));
        t.putString("wallet", Money.text(Money.walletInChips(p)));
        t.putBoolean("op", p.hasPermissions(2));
        Session s = sessions.get(p.getUUID());
        if (s != null) t.putLong("seed", s.seed());
        String res = results.remove(p.getUUID());
        if (res != null) t.putString("result", res);
        int stock = 0;
        for (int i = 0; i < items.getContainerSize(); i++) stock += items.getItem(i).getCount();
        t.putInt("stock", stock);
        return t;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putInt("price", price);
        NonNullList<ItemStack> l = NonNullList.withSize(27, ItemStack.EMPTY);
        for (int i = 0; i < 27; i++) l.set(i, items.getItem(i));
        ContainerHelper.saveAllItems(tag, l, reg);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        price = tag.contains("price") ? tag.getInt("price") : 10;
        NonNullList<ItemStack> l = NonNullList.withSize(27, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, l, reg);
        for (int i = 0; i < 27; i++) items.setItem(i, l.get(i));
    }
}
