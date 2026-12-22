package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.armor.ArmorStyle;
import com.chigusa.jsncraft.armor.JobArmorItem;
import com.chigusa.jsncraft.armor.ModArmor;
import com.chigusa.jsncraft.smithing.SmithingService;
import com.chigusa.jsncraft.weapon.ModWeapons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * ハクスラ装備：職業防具・職業武器に付く、ランダムなレア度と能力。
 * ・レア度：コモン 50% / アンコモン 30% / レア 14% / スーパーレア 5% / レジェンド 1%（天井 50 回）
 * ・能力の数：1 / 2 / 3 / 4 / 4＋レジェンド専用1つ。数値はレア度が高いほど幅の上のほうが出る
 * ・拾った装備は「未鑑定」。工房の親方で鑑定すると決まる
 * 中身はアイテムの custom_data の "jsn_affix" に入れる：{u: 未鑑定か, r: レア度, a: [{id, v}]}
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Affixes {
    public static final String KEY = "jsn_affix";
    public static final String[] RARITY_NAME = {"コモン", "アンコモン", "レア", "スーパーレア", "レジェンド"};
    public static final ChatFormatting[] RARITY_COLOR = {ChatFormatting.WHITE, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE, ChatFormatting.GOLD};
    public static final int[] RARITY_WEIGHT = {50, 30, 14, 5, 1};
    /** 試練の塔の宝物庫から出た未鑑定（ふつう / 強化の試練） */
    public static final int[] TOWER_WEIGHT = {45, 30, 17, 6, 2}, OMINOUS_WEIGHT = {20, 30, 30, 15, 5};

    /** 未鑑定の出どころ（0 ふつう / 1 塔 / 2 強化の試練）に合わせたレア度の重み */
    public static int[] weightsFor(ItemStack s) {
        CustomData cd = s.get(DataComponents.CUSTOM_DATA);
        int src = cd == null ? 0 : cd.getUnsafe().getCompound(KEY).getInt("src");
        return src == 2 ? OMINOUS_WEIGHT : src == 1 ? TOWER_WEIGHT : RARITY_WEIGHT;
    }
    public static final int[] AFFIX_COUNT = {1, 2, 3, 4, 4};
    /** レア度ごとの数値の幅（0〜1 のどこからどこまで） */
    public static final int PITY = 50;
    public static final int LEGEND = 4;

    /** 能力：A 防具 / W 武器。step は数値の刻み（0.5 なら 0.5 刻み）。percent は % 表示 */
    public record Affix(String id, String name, String attribute, AttributeModifier.Operation op, double min, double max, double step,
                        String kinds, boolean percent, boolean legend) {
        public Optional<Holder.Reference<Attribute>> holder() {
            if (attribute.isEmpty()) return Optional.empty();
            return BuiltInRegistries.ATTRIBUTE.getHolder(ResourceKey.create(Registries.ATTRIBUTE, ResourceLocation.parse(attribute)));
        }

        public String format(double v) {
            if (attribute.isEmpty() && min == max && max == 1 && !percent) return "";
            String sign = v >= 0 ? "+" : "";
            if (percent) return sign + Math.round(v * 1000) / 10.0 + "%";
            return sign + (v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(Math.round(v * 10) / 10.0));
        }
    }

    public static final Map<String, Affix> AFFIXES = new LinkedHashMap<>();
    private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE;
    private static final AttributeModifier.Operation MUL = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

    private static void a(String id, String name, String attr, AttributeModifier.Operation op, double min, double max, double step, String kinds, boolean pct) {
        AFFIXES.put(id, new Affix(id, name, attr, op, min, max, step, kinds, pct, false));
    }

    private static void legend(String id, String name, String attr, AttributeModifier.Operation op, double min, double max, double step, String kinds, boolean pct) {
        AFFIXES.put(id, new Affix(id, name, attr, op, min, max, step, kinds, pct, true));
    }

    static {
        // 防具
        a("hp", "最大HP", "minecraft:generic.max_health", ADD, 1, 10, 1, "A", false);
        a("mana", "最大マナ", "jsn_craft:max_mana", ADD, 2, 12, 1, "A", false);
        a("stamina", "最大スタミナ", "jsn_craft:max_stamina", ADD, 2, 12, 1, "A", false);
        a("armor", "防御力", "minecraft:generic.armor", ADD, 0.5, 3, 0.5, "A", false);
        a("tough", "防具強度", "minecraft:generic.armor_toughness", ADD, 0.5, 3, 0.5, "A", false);
        a("speed", "移動速度", "minecraft:generic.movement_speed", MUL, 0.01, 0.05, 0.01, "A", true);
        a("fall", "落下ダメージ", "minecraft:generic.fall_damage_multiplier", ADD, -0.05, -0.25, 0.01, "A", true);
        a("kb", "ノックバック耐性", "minecraft:generic.knockback_resistance", ADD, 0.02, 0.10, 0.01, "A", true);
        a("stamina_regen", "スタミナ回復", "jsn_craft:stamina_regen", MUL, 0.03, 0.15, 0.01, "A", true);
        a("stamina_cost", "スタミナ消費軽減", "jsn_craft:stamina_cost_reduction", ADD, 0.02, 0.08, 0.01, "A", true);
        a("oxygen", "水中呼吸", "minecraft:generic.oxygen_bonus", ADD, 1, 3, 1, "A", false);
        a("step", "段差のぼり", "minecraft:generic.step_height", ADD, 0.2, 0.5, 0.1, "A", false);
        a("dodge", "ドッジロールの距離", "jsn_craft:dodge_distance", ADD, 0.05, 0.20, 0.01, "A", true);
        a("blast_kb", "爆発ノックバック耐性", "minecraft:generic.explosion_knockback_resistance", ADD, 0.05, 0.20, 0.01, "A", true);
        a("burn", "炎上時間", "minecraft:generic.burning_time", ADD, -0.10, -0.40, 0.01, "A", true);
        // 武器
        a("magic", "魔力", "jsn_craft:magic_power", ADD, 0.02, 0.08, 0.01, "W", true);
        a("cast", "詠唱速度", "jsn_craft:cast_speed", ADD, 0.02, 0.08, 0.01, "W", true);
        a("heal", "回復量", "jsn_craft:healing_power", ADD, 0.03, 0.10, 0.01, "W", true);
        a("crit_dmg", "会心ダメージ", "jsn_craft:crit_damage", ADD, 0.05, 0.20, 0.01, "W", true);
        a("atk_speed", "攻撃速度", "minecraft:generic.attack_speed", MUL, 0.02, 0.08, 0.01, "W", true);
        a("reach", "リーチ", "minecraft:player.entity_interaction_range", ADD, 0.2, 0.8, 0.1, "W", false);
        a("fortune", "採掘の幸運", "jsn_craft:mining_fortune", ADD, 0.05, 0.15, 0.01, "W", true);
        a("attack", "攻撃力", "minecraft:generic.attack_damage", ADD, 0.5, 3, 0.5, "W", false);
        a("crit", "会心率", "jsn_craft:crit_chance", ADD, 0.01, 0.05, 0.01, "W", true);
        a("skill", "スキルダメージ", "jsn_craft:skill_damage", ADD, 0.01, 0.06, 0.01, "W", true);
        a("cdr", "クールタイム短縮", "jsn_craft:cooldown_reduction", ADD, 0.01, 0.05, 0.01, "W", true);
        a("mining", "採掘速度", "minecraft:player.block_break_speed", MUL, 0.05, 0.20, 0.01, "W", true);
        // どちらでも
        a("mana_regen", "マナ回復", "jsn_craft:mana_regen", MUL, 0.03, 0.15, 0.01, "AW", true);
        a("durable", "壊れにくい", "jsn_craft:tool_durability", ADD, 0.05, 0.25, 0.01, "AW", true);
        a("jobxp", "職業経験値", "jsn_craft:job_xp_bonus", ADD, 0.01, 0.03, 0.01, "AW", true);
        a("luck", "幸運", "minecraft:generic.luck", ADD, 0.5, 2, 0.5, "AW", false);
        // レジェンド専用
        legend("giant", "【巨人殺し】ボスへのダメージ", "jsn_craft:boss_damage", ADD, 0.15, 0.25, 0.01, "W", true);
        legend("vampire", "【吸血】与えたダメージで回復", "jsn_craft:lifesteal", ADD, 0.02, 0.04, 0.01, "W", true);
        legend("deadly", "【必殺】会心ダメージ", "jsn_craft:crit_damage", ADD, 0.30, 0.50, 0.01, "W", true);
        legend("sage", "【賢者】クールタイム短縮", "jsn_craft:cooldown_reduction", ADD, 0.08, 0.12, 0.01, "AW", true);
        legend("titan", "【巨躯】最大HP", "minecraft:generic.max_health", ADD, 8, 12, 1, "A", false);
        legend("bulwark", "【鉄壁】被ダメージ軽減", "jsn_craft:damage_reduction", ADD, 0.04, 0.06, 0.01, "A", true);
        // 条件つき（属性ではなく、出来事で効く。attribute は表示用のダミー）
        legend("last_stand", "【背水】HP3割以下で与えるダメージ", "", ADD, 0.20, 0.20, 0.01, "AW", true);
        legend("undying", "【不屈】倒れる一撃をHP1で耐える（5分に1回）", "", ADD, 1, 1, 1, "A", false);
        legend("guardian_angel", "【守護天使】仲間を起こす時間が半分", "", ADD, 1, 1, 1, "AW", false);
        legend("phoenix", "【不死鳥】倒れたとき全回復で復活（10分に1回）", "", ADD, 1, 1, 1, "A", false);
        legend("gale", "【疾風】倒すと3秒間すばやくなる", "", ADD, 1, 1, 1, "AW", false);
        legend("mana_drain", "【吸魔】倒すとマナが戻る", "", ADD, 3, 6, 1, "W", false);
        legend("overflow", "【魔力暴走】マナ満タンで与えるダメージ", "", ADD, 0.25, 0.25, 0.01, "W", true);
        legend("thorns", "【反射】近接ダメージを返す", "", ADD, 0.10, 0.20, 0.01, "A", true);
        legend("thunder", "【雷鳴】攻撃の5%で雷が落ちる", "", ADD, 1, 1, 1, "W", false);
        legend("chain_crit", "【連撃】会心のあと、次の会心率", "", ADD, 0.50, 0.50, 0.01, "W", true);
        legend("hunter", "【狩人の目】未鑑定の装備が出やすい", "", ADD, 0.01, 0.01, 0.01, "AW", true);
        legend("golden", "【黄金律】倒すとたまにチップ", "", ADD, 1, 3, 1, "AW", false);
    }

    // ---------------- 職業装備の一覧 ----------------

    public record Gear(Item item, int tier, ArmorStyle style, String kind) {}

    private static List<Gear> gear;

    public static List<Gear> gear() {
        if (gear != null) return gear;
        List<Gear> out = new ArrayList<>();
        for (DeferredItem<JobArmorItem> d : ModArmor.ITEMS) {
            JobArmorItem it = d.get();
            out.add(new Gear(it, it.tier, it.style, "A"));
        }
        weapons(out, ModWeapons.STAFFS, ArmorStyle.MAGE);
        weapons(out, ModWeapons.GRIMOIRES, ArmorStyle.ELEMENTALIST);
        weapons(out, ModWeapons.HOLY_STAFFS, ArmorStyle.HEALER);
        weapons(out, ModWeapons.JOB_AXES, ArmorStyle.AXEMAN);
        weapons(out, ModWeapons.JOB_SWORDS, ArmorStyle.SHIELD_KNIGHT);   // 騎士剣は盾騎士の武器
        weapons(out, ModWeapons.KATANAS, ArmorStyle.WARRIOR);
        for (var k : com.chigusa.jsncraft.weapon.evo.EvoTable.ALL) {   // 分岐ツリーの武器（7段階。防具も7段階）
            var n = ((com.chigusa.jsncraft.weapon.evo.EvoItem) k.get()).node();
            int t = n.tier();
            ArmorStyle st = switch (n.w()) {
                case KATANA -> ArmorStyle.WARRIOR;
                case SHIELD, SWORD -> ArmorStyle.SHIELD_KNIGHT;
                case TRIDENT, SPEAR -> ArmorStyle.LANCER;
                case AXE -> ArmorStyle.AXEMAN;
                case DAGGER -> ArmorStyle.ASSASSIN;
                case GAUNTLET -> ArmorStyle.BRAWLER;
                case WHIP -> ArmorStyle.BEAST;
                case CARDS -> ArmorStyle.GAMBLER;
                case BOW -> ArmorStyle.ARCHER;
                case STAFF -> ArmorStyle.MAGE;
                case GRIMOIRE -> ArmorStyle.ELEMENTALIST;
                case HOLY -> ArmorStyle.HEALER;
                case SCYTHE -> ArmorStyle.NECRO;   // 大鎌：工房で作る・能力付与はできる（宝箱・鑑定には出ない）
            };
            out.add(new Gear(k.get(), t, st, "W"));
        }
        weapons(out, ModWeapons.JOB_BOWS, ArmorStyle.ARCHER);
        weapons(out, ModWeapons.TOWER_SHIELDS, ArmorStyle.SHIELD_KNIGHT);
        weapons(out, ModWeapons.SPEARS, ArmorStyle.LANCER);
        weapons(out, ModWeapons.SEA_TRIDENTS, ArmorStyle.LANCER);
        weapons(out, ModWeapons.GAUNTLETS, ArmorStyle.BRAWLER);
        weapons(out, ModWeapons.DAGGERS, ArmorStyle.ASSASSIN);
        weapons(out, ModWeapons.WHIPS, ArmorStyle.BEAST);
        weapons(out, ModWeapons.CARDS, ArmorStyle.GAMBLER);
        gear = out;
        return out;
    }

    private static <T extends Item> void weapons(List<Gear> out, List<DeferredItem<T>> list, ArmorStyle style) {
        for (int i = 0; i < list.size(); i++) out.add(new Gear(list.get(i).get(), i + 1, style, "W"));
    }

    public static Gear gearOf(Item item) {
        for (Gear g : gear()) if (g.item() == item) return g;
        return null;
    }

    public static boolean isGear(ItemStack s) {
        return !s.isEmpty() && gearOf(s.getItem()) != null;
    }

    /** 未鑑定の防具か武器（トルネコ風。中身は鑑定で決まる）。防具 55% / 武器 45% */
    public static ItemStack unidentified(RandomSource r, String place, int lo, int hi, int src) {
        return UnidentifiedItem.make(r.nextFloat() < 0.55F, place, lo, hi, src);
    }

    /** 鑑定したときの中身：kind（A/W）の段階 lo〜hi の職業装備（favor の職業 30%） */
    public static ItemStack pickGear(RandomSource r, String kind, int lo, int hi, ArmorStyle favor) {
        List<Gear> pool = new ArrayList<>();
        boolean fav = favor != null && r.nextFloat() < 0.3F;
        for (Gear g : gear()) {
            if (!g.kind().equals(kind) || g.tier() < lo || g.tier() > hi || !droppable(g)) continue;
            if (fav && g.style() != favor) continue;
            pool.add(g);
        }
        if (pool.isEmpty()) for (Gear g : gear()) if (g.kind().equals(kind) && g.tier() >= lo && g.tier() <= hi && droppable(g)) pool.add(g);
        if (pool.isEmpty()) return ItemStack.EMPTY;
        return new ItemStack(resolve(r, pool.get(r.nextInt(pool.size()))));
    }

    /** ランダムな職業装備（段階 lo〜hi）。favor の職業だけ 30% で出やすく */
    public static ItemStack randomGear(RandomSource r, int lo, int hi, ArmorStyle favor) {
        List<Gear> pool = new ArrayList<>();
        boolean fav = favor != null && r.nextFloat() < 0.3F;
        for (Gear g : gear()) {
            if (g.tier() < lo || g.tier() > hi || !droppable(g)) continue;
            if (fav && g.style() != favor) continue;
            pool.add(g);
        }
        if (pool.isEmpty()) for (Gear g : gear()) if (g.tier() >= lo && g.tier() <= hi && droppable(g)) pool.add(g);
        if (pool.isEmpty()) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(resolve(r, pool.get(r.nextInt(pool.size()))));
        setUnidentified(s);
        return s;
    }

    /** 分岐ツリーへ移った、前の武器の並び（先頭は今もツリーのはじまり） */
    private static List<? extends DeferredItem<?>> oldList(com.chigusa.jsncraft.weapon.evo.EvoTree.W w) {
        return switch (w) {
            case KATANA -> ModWeapons.KATANAS;
            case SHIELD -> ModWeapons.TOWER_SHIELDS;
            case SWORD -> ModWeapons.JOB_SWORDS;
            case TRIDENT -> ModWeapons.SEA_TRIDENTS;
            case AXE -> ModWeapons.JOB_AXES;
            case SPEAR -> ModWeapons.SPEARS;
            case DAGGER -> ModWeapons.DAGGERS;
            case GAUNTLET -> ModWeapons.GAUNTLETS;
            case WHIP -> ModWeapons.WHIPS;
            case CARDS -> ModWeapons.CARDS;
            case BOW -> ModWeapons.JOB_BOWS;
            case STAFF -> ModWeapons.STAFFS;
            case GRIMOIRE -> ModWeapons.GRIMOIRES;
            case HOLY -> ModWeapons.HOLY_STAFFS;
            case SCYTHE -> List.of();
        };
    }

    /**
     * 拾える・鑑定で出る装備か。前の鉄〜星銀の刀・大盾・騎士剣・三叉槍は出ない（分岐ツリーへ）。
     * 分岐ツリーの武器は本数が多いので、その段階の「代表の1本」だけを抽選に入れ、当たったら同じ段階の武器からランダムに選ぶ。
     */
    private static boolean droppable(Gear g) {
        if (g.style() != null && g.style().secret()) return false;   // かくし職業の装備は拾えない（秘密がばれないように）
        if (g.item() instanceof com.chigusa.jsncraft.weapon.evo.EvoItem k) {
            var same = com.chigusa.jsncraft.weapon.evo.EvoTable.sameTier(k.node().w(), k.node().tier());
            return !same.isEmpty() && same.get(0) == g.item();   // 段階ごとの先頭だけ
        }
        for (var w : com.chigusa.jsncraft.weapon.evo.EvoTree.W.values()) {
            var list = oldList(w);
            for (int i = 1; i < list.size(); i++) if (list.get(i).get() == g.item()) return false;
        }
        return true;
    }

    private static net.minecraft.world.item.Item resolve(RandomSource r, Gear g) {
        if (!(g.item() instanceof com.chigusa.jsncraft.weapon.evo.EvoItem k)) return g.item();
        var n = k.node();
        // ごくまれに、前の武器（同じ段階の好きな武器と交換できる「当たり」）
        var list = oldList(n.w());
        for (int i = 1; i < list.size(); i++) {
            var old = com.chigusa.jsncraft.weapon.evo.EvoTree.OLD.get(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(list.get(i).get()).toString());
            if (old != null && old.tier() == n.tier() && r.nextFloat() < 0.03F) return list.get(i).get();
        }
        List<net.minecraft.world.item.Item> same = com.chigusa.jsncraft.weapon.evo.EvoTable.sameTier(n.w(), n.tier());
        return same.get(r.nextInt(same.size()));
    }

    // ---------------- 読み書き ----------------

    public record Rolled(String id, double value) {}

    public record Data(boolean unidentified, int rarity, List<Rolled> affixes) {}

    public static Data read(ItemStack s) {
        CustomData cd = s.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        CompoundTag t = cd.getUnsafe();
        if (!t.contains(KEY)) return null;
        CompoundTag c = t.getCompound(KEY);
        List<Rolled> list = new ArrayList<>();
        for (Tag e : c.getList("a", Tag.TAG_COMPOUND)) {
            CompoundTag ec = (CompoundTag) e;
            if (AFFIXES.containsKey(ec.getString("id"))) list.add(new Rolled(ec.getString("id"), ec.getDouble("v")));
        }
        return new Data(c.getBoolean("u"), Math.max(0, Math.min(LEGEND, c.getInt("r"))), list);
    }

    public static void write(ItemStack s, Data d) {
        CompoundTag c = new CompoundTag();
        c.putBoolean("u", d.unidentified());
        c.putInt("r", d.rarity());
        ListTag lt = new ListTag();
        for (Rolled r : d.affixes()) {
            CompoundTag e = new CompoundTag();
            e.putString("id", r.id());
            e.putDouble("v", r.value());
            lt.add(e);
        }
        c.put("a", lt);
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.put(KEY, c));
    }

    public static void setUnidentified(ItemStack s) {
        write(s, new Data(true, 0, List.of()));
    }

    public static void setUnidentified(ItemStack s, int src) {
        setUnidentified(s);
        if (src > 0) CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.getCompound(KEY).putInt("src", src));
    }

    public static boolean isUnidentified(ItemStack s) {
        Data d = read(s);
        return d != null && d.unidentified();
    }

    // ---------------- 抽選 ----------------

    public static int rollRarity(RandomSource r, int[] weights) {
        int sum = 0;
        for (int w : weights) sum += w;
        int x = r.nextInt(sum);
        for (int i = 0; i < weights.length; i++) {
            x -= weights[i];
            if (x < 0) return i;
        }
        return 0;
    }

    /** 天井つきのレア度（作る・鑑定するたびに目盛りが1たまる。50回目はレジェンド） */
    public static int rollWithPity(ServerPlayer p, int[] weights) {
        CompoundTag t = p.getPersistentData();
        int count = t.getInt("jsn_affix_pity") + 1;
        int r = count >= PITY ? LEGEND : rollRarity(p.getRandom(), weights);
        t.putInt("jsn_affix_pity", r == LEGEND ? 0 : count);
        return r;
    }

    public static int pity(ServerPlayer p) {
        return p.getPersistentData().getInt("jsn_affix_pity");
    }

    /** 数値はレア度に関係なく、幅の中から完全にランダム（レア度で変わるのは能力の数とレジェンド能力） */
    public static double rollValue(RandomSource r, Affix a, int rarity) {
        double t = r.nextDouble();
        double v = a.min() + (a.max() - a.min()) * t;
        double step = a.step();
        v = Math.round(v / step) * step;
        if (Math.abs(v) < Math.abs(a.min())) v = a.min();
        return Math.round(v * 1000) / 1000.0;
    }

    /** 新しい能力を1つ（同じ種類は付けない） */
    public static Rolled rollAffix(RandomSource r, String kind, int rarity, boolean legendOnly, Set<String> exclude) {
        List<Affix> pool = new ArrayList<>();
        for (Affix a : AFFIXES.values()) {
            if (a.legend() != legendOnly || !a.kinds().contains(kind) || exclude.contains(a.id())) continue;
            pool.add(a);
        }
        if (pool.isEmpty()) return null;
        Affix a = pool.get(r.nextInt(pool.size()));
        return new Rolled(a.id(), rollValue(r, a, rarity));
    }

    /** レア度 rarity で能力を全部決める */
    public static Data roll(RandomSource r, String kind, int rarity) {
        List<Rolled> list = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < AFFIX_COUNT[rarity]; i++) {
            Rolled x = rollAffix(r, kind, rarity, false, used);
            if (x == null) break;
            list.add(x);
            used.add(x.id());
        }
        if (rarity == LEGEND) {
            Rolled x = rollAffix(r, kind, rarity, true, used);
            if (x != null) list.add(x);
        }
        return new Data(false, rarity, list);
    }

    public static String kindOf(ItemStack s) {
        Gear g = gearOf(s.getItem());
        return g == null ? "W" : g.kind();
    }

    // ---------------- 効果 ----------------

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent event) {
        ItemStack st = event.getItemStack();
        Data d = read(st);
        if (d == null || d.unidentified()) return;
        EquipmentSlotGroup group = SmithingService.groupOf(st);
        int i = 0;
        for (Rolled r : d.affixes()) {
            Affix a = AFFIXES.get(r.id());
            i++;
            if (a == null) continue;   // 条件つき（attribute なし）は AffixDrops / Legends で
            int idx = i;
            a.holder().ifPresent(h -> event.addModifier(h,
                    new AttributeModifier(JsnCraft.id("affix/" + group.getSerializedName() + "_" + idx + "_" + a.id()), r.value(), a.op()), group));
        }
    }

    /** 装備している能力 id の合計（武器は手に持っているときだけ、防具は着ているときだけ） */
    public static double sum(net.minecraft.world.entity.player.Player p, String id) {
        double sum = 0;
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            ItemStack st = p.getItemBySlot(slot);
            Data d = read(st);
            if (d == null || d.unidentified()) continue;
            if (!SmithingService.groupOf(st).test(slot)) continue;
            for (Rolled r : d.affixes()) if (r.id().equals(id)) sum += r.value();
        }
        return sum;
    }

    public static double lastStand(ServerPlayer p) {
        return sum(p, "last_stand");
    }

    // ---------------- 表示 ----------------

    public static List<Component> lines(ItemStack s) {
        List<Component> out = new ArrayList<>();
        Data d = read(s);
        if (d == null) return out;
        if (d.unidentified()) {
            int[] w = weightsFor(s);
            out.add(Component.literal("◆ 未鑑定 ─ 能力：？？？").withStyle(ChatFormatting.DARK_PURPLE));
            if (w == OMINOUS_WEIGHT) out.add(Component.literal("  強化の試練の宝物庫から（レア度が出やすい）").withStyle(ChatFormatting.RED));
            else if (w == TOWER_WEIGHT) out.add(Component.literal("  試練の塔の宝物庫から（レア度が少し出やすい）").withStyle(ChatFormatting.YELLOW));
            out.add(Component.literal("  工房の親方に鑑定してもらおう").withStyle(ChatFormatting.DARK_GRAY));
            return out;
        }
        out.add(Component.literal("◆ " + RARITY_NAME[d.rarity()]).withStyle(RARITY_COLOR[d.rarity()], ChatFormatting.BOLD));
        for (Rolled r : d.affixes()) {
            Affix a = AFFIXES.get(r.id());
            if (a == null) continue;
            MutableComponent c = Component.literal("  " + a.name() + " " + a.format(r.value()));
            out.add(c.withStyle(a.legend() ? ChatFormatting.GOLD : ChatFormatting.BLUE));
        }
        return out;
    }

    public static Component rarityName(int r) {
        return Component.literal(RARITY_NAME[r]).withStyle(RARITY_COLOR[r]);
    }

    private Affixes() {}
}
