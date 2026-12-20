package com.chigusa.jsncraft.combat;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.dex.MonsterDex;
import com.chigusa.jsncraft.dex.MonsterDexData;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * ボスの「弱点」と「いまひとつ」。
 * ・属性（火・氷・雷・風・地・水・闇・光）：弱点なら 1.2倍、いまひとつなら 0.8倍
 * ・攻撃の種類（物理・魔法）：弱点なら 1.1倍、いまひとつなら 0.9倍
 * 無属性と星は属性の相性を受けない（種類の相性だけ受ける）。
 * 見つけた相性は、その人の図鑑にだけ記録される（ほかの人には見えない）。
 * 戦っている途中は、当てて見つけた相性だけが記録される。倒すと、戦った人と近く（48マス）にいた人全員の図鑑に全部の相性が記録される。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Affinity {

    public enum Kind { PHYS, MAGIC }

    /** 属性のある武器（刀の分岐ルートなど）はこれを実装する */
    public interface Elemental {
        Elem element(ItemStack stack);
    }

    public static final float ELEM_WEAK = 1.2F, ELEM_RESIST = 0.8F, KIND_WEAK = 1.1F, KIND_RESIST = 0.9F;

    /** 今の攻撃が魔法なら、その属性（魔法の当たり判定の間だけ立てる） */
    private static final ThreadLocal<Elem> MAGIC = new ThreadLocal<>();
    /** 今のダメージの相性：1=弱点、-1=いまひとつ、0=ふつう（ダメージの数字の色に使う） */
    public static final ThreadLocal<Integer> RESULT = ThreadLocal.withInitial(() -> 0);

    /** 今当てている魔法の属性（魔法でなければ null） */
    public static Elem currentMagic() {
        return MAGIC.get();
    }

    /** 魔法の攻撃として当てる */
    public static void magic(Elem el, Runnable hit) {
        Elem prev = MAGIC.get();
        MAGIC.set(el == null ? Elem.NONE : el);
        try {
            hit.run();
        } finally {
            MAGIC.set(prev);
        }
    }

    // ================= 相性表 =================

    public record Profile(Set<Elem> weak, Set<Elem> resist, Kind weakKind, Kind resistKind) {}

    private static final Map<String, Profile> TABLE = new HashMap<>();

    private static Set<Elem> s(Elem... e) {
        return e.length == 0 ? EnumSet.noneOf(Elem.class) : EnumSet.of(e[0], e);
    }

    private static void put(String id, Set<Elem> weak, Set<Elem> resist, Kind weakKind, Kind resistKind) {
        TABLE.put("jsnboss:" + id, new Profile(weak, resist, weakKind, resistKind));
    }

    private static void put(String id, Set<Elem> weak, Set<Elem> resist) {
        put(id, weak, resist, null, null);
    }

    private static void group(Set<Elem> weak, Set<Elem> resist, Kind weakKind, Kind resistKind, String... ids) {
        for (String id : ids) put(id, weak, resist, weakKind, resistKind);
    }

    static {
        // ---- ボス
        put("fire_knight", s(Elem.WATER, Elem.ICE), s(Elem.FIRE));
        put("ice_witch", s(Elem.FIRE), s(Elem.ICE, Elem.WATER), null, Kind.MAGIC);
        put("zombie_king", s(Elem.LIGHT, Elem.FIRE), s(Elem.DARK));
        put("dark_mage", s(Elem.LIGHT), s(Elem.DARK), null, Kind.MAGIC);
        put("blade_dragon", s(Elem.LIGHT, Elem.THUNDER), s(Elem.DARK), null, Kind.PHYS);
        put("white_fox", s(Elem.DARK), s(Elem.LIGHT));
        put("wind_cat", s(Elem.EARTH), s(Elem.WIND));
        put("thunder_lion", s(Elem.EARTH), s(Elem.THUNDER));
        put("rock_giant", s(Elem.WATER, Elem.ICE), s(Elem.THUNDER, Elem.FIRE), Kind.MAGIC, Kind.PHYS);
        put("ender_sentinel", s(Elem.LIGHT), s(Elem.DARK));
        put("creeper_mother", s(Elem.WATER), s(Elem.FIRE));
        put("fenrir", s(Elem.FIRE), s(Elem.ICE));
        put("iron_spider", s(Elem.THUNDER, Elem.WATER), s(Elem.FIRE), Kind.MAGIC, Kind.PHYS);
        put("fallen_valkyrie", s(Elem.LIGHT), s(Elem.DARK, Elem.WIND));
        put("yggdrasil", s(Elem.FIRE), s(Elem.EARTH, Elem.WATER));
        put("yggdrasil_spirit", s(Elem.FIRE, Elem.DARK), s(Elem.LIGHT));
        put("night_bird", s(Elem.THUNDER, Elem.LIGHT), s(Elem.WIND, Elem.DARK));
        put("giant_frog", s(Elem.THUNDER), s(Elem.WATER));
        put("kelpie", s(Elem.THUNDER, Elem.EARTH), s(Elem.WATER, Elem.FIRE));
        put("skeleton_twin_sword", s(Elem.LIGHT), s(Elem.DARK));
        put("skeleton_twin_bow", s(Elem.LIGHT), s(Elem.DARK));
        put("skeleton_knight", s(Elem.LIGHT), s(Elem.DARK, Elem.ICE));
        put("minotaur", s(Elem.WIND), s(Elem.EARTH), null, Kind.PHYS);
        put("minotaur_axe", s(Elem.WIND), s(Elem.EARTH), null, Kind.PHYS);
        put("minotaur_bow", s(Elem.EARTH), s(Elem.WIND));
        put("minotaur_magic", s(Elem.DARK), s(Elem.LIGHT), Kind.PHYS, Kind.MAGIC);
        put("mushroom_king", s(Elem.FIRE, Elem.WIND), s(Elem.EARTH, Elem.WATER));
        put("mushroom_minion", s(Elem.FIRE), s());
        put("ascended_dragon", s(Elem.LIGHT), s(Elem.DARK, Elem.FIRE));
        put("kaguya", s(Elem.DARK), s(Elem.LIGHT), null, Kind.MAGIC);
        put("gyokuto", s(Elem.DARK), s(Elem.LIGHT));
        put("moon_envoy", s(Elem.DARK), s(Elem.LIGHT));
        // ---- エンドの外側の島
        put("utsuro_musha", s(Elem.LIGHT), s(Elem.DARK));
        put("utsuro_taisho", s(Elem.LIGHT, Elem.THUNDER), s(Elem.DARK), null, Kind.PHYS);
        put("uki_tourou", s(Elem.WATER), s(Elem.FIRE));
        put("oo_tourou", s(Elem.WATER, Elem.WIND), s(Elem.FIRE, Elem.DARK), Kind.PHYS, Kind.MAGIC);
        put("shishou_kui", s(Elem.EARTH), s(Elem.ICE));
        put("shishou_joou", s(Elem.EARTH, Elem.FIRE), s(Elem.ICE, Elem.LIGHT), Kind.MAGIC, Kind.PHYS);
        put("tokoyo_mamoribito", s(Elem.DARK), s(Elem.LIGHT, Elem.WIND));
        // ---- 強い敵（ダンジョンのエリート）
        put("blade_wyvern", s(Elem.THUNDER), s(Elem.WIND));
        put("blackwing_attendant", s(Elem.LIGHT), s(Elem.DARK));
        put("foxfire_maiden", s(Elem.WATER), s(Elem.FIRE));
        put("treant_warden", s(Elem.FIRE), s(Elem.EARTH));
        // ---- ダンジョンの敵（ダンジョンごとにまとめて）
        group(s(Elem.WATER, Elem.ICE), s(Elem.FIRE), null, null,
                "cinder_bat", "ember_imp", "flame_eye", "flame_squire", "lava_armor");
        group(s(Elem.FIRE), s(Elem.ICE, Elem.WATER), null, null,
                "frost_knight", "frost_maiden", "frost_sprite", "frostfang_bear", "icicle_crawler", "pack_alpha");
        group(s(Elem.LIGHT, Elem.FIRE), s(Elem.DARK), null, null,
                "bone_juggernaut", "crawling_bones", "grave_reaper", "grave_wisp", "rotting_guard");
        group(s(Elem.LIGHT), s(Elem.DARK), null, null,
                "dark_eye", "grimoire", "shade_imp", "shadow_apprentice", "shadow_assassin");
        group(s(Elem.EARTH), s(Elem.WIND), null, null,
                "gale_eagle", "gale_weasel", "tornado_spirit", "whirl_lynx", "wind_puff");
        group(s(Elem.EARTH), s(Elem.THUNDER), null, null,
                "spark_jelly", "storm_lizard", "thunder_lioness", "volt_beetle", "volt_sentinel");
        group(s(Elem.WATER), s(Elem.THUNDER), null, Kind.PHYS,
                "boulder_golem", "burrow_mole", "clay_brute", "pebble_golem", "stone_tortoise");
        group(s(Elem.LIGHT), s(Elem.DARK), null, null,
                "rift_wraith", "void_scout", "void_shard", "void_stalker", "watcher_mote");
        group(s(Elem.FIRE), s(Elem.WATER, Elem.EARTH), null, null,
                "mushroom_soldier", "seed_squirrel", "spore_nursery", "thorn_stag", "venus_snapper");
        group(s(Elem.THUNDER, Elem.WATER), s(Elem.FIRE), Kind.MAGIC, null,
                "clockwork_mouse", "cog_tank", "mini_drone", "recon_drone", "steam_automaton");
    }

    public static Profile profile(EntityType<?> t) {
        return TABLE.get(BuiltInRegistries.ENTITY_TYPE.getKey(t).toString());
    }

    public static Profile profile(String id) {
        return TABLE.get(id);
    }

    // ================= ダメージ =================

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncoming(LivingIncomingDamageEvent e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide) return;
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        Profile pr = TABLE.get(id);
        if (pr == null) return;
        DamageSource src = e.getSource();
        if (!(src.getEntity() instanceof ServerPlayer p)) return;
        FOUGHT.computeIfAbsent(target, k -> new java.util.HashSet<>()).add(p.getUUID());

        Elem el;
        Kind kind;
        Elem m = MAGIC.get();
        if (m != null) {
            kind = Kind.MAGIC;
            el = m;
        } else {
            kind = Kind.PHYS;
            el = src.getDirectEntity() == p ? weaponElem(p.getMainHandItem().isEmpty()
                    ? com.chigusa.jsncraft.weapon.GauntletItem.equipped(p) : p.getMainHandItem()) : Elem.NONE;
        }

        float mult = 1F;
        List<String> good = new ArrayList<>(), bad = new ArrayList<>(), keys = new ArrayList<>();
        if (el != Elem.NONE && el != Elem.STAR) {
            if (pr.weak().contains(el)) {
                mult *= ELEM_WEAK;
                good.add(name(el));
                keys.add(id + "|w|" + el.name());
            } else if (pr.resist().contains(el)) {
                mult *= ELEM_RESIST;
                bad.add(name(el));
                keys.add(id + "|r|" + el.name());
            }
        }
        if (pr.weakKind() == kind) {
            mult *= KIND_WEAK;
            good.add(name(kind));
            keys.add(id + "|w|" + kind.name());
        } else if (pr.resistKind() == kind) {
            mult *= KIND_RESIST;
            bad.add(name(kind));
            keys.add(id + "|r|" + kind.name());
        }
        if (keys.isEmpty()) return;

        e.setAmount(e.getAmount() * mult);
        RESULT.set(mult > 1.01F ? 1 : mult < 0.99F ? -1 : 0);
        feedback(p, target, good, bad);
        learn(p, target, keys, good, bad);
    }

    /** 相性表のある敵ごとに、攻撃した人 */
    private static final Map<LivingEntity, Set<UUID>> FOUGHT = new WeakHashMap<>();

    /** 倒したら、戦った人と近くにいた人全員の図鑑に全部の相性を記録する */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide) return;
        Set<UUID> who = FOUGHT.remove(target);
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        Profile pr = TABLE.get(id);
        if (pr == null) return;
        if (who == null) who = new java.util.HashSet<>();
        if (e.getSource().getEntity() instanceof ServerPlayer killer) who.add(killer.getUUID());
        // 近くにいた人（回復役など、攻撃していない仲間も）
        for (var pl : target.level().players())
            if (pl instanceof ServerPlayer sp && !sp.isSpectator() && sp.distanceToSqr(target) < 48 * 48) who.add(sp.getUUID());
        for (UUID u : who) {
            if (!(target.level().getPlayerByUUID(u) instanceof ServerPlayer p)) continue;
            MonsterDexData d = MonsterDex.data(p);
            boolean any = false;
            for (Elem el : pr.weak()) any |= d.learn(id + "|w|" + el.name());
            for (Elem el : pr.resist()) any |= d.learn(id + "|r|" + el.name());
            if (pr.weakKind() != null) any |= d.learn(id + "|w|" + pr.weakKind().name());
            if (pr.resistKind() != null) any |= d.learn(id + "|r|" + pr.resistKind().name());
            if (!any) continue;
            String[] t = dexParts(p, id);
            p.sendSystemMessage(Component.literal("[図鑑] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(target.getType().getDescription().getString() + "の相性をすべて記録した！ ").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("弱点：" + t[0] + (t[1].isEmpty() ? "" : "　いまひとつ：" + t[1])).withStyle(ChatFormatting.YELLOW)));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
    }

    private static Elem weaponElem(ItemStack s) {
        if (s.getItem() instanceof Elemental el) {
            Elem x = el.element(s);
            return x == null ? Elem.NONE : x;
        }
        return Elem.NONE;
    }

    private static final String LAST = "jsn_affinity_msg";

    /** 「弱点！」「いまひとつ…」を画面の下に出す（連続で出すぎないように少し間をあける） */
    private static void feedback(ServerPlayer p, LivingEntity target, List<String> good, List<String> bad) {
        long now = p.level().getGameTime();
        if (now - p.getPersistentData().getLong(LAST) < 15) return;
        p.getPersistentData().putLong(LAST, now);
        Component msg;
        if (!good.isEmpty() && bad.isEmpty()) {
            msg = Component.literal("弱点！ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(String.join("・", good) + "がよく効いている").withStyle(ChatFormatting.YELLOW));
            p.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.3F);
        } else if (good.isEmpty()) {
            msg = Component.literal("いまひとつ… ").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD)
                    .append(Component.literal(String.join("・", bad) + "は効きにくい").withStyle(ChatFormatting.DARK_GRAY));
            p.level().playSound(null, target.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.6F, 1.4F);
        } else {
            msg = Component.literal(String.join("・", good) + "は効く・" + String.join("・", bad) + "は効きにくい").withStyle(ChatFormatting.YELLOW);
        }
        p.displayClientMessage(msg, true);
    }

    /** 初めて見つけた相性を、その人の図鑑に書く */
    private static void learn(ServerPlayer p, LivingEntity target, List<String> keys, List<String> good, List<String> bad) {
        MonsterDexData d = MonsterDex.data(p);
        boolean any = false;
        for (String k : keys) any |= d.learn(k);
        if (!any) return;
        String who = target.getType().getDescription().getString();
        StringBuilder sb = new StringBuilder();
        if (!good.isEmpty()) sb.append("「").append(String.join("・", good)).append("」が弱点");
        if (!bad.isEmpty()) {
            if (sb.length() > 0) sb.append("、");
            sb.append("「").append(String.join("・", bad)).append("」はいまひとつ");
        }
        p.sendSystemMessage(Component.literal("[図鑑] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(who + "は" + sb + "だとわかった！").withStyle(ChatFormatting.WHITE)));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    // ================= 図鑑の表示 =================

    /** 図鑑の「弱点」欄。見つけていないものは「？？？」。相性表にない敵は null */
    public static String dexText(ServerPlayer p, String id) {
        String[] t = dexParts(p, id);
        if (t == null) return null;
        return t[1].isEmpty() ? t[0] : t[0] + "　いまひとつ：" + t[1];
    }

    /** {弱点, いまひとつ}。見つけていないものは「？？？」。相性表にない敵は null */
    public static String[] dexParts(ServerPlayer p, String id) {
        Profile pr = TABLE.get(id);
        if (pr == null) return null;
        MonsterDexData d = MonsterDex.data(p);
        List<String> w = new ArrayList<>(), r = new ArrayList<>();
        int wUnknown = 0, rUnknown = 0;
        for (Elem el : pr.weak()) { if (d.knows(id + "|w|" + el.name())) w.add(name(el)); else wUnknown++; }
        if (pr.weakKind() != null) { if (d.knows(id + "|w|" + pr.weakKind().name())) w.add(name(pr.weakKind())); else wUnknown++; }
        for (Elem el : pr.resist()) { if (d.knows(id + "|r|" + el.name())) r.add(name(el)); else rUnknown++; }
        if (pr.resistKind() != null) { if (d.knows(id + "|r|" + pr.resistKind().name())) r.add(name(pr.resistKind())); else rUnknown++; }
        for (int i = 0; i < wUnknown; i++) w.add("？？？");
        for (int i = 0; i < rUnknown; i++) r.add("？？？");
        return new String[]{w.isEmpty() ? "なし" : String.join("・", w), String.join("・", r)};
    }

    /** 相性表に載っている敵（図鑑の並び順） */
    public static List<String> ids() {
        List<String> out = new ArrayList<>(TABLE.keySet());
        out.sort(null);
        return out;
    }

    public static String name(Elem el) {
        return switch (el) {
            case FIRE -> "火";
            case ICE -> "氷";
            case THUNDER -> "雷";
            case WIND -> "風";
            case EARTH -> "地";
            case WATER -> "水";
            case DARK -> "闇";
            case LIGHT -> "光";
            case STAR -> "星";
            case NONE -> "無";
        };
    }

    public static String name(Kind k) {
        return k == Kind.PHYS ? "物理" : "魔法";
    }

    private Affinity() {}
}
