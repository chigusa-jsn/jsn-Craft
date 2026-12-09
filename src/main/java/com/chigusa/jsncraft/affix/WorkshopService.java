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
 * 工房の親方：手に持った職業装備を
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

    public static void handle(ServerPlayer p, int action, int arg, String item) {
        String msg = switch (action) {
            case 0 -> appraise(p);
            case 1 -> shard(p);
            case 2 -> reroll(p, arg);
            case 3 -> upgrade(p);
            case 4 -> craft(p, item);
            default -> null;
        };
        send(p, false, msg);
    }

    // ---------------- 操作 ----------------

    private static String appraise(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (s.getItem() instanceof UnidentifiedItem ui) {
            UnidentifiedItem.Info info = UnidentifiedItem.info(s);
            int cost = UnidentifiedItem.cost(info);
            if (!Money.pay(p, cost)) return "§cお金が足りない（チップ" + cost + "枚分）";
            ItemStack gear = Affixes.pickGear(p.getRandom(), ui.kind, info.lo(), info.hi(), AffixDrops.favor(p));
            if (gear.isEmpty()) return "§c中身が見つからなかった…";
            int[] w = info.src() == 2 ? Affixes.OMINOUS_WEIGHT : info.src() == 1 ? Affixes.TOWER_WEIGHT : Affixes.RARITY_WEIGHT;
            int r = Affixes.rollWithPity(p, w);
            Affixes.write(gear, Affixes.roll(p.getRandom(), ui.kind, r));
            s.shrink(1);
            give(p, gear);
            celebrate(p, gear, r, "鑑定");
            return "§a鑑定した！ → " + gear.getHoverName().getString() + "（" + Affixes.RARITY_NAME[r] + "）";
        }
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        if (g == null || !Affixes.isUnidentified(s)) return "§c未鑑定の職業装備を手に持ってね";
        if (!Money.pay(p, appraiseCost(g.tier()))) return "§cお金が足りない（チップ" + appraiseCost(g.tier()) + "枚分）";
        int r = Affixes.rollWithPity(p, Affixes.weightsFor(s));
        Affixes.write(s, Affixes.roll(p.getRandom(), g.kind(), r));
        celebrate(p, s, r, "鑑定");
        return "§a鑑定した！ → " + Affixes.RARITY_NAME[r];
    }

    private static String shard(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        if (g == null) return "§c職業装備を手に持ってね";
        Affixes.Data d = Affixes.read(s);
        int rarity = d == null || d.unidentified() ? 0 : d.rarity();
        int n = SHARD_YIELD[rarity] * g.tier();
        s.shrink(1);
        give(p, new ItemStack(ModAffix.SHARD.get(), n));
        p.level().playSound(null, p.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
        return "§aかけらを " + n + " 個もらった";
    }

    private static String reroll(ServerPlayer p, int index) {
        ItemStack s = p.getMainHandItem();
        Affixes.Data d = Affixes.read(s);
        if (!Affixes.isGear(s) || d == null || d.unidentified()) return "§c鑑定ずみの職業装備を手に持ってね";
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
        ItemStack s = p.getMainHandItem();
        Affixes.Data d = Affixes.read(s);
        if (!Affixes.isGear(s) || d == null || d.unidentified()) return "§c鑑定ずみの職業装備を手に持ってね";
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
        if (g == null || g.tier() != 1) return "§cその装備は作れない";
        List<Ingredient> ings = ingredients(p, item);
        if (ings == null) return "§c作り方が見つからない";
        if (!hasAll(p, ings)) return "§c素材が足りない（ふつうの作り方の2倍）";
        if (Money.walletInChips(p) < CRAFT_CHIPS) return "§cお金が足りない（チップ" + CRAFT_CHIPS + "枚分）";
        if (!Money.pay(p, CRAFT_CHIPS)) return "§cお金が足りない";
        consumeAll(p, ings);
        ItemStack s = new ItemStack(item);
        int r = Affixes.rollWithPity(p, Affixes.RARITY_WEIGHT);
        Affixes.write(s, Affixes.roll(p.getRandom(), g.kind(), r));
        give(p, s);
        celebrate(p, s, r, "製作");
        return "§a作った！ → " + Affixes.RARITY_NAME[r];
    }

    private static void celebrate(ServerPlayer p, ItemStack s, int r, String what) {
        var level = p.serverLevel();
        if (r >= 3) level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, r == 4 ? 0.9F : 1.3F);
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

    /** 材料1つにつき2個ずつ */
    private static boolean hasAll(ServerPlayer p, List<Ingredient> ings) {
        Inventory inv = p.getInventory();
        int[] left = new int[inv.getContainerSize()];
        for (int i = 0; i < left.length; i++) left[i] = inv.getItem(i).getCount();
        for (Ingredient ing : ings) {
            int need = 2;
            for (int i = 0; i < left.length && need > 0; i++) {
                if (left[i] <= 0 || !ing.test(inv.getItem(i))) continue;
                int t = Math.min(need, left[i]);
                left[i] -= t;
                need -= t;
            }
            if (need > 0) return false;
        }
        return true;
    }

    private static void consumeAll(ServerPlayer p, List<Ingredient> ings) {
        Inventory inv = p.getInventory();
        for (Ingredient ing : ings) {
            int need = 2;
            for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (s.isEmpty() || !ing.test(s)) continue;
                int t = Math.min(need, s.getCount());
                s.shrink(t);
                need -= t;
            }
        }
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
        ItemStack s = p.getMainHandItem();
        Affixes.Gear g = Affixes.gearOf(s.getItem());
        o.addProperty("shards", count(p));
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
        for (Affixes.Gear cg : Affixes.gear()) {
            if (cg.tier() != 1) continue;
            List<Ingredient> ings = ingredients(p, cg.item());
            if (ings == null) continue;
            JsonObject c = new JsonObject();
            c.addProperty("item", BuiltInRegistries.ITEM.getKey(cg.item()).toString());
            c.addProperty("style", cg.style().jobName);
            c.addProperty("ok", hasAll(p, ings));
            StringBuilder sb = new StringBuilder();
            java.util.Map<String, Integer> need = new java.util.LinkedHashMap<>();
            for (Ingredient i : ings) {
                ItemStack[] items = i.getItems();
                String name = items.length == 0 ? "?" : items[0].getHoverName().getString();
                need.merge(name, 2, Integer::sum);
            }
            for (var e : need.entrySet()) sb.append(sb.length() > 0 ? "、" : "").append(e.getKey()).append("×").append(e.getValue());
            c.addProperty("cost", sb + "、チップ" + CRAFT_CHIPS + "枚分");
            craft.add(c);
        }
        o.add("craft", craft);
        PacketDistributor.sendToPlayer(p, new WorkshopPayloads.State(o.toString(), open));
    }

    private WorkshopService() {}
}
