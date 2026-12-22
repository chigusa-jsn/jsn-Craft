package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.casino.Money;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 工房の親方：持っている職業装備（一覧から選ぶ）を
 * ・鑑定（未鑑定 → レア度と能力が決まる。お金 10×段階）
 * ・かけらにする（レア度と段階でもらえる数が変わる）
 * ・振り直す（能力を1つ、同じレア度で引き直す。かけら8個）
 * ・格上げ（レア度を1段上げて、能力が1つ増える。かけら 10/20/40/80）
 * それと、段階1の職業装備を作る（ふつうの作り方の素材2倍＋お金30。作るとレア度と能力が付く）
 */
public final class WorkshopService {
    public static final int CRAFT_CHIPS = 30, REROLL_SHARDS = 8;
    public static final int[] UPGRADE_SHARDS = {10, 20, 40, 80};
    public static final int[] SHARD_YIELD = {1, 2, 4, 8, 16};

    public static int appraiseCost(int tier) {
        return 10 * tier;
    }

    public static void open(ServerPlayer p) {
        send(p, true, null);
    }

    /** 一覧で選んでいる持ち物の場所（人ごと） */
    private static final java.util.Map<java.util.UUID, Integer> SELECTED = new java.util.concurrent.ConcurrentHashMap<>();

    /** 工房で扱えるもの：職業装備か未鑑定品 */
    public static boolean isTarget(ItemStack s) {
        return !s.isEmpty() && (s.getItem() instanceof UnidentifiedItem || Affixes.gearOf(s.getItem()) != null);
    }

    /** 選んでいる場所。選んだ物がなくなっていたら、手に持った物か一番最初の装備 */
    private static int slot(ServerPlayer p) {
        Inventory inv = p.getInventory();
        Integer sel = SELECTED.get(p.getUUID());
        if (sel != null && sel >= 0 && sel < inv.getContainerSize() && isTarget(inv.getItem(sel))) return sel;
        if (isTarget(inv.getItem(inv.selected))) return inv.selected;
        for (int i = 0; i < inv.getContainerSize(); i++) if (isTarget(inv.getItem(i))) return i;
        return -1;
    }

    private static ItemStack target(ServerPlayer p) {
        int i = slot(p);
        return i < 0 ? ItemStack.EMPTY : p.getInventory().getItem(i);
    }

    /** 手に入れた物を選び直す（鑑定で中身が出てきたとき） */
    private static void selectSame(ServerPlayer p, ItemStack like) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (ItemStack.isSameItemSameComponents(inv.getItem(i), like)) { SELECTED.put(p.getUUID(), i); return; }
    }

    /** 「作る」タブで見ている職業と段階（人ごと） */
    private static final java.util.Map<java.util.UUID, Object[]> CRAFT_VIEW = new java.util.concurrent.ConcurrentHashMap<>();

    private static com.chigusa.jsncraft.armor.ArmorStyle viewStyle(ServerPlayer p) {
        Object[] v = CRAFT_VIEW.get(p.getUUID());
        if (v != null && styleOk(p, (com.chigusa.jsncraft.armor.ArmorStyle) v[0])) return (com.chigusa.jsncraft.armor.ArmorStyle) v[0];
        var f = AffixDrops.favor(p);
        return f == null || !styleOk(p, f) ? com.chigusa.jsncraft.armor.ArmorStyle.values()[0] : f;
    }

    /** かくし職業の装備は、解放した人にだけ見せる・作らせる */
    private static boolean styleOk(ServerPlayer p, com.chigusa.jsncraft.armor.ArmorStyle s) {
        return s == null || !s.secret() || com.chigusa.jsncraft.secret.Secrets.unlocked(p, com.chigusa.jsncraft.secret.Secrets.NECROMANCER);
    }

    private static int viewTier(ServerPlayer p) {
        Object[] v = CRAFT_VIEW.get(p.getUUID());
        return v == null ? 1 : (Integer) v[1];
    }

    public static void handle(ServerPlayer p, int action, int arg, String item) {
        if (action == 6) {
            var st = viewStyle(p);
            for (var x : com.chigusa.jsncraft.armor.ArmorStyle.values()) if (x.id.equals(item) && styleOk(p, x)) st = x;
            CRAFT_VIEW.put(p.getUUID(), new Object[]{st, Math.max(1, Math.min(4, arg))});
            send(p, false, null);
            return;
        }
        if (action == 5) {
            if (arg >= 0 && arg < p.getInventory().getContainerSize() && isTarget(p.getInventory().getItem(arg))) SELECTED.put(p.getUUID(), arg);
            send(p, false, null);
            return;
        }
        String msg = switch (action) {
            case 0 -> appraise(p);
            case 1 -> shard(p);
            case 2 -> reroll(p, arg);
            case 3 -> upgrade(p);
            case 4 -> craft(p, item);
            case 7 -> appraiseAll(p);
            default -> null;
        };
        send(p, false, msg);
    }

    // ---------------- 操作 ----------------

    /** まとめて鑑定のときは、1個ずつの音を鳴らさない（レジェンドだけは知らせる） */
    private static boolean bulk;
    private static int lastRarity = -1;

    /** その物が未鑑定か（未鑑定の箱・未鑑定の職業装備） */
    private static boolean unidentified(ItemStack s) {
        if (s.isEmpty()) return false;
        if (s.getItem() instanceof UnidentifiedItem) return true;
        return Affixes.gearOf(s.getItem()) != null && Affixes.isUnidentified(s);
    }

    private static int costOf(ItemStack s) {
        if (s.getItem() instanceof UnidentifiedItem) return UnidentifiedItem.cost(UnidentifiedItem.info(s)) * s.getCount();
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        return g == null ? 0 : appraiseCost(g.tier()) * s.getCount();
    }

    /** 持ち物（身につけている物はのぞく）の未鑑定を、数と合計のお金で */
    private static int[] unidentifiedTotal(ServerPlayer p) {
        int n = 0, cost = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (!unidentified(s)) continue;
            n += s.getCount();
            cost += costOf(s);
        }
        return new int[]{n, cost};
    }

    /** 持ち物の未鑑定をまとめて鑑定する（お金がなくなったらそこで止まる） */
    private static String appraiseAll(ServerPlayer p) {
        Inventory inv = p.getInventory();
        Integer keep = SELECTED.get(p.getUUID());
        int done = 0;
        int[] byRarity = new int[Affixes.RARITY_NAME.length];
        boolean broke = false;
        bulk = true;
        try {
            outer:
            for (int i = 0; i < 36; i++) {
                for (int guard = 0; guard < 64 && unidentified(inv.getItem(i)); guard++) {
                    SELECTED.put(p.getUUID(), i);
                    lastRarity = -1;
                    String m = appraise(p);
                    if (lastRarity < 0) {
                        if (m != null && m.contains("お金")) { broke = true; break outer; }
                        break;
                    }
                    done++;
                    byRarity[lastRarity]++;
                }
            }
        } finally {
            bulk = false;
        }
        if (keep != null) SELECTED.put(p.getUUID(), keep); else SELECTED.remove(p.getUUID());
        if (done == 0) return broke ? "§cお金が足りない" : "§c持ち物に未鑑定の装備がないよ";
        int best = 0;
        StringBuilder sb = new StringBuilder();
        for (int r = byRarity.length - 1; r >= 0; r--) {
            if (byRarity[r] == 0) continue;
            if (best == 0) best = r;
            if (sb.length() > 0) sb.append("・");
            sb.append(Affixes.RARITY_NAME[r]).append(byRarity[r]);
        }
        var level = p.serverLevel();
        level.playSound(null, p.blockPosition(), best >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1F, 1.1F);
        return "§a" + done + "個 鑑定した！（" + sb + "）" + (broke ? "§c お金が足りなくて途中で止めた" : "");
    }

    private static String appraise(ServerPlayer p) {
        ItemStack s = target(p);
        if (s.getItem() instanceof UnidentifiedItem ui) {
            UnidentifiedItem.Info info = UnidentifiedItem.info(s);
            int cost = UnidentifiedItem.cost(info);
            if (!Money.pay(p, cost)) return "§cお金が足りない（" + Money.text(cost) + "）";
            ItemStack gear = Affixes.pickGear(p.getRandom(), ui.kind, info.lo(), info.hi(), AffixDrops.favor(p));
            if (gear.isEmpty()) return "§c中身が見つからなかった…";
            int[] w = info.src() == 2 ? Affixes.OMINOUS_WEIGHT : info.src() == 1 ? Affixes.TOWER_WEIGHT : Affixes.RARITY_WEIGHT;
            int r = Affixes.rollWithPity(p, w);
            Affixes.write(gear, Affixes.roll(p.getRandom(), ui.kind, r));
            s.shrink(1);
            ItemStack like = gear.copy();
            give(p, gear);
            selectSame(p, like);
            celebrate(p, gear, r, "鑑定");
            lastRarity = r;
            return "§a鑑定した！ → " + gear.getHoverName().getString() + "（" + Affixes.RARITY_NAME[r] + "）";
        }
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        if (g == null || !Affixes.isUnidentified(s)) return "§c未鑑定の装備を選んでね";
        if (!Money.pay(p, appraiseCost(g.tier()))) return "§cお金が足りない（" + Money.text(appraiseCost(g.tier())) + "）";
        int r = Affixes.rollWithPity(p, Affixes.weightsFor(s));
        Affixes.write(s, Affixes.roll(p.getRandom(), g.kind(), r));
        celebrate(p, s, r, "鑑定");
        lastRarity = r;
        return "§a鑑定した！ → " + Affixes.RARITY_NAME[r];
    }

    private static String shard(ServerPlayer p) {
        ItemStack s = target(p);
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        if (g == null) return "§c職業装備を選んでね";
        Affixes.Data d = Affixes.read(s);
        int rarity = d == null || d.unidentified() ? 0 : d.rarity();
        int n = SHARD_YIELD[rarity] * g.tier();
        s.shrink(1);
        give(p, new ItemStack(ModAffix.SHARD.get(), n));
        p.level().playSound(null, p.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
        return "§aかけらを " + n + " 個もらった";
    }

    private static String reroll(ServerPlayer p, int index) {
        ItemStack s = target(p);
        Affixes.Data d = Affixes.read(s);
        if (!Affixes.isGear(s) || d == null || d.unidentified()) return "§c鑑定ずみの職業装備を選んでね";
        if (index < 0 || index >= d.affixes().size()) return "§c振り直す能力を選んでね";
        if (count(p) < REROLL_SHARDS) return "§cかけらが足りない（" + REROLL_SHARDS + "個）";
        Affixes.Rolled old = d.affixes().get(index);
        Affixes.Affix oa = Affixes.AFFIXES.get(old.id());
        Set<String> used = new HashSet<>();
        for (Affixes.Rolled r : d.affixes()) used.add(r.id());
        Affixes.Rolled nr = Affixes.rollAffix(p.getRandom(), Affixes.kindOf(s), d.rarity(), oa != null && oa.legend(), used);
        if (nr == null) nr = new Affixes.Rolled(old.id(), Affixes.rollValue(p.getRandom(), oa, d.rarity()));   // ほかがないなら数値だけ
        take(p, REROLL_SHARDS);
        List<Affixes.Rolled> list = new ArrayList<>(d.affixes());
        list.set(index, nr);
        Affixes.write(s, new Affixes.Data(false, d.rarity(), list));
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        Affixes.Affix na = Affixes.AFFIXES.get(nr.id());
        return "§a振り直した → " + (na == null ? nr.id() : na.name() + " " + na.format(nr.value()));
    }

    private static String upgrade(ServerPlayer p) {
        ItemStack s = target(p);
        Affixes.Data d = Affixes.read(s);
        if (!Affixes.isGear(s) || d == null || d.unidentified()) return "§c鑑定ずみの職業装備を選んでね";
        if (d.rarity() >= Affixes.LEGEND) return "§eもうレジェンドだ！";
        int cost = UPGRADE_SHARDS[d.rarity()];
        if (count(p) < cost) return "§cかけらが足りない（" + cost + "個）";
        take(p, cost);
        int nr = d.rarity() + 1;
        List<Affixes.Rolled> list = new ArrayList<>(d.affixes());
        Set<String> used = new HashSet<>();
        for (Affixes.Rolled r : list) used.add(r.id());
        String kind = Affixes.kindOf(s);
        while (list.size() < Affixes.AFFIX_COUNT[nr]) {
            Affixes.Rolled x = Affixes.rollAffix(p.getRandom(), kind, nr, false, used);
            if (x == null) break;
            list.add(x);
            used.add(x.id());
        }
        if (nr == Affixes.LEGEND) {
            Affixes.Rolled x = Affixes.rollAffix(p.getRandom(), kind, nr, true, used);
            if (x != null) list.add(x);
        }
        Affixes.write(s, new Affixes.Data(false, nr, list));
        celebrate(p, s, nr, "格上げ");
        return "§a格上げした！ → " + Affixes.RARITY_NAME[nr];
    }

    private static String craft(ServerPlayer p, String itemId) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        Item item = id == null ? null : BuiltInRegistries.ITEM.get(id);
        Affixes.Gear g = item == null ? null : Affixes.gearOf(item);
        if (g == null || !styleOk(p, g.style())) return "§cその装備は作れない";
        List<GearProduction.Need> needs = needsFor(p, item);
        if (needs == null) return "§cその装備は作れない";
        int chips = chipsFor(item);
        if (!hasNeeds(p, needs)) return "§c素材が足りない";
        if (Money.walletInChips(p) < chips) return "§cお金が足りない（" + Money.text(chips) + "）";
        if (!Money.pay(p, chips)) return "§cお金が足りない";
        consumeNeeds(p, needs);
        ItemStack s = new ItemStack(item);
        int r = Affixes.rollWithPity(p, Affixes.RARITY_WEIGHT);
        Affixes.write(s, Affixes.roll(p.getRandom(), g.kind(), r));
        give(p, s);
        celebrate(p, s, r, "製作");
        return "§a作った！ → " + Affixes.RARITY_NAME[r];
    }

    /** 作るのに要る素材：段階1は作業台の作り方の2倍、段階2〜4は生産レシピ */
    private static List<GearProduction.Need> needsFor(ServerPlayer p, Item item) {
        int tier = GearProduction.tierOf(item);
        if (tier >= 2) {
            GearProduction.Recipe r = GearProduction.recipe(item);
            return r == null ? null : r.needs();
        }
        if (tier != 1) return null;
        List<Ingredient> ings = ingredients(p, item);
        if (ings == null) return null;
        java.util.Map<String, GearProduction.Need> m = new java.util.LinkedHashMap<>();
        for (Ingredient i : ings) {
            ItemStack[] items = i.getItems();
            String key = items.length == 0 ? "minecraft:barrier" : BuiltInRegistries.ITEM.getKey(items[0].getItem()).toString();
            GearProduction.Need old = m.get(key);
            m.put(key, new GearProduction.Need(key, i, (old == null ? 0 : old.n()) + 2));
        }
        return new ArrayList<>(m.values());
    }

    private static int chipsFor(Item item) {
        int tier = GearProduction.tierOf(item);
        if (tier >= 2) {
            GearProduction.Recipe r = GearProduction.recipe(item);
            return r == null ? 0 : r.chips();
        }
        return CRAFT_CHIPS;
    }

    private static boolean hasNeeds(ServerPlayer p, List<GearProduction.Need> needs) {
        Inventory inv = p.getInventory();
        int[] left = new int[inv.getContainerSize()];
        for (int i = 0; i < left.length; i++) left[i] = inv.getItem(i).getCount();
        for (GearProduction.Need nd : needs) {
            int need = nd.n();
            for (int i = 0; i < left.length && need > 0; i++) {
                if (left[i] <= 0 || !nd.ing().test(inv.getItem(i))) continue;
                int t = Math.min(need, left[i]);
                left[i] -= t;
                need -= t;
            }
            if (need > 0) return false;
        }
        return true;
    }

    private static void consumeNeeds(ServerPlayer p, List<GearProduction.Need> needs) {
        Inventory inv = p.getInventory();
        for (GearProduction.Need nd : needs) {
            int need = nd.n();
            for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (s.isEmpty() || !nd.ing().test(s)) continue;
                int t = Math.min(need, s.getCount());
                s.shrink(t);
                need -= t;
            }
        }
    }

    private static int have(ServerPlayer p, Ingredient ing) {
        int n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (ing.test(inv.getItem(i))) n += inv.getItem(i).getCount();
        return n;
    }

    private static void celebrate(ServerPlayer p, ItemStack s, int r, String what) {
        var level = p.serverLevel();
        if (bulk && r < Affixes.LEGEND) return;   // まとめて鑑定：音は最後に1回。レジェンドだけはみんなに知らせる
        if (bulk) { }
        else if (r >= 3) level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, r == 4 ? 0.9F : 1.3F);
        else level.playSound(null, p.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1F, 1F);
        if (r == Affixes.LEGEND) {
            Component c = Component.literal("◆ " + p.getName().getString() + " が" + what + "で ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("レジェンド").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" の ").withStyle(ChatFormatting.GOLD)).append(s.getHoverName().copy().withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" を手に入れた！").withStyle(ChatFormatting.GOLD));
            p.server.getPlayerList().broadcastSystemMessage(c, false);
            com.chigusa.jsncraft.compat.PhoneBridge.news(p, p.getName().getString() + " がレジェンドの " + s.getHoverName().getString() + " を手に入れた！", "level");
        }
    }

    // ---------------- 素材 ----------------

    /** 段階1の作り方の材料（作業台のレシピ） */
    private static List<Ingredient> ingredients(ServerPlayer p, Item item) {
        for (RecipeHolder<CraftingRecipe> h : p.server.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack out = h.value().getResultItem(p.server.registryAccess());
            if (out.is(item)) {
                List<Ingredient> list = new ArrayList<>();
                for (Ingredient i : h.value().getIngredients()) if (!i.isEmpty()) list.add(i);
                return list;
            }
        }
        return null;
    }

    private static int count(ServerPlayer p) {
        return p.getInventory().countItem(ModAffix.SHARD.get());
    }

    private static void take(ServerPlayer p, int n) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(ModAffix.SHARD.get())) continue;
            int t = Math.min(n, s.getCount());
            s.shrink(t);
            n -= t;
        }
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    // ---------------- 画面に送る ----------------

    private static void send(ServerPlayer p, boolean open, String msg) {
        JsonObject o = new JsonObject();
        ItemStack s = target(p);
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        o.addProperty("shards", count(p));
        int[] un = unidentifiedTotal(p);
        o.addProperty("bulkN", un[0]);
        o.addProperty("bulkCost", un[1]);
        int sel = slot(p);
        o.addProperty("slot", sel);
        JsonArray list = new JsonArray();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (!isTarget(it)) continue;
            JsonObject e = new JsonObject();
            e.addProperty("slot", i);
            Affixes.Data dd = it.getItem() instanceof UnidentifiedItem ? null : Affixes.read(it);
            e.addProperty("r", it.getItem() instanceof UnidentifiedItem || dd != null && dd.unidentified() ? -2 : dd == null ? -1 : dd.rarity());
            list.add(e);
        }
        o.add("items", list);
        if (s.getItem() instanceof UnidentifiedItem) {
            UnidentifiedItem.Info info = UnidentifiedItem.info(s);
            JsonObject h = new JsonObject();
            h.addProperty("item", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
            h.addProperty("tier", info.hi());
            h.addProperty("unidentified", true);
            h.addProperty("rolled", false);
            h.addProperty("rarity", -1);
            h.add("affixes", new JsonArray());
            h.addProperty("appraise", UnidentifiedItem.cost(info));
            h.addProperty("shardYield", 0);
            h.addProperty("upgrade", -1);
            h.addProperty("place", UnidentifiedItem.placeName(info.place()) + "で見つけた（あと" + s.getCount() + "個）");
            o.add("held", h);
        }
        o.addProperty("pity", Affixes.pity(p));
        o.addProperty("pityMax", Affixes.PITY);
        o.addProperty("money", Money.walletInChips(p));
        if (msg != null) o.addProperty("msg", msg);
        if (g != null) {
            Affixes.Data d = Affixes.read(s);
            JsonObject h = new JsonObject();
            h.addProperty("item", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
            h.addProperty("tier", g.tier());
            boolean unid = d != null && d.unidentified();
            h.addProperty("unidentified", unid);
            h.addProperty("rolled", d != null && !unid);
            h.addProperty("rarity", d == null ? -1 : d.rarity());
            JsonArray a = new JsonArray();
            if (d != null && !unid) {
                for (Affixes.Rolled r : d.affixes()) {
                    Affixes.Affix af = Affixes.AFFIXES.get(r.id());
                    if (af == null) continue;
                    JsonObject x = new JsonObject();
                    x.addProperty("text", af.name() + " " + af.format(r.value()));
                    x.addProperty("legend", af.legend());
                    a.add(x);
                }
            }
            h.add("affixes", a);
            h.addProperty("appraise", appraiseCost(g.tier()));
            h.addProperty("shardYield", SHARD_YIELD[d == null || unid ? 0 : d.rarity()] * g.tier());
            h.addProperty("upgrade", d == null || unid || d.rarity() >= Affixes.LEGEND ? -1 : UPGRADE_SHARDS[d.rarity()]);
            o.add("held", h);
        }
        JsonArray craft = new JsonArray();
        var style = viewStyle(p);
        int tier = viewTier(p);
        o.addProperty("craftStyle", style.id);
        o.addProperty("necro", styleOk(p, com.chigusa.jsncraft.armor.ArmorStyle.NECRO));   // 作るタブに「死霊使い」のボタンを出す
        o.addProperty("craftTier", tier);
        List<Item> show = new ArrayList<>(GearProduction.weaponsOf(style, tier));
        show.addAll(GearProduction.armorOf(style, tier));
        for (Item it : show) {
            List<GearProduction.Need> needs = needsFor(p, it);
            if (needs == null) continue;
            JsonObject c = new JsonObject();
            c.addProperty("item", BuiltInRegistries.ITEM.getKey(it).toString());
            int chips = chipsFor(it);
            c.addProperty("ok", hasNeeds(p, needs) && Money.walletInChips(p) >= chips);
            // 素材の名前はサーバーだと英語になるので、IDだけ送って画面側で名前にする
            JsonArray na = new JsonArray();
            for (GearProduction.Need nd : needs) {
                JsonObject x = new JsonObject();
                x.addProperty("item", nd.key());
                x.addProperty("n", nd.n());
                x.addProperty("have", have(p, nd.ing()));
                na.add(x);
            }
            c.add("need", na);
            c.addProperty("chips", chips);
            craft.add(c);
        }
        o.add("craft", craft);
        PacketDistributor.sendToPlayer(p, new WorkshopPayloads.State(o.toString(), open));
    }

    private WorkshopService() {}
}
