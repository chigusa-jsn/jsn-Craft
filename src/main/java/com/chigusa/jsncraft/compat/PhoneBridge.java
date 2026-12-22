package com.chigusa.jsncraft.compat;

import com.chigusa.jsncraft.casino.Chips;
import com.chigusa.jsncraft.data.PlayerJobData;
import com.chigusa.jsncraft.job.JobDefinition;
import com.chigusa.jsncraft.job.JobManager;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.job.JobType;
import com.chigusa.jsncraft.skill.SkillDefinition;
import com.chigusa.jsncraft.skill.SkillManager;
import com.chigusa.jsncraft.skill.SkillService;
import com.chigusa.jsncraft.stat.ResourceService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * jsn-Phone（スマホ）とのつなぎ。どちらのMODも、相手がいなくても動くようにリフレクションで呼び合う。
 * ・スマホの「jsn-Craft」アプリ → {@link #info(ServerPlayer)} を呼んで、職業・スキル・カジノの記録をもらう
 * ・jsn-Craft → {@link #news} でスマホの「お知らせ」に載せる
 */
public final class PhoneBridge {
    private static Method newsMethod;
    private static boolean tried;

    /** スマホのお知らせに載せる（jsn-Phone がなければ何もしない） */
    public static void news(ServerPlayer p, String text, String kind) {
        if (!tried) {
            tried = true;
            if (ModList.get().isLoaded("jsn_phone")) {
                try {
                    newsMethod = Class.forName("com.chigusa.jsnphone.PhoneApi").getMethod("news", ServerPlayer.class, String.class, String.class);
                } catch (Throwable ignored) {
                }
            }
        }
        if (newsMethod == null) return;
        try {
            newsMethod.invoke(null, p, text, kind);
        } catch (Throwable ignored) {
        }
    }

    // ---------------- スマホチェスト・通知（掲示板から使う） ----------------
    private static Method depositMethod, notifyMethod;
    private static boolean triedChest;

    private static void findChest() {
        if (triedChest) return;
        triedChest = true;
        if (!ModList.get().isLoaded("jsn_phone")) return;
        try {
            Class<?> api = Class.forName("com.chigusa.jsnphone.PhoneApi");
            depositMethod = api.getMethod("deposit", net.minecraft.server.MinecraftServer.class, java.util.UUID.class, net.minecraft.world.item.ItemStack.class);
            notifyMethod = api.getMethod("notify", ServerPlayer.class, String.class, String.class, String.class);
        } catch (Throwable ignored) {
        }
    }

    /** スマホチェストが使えるか（jsn-Phone の新しい版が入っているか） */
    public static boolean hasPhone() {
        findChest();
        return depositMethod != null;
    }

    /** スマホチェストに届ける。入らなかった分（jsn-Phone がなければ全部）を返す */
    public static net.minecraft.world.item.ItemStack deposit(net.minecraft.server.MinecraftServer server, java.util.UUID to, net.minecraft.world.item.ItemStack stack) {
        findChest();
        if (depositMethod == null) return stack;
        try {
            return (net.minecraft.world.item.ItemStack) depositMethod.invoke(null, server, to, stack);
        } catch (Throwable t) {
            return stack;
        }
    }

    /** スマホに通知を出す（jsn-Phone がなければ何もしない） */
    public static void notify(ServerPlayer p, String title, String text) {
        findChest();
        if (notifyMethod == null) return;
        try {
            notifyMethod.invoke(null, p, "bulletin", title, text);
        } catch (Throwable ignored) {
        }
    }

    // ---------------- カジノの記録（プレイヤーのデータに残す） ----------------
    private static CompoundTag casino(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains("jsn_casino_stats")) root.put("jsn_casino_stats", new CompoundTag());
        return root.getCompound("jsn_casino_stats");
    }

    public static void casinoPlayed(ServerPlayer p, long bet, long won) {
        CompoundTag t = casino(p);
        t.putLong("plays", t.getLong("plays") + 1);
        t.putLong("bet", t.getLong("bet") + bet);
        t.putLong("won", t.getLong("won") + won);
        if (won > t.getLong("best")) t.putLong("best", won);
        if (won >= bet * 10 && won >= 50) t.putLong("jackpots", t.getLong("jackpots") + 1);
    }

    // ---------------- スマホの「チップ」アプリ ----------------
    /** action: get / charge（持ち物を全部入れる）/ withdraw（amount 枚を実物に）/ auto（amount=1 でオン）
     *  / buy（口座のお金 → チップ）/ sell（チップ → 口座のお金）。1枚 ＝ 鉄コイン1枚 */
    public static String chips(ServerPlayer p, String action, long amount) {
        JsonObject o = new JsonObject();
        com.chigusa.jsncraft.casino.ChipBank bank = com.chigusa.jsncraft.casino.ChipBank.get(p.server);
        switch (action) {
            case "charge" -> {
                long n = Chips.charge(p);
                if (n > 0) {
                    o.addProperty("msg", String.format("%,d 枚をスマホに入れたよ", n));
                    if (!bank.auto(p.getUUID())) bank.setAuto(p.getUUID(), true);   // はじめて入れたら、勝ち分もスマホへ
                } else o.addProperty("error", "持ち物にチップがないよ");
            }
            case "withdraw" -> {
                if (Chips.withdraw(p, amount)) o.addProperty("msg", String.format("%,d 枚を引き出したよ", amount));
                else o.addProperty("error", "スマホの中のチップが足りないよ");
            }
            case "auto" -> bank.setAuto(p.getUUID(), amount == 1);
            case "buy" -> {   // 口座（なければ財布・持ち物のお金）→ スマホのチップ
                if (amount <= 0 || amount > 1_000_000) break;
                boolean ok = com.chigusa.jsncraft.casino.Money.bankTake(p, amount * com.chigusa.jsncraft.casino.Money.COPPER_PER_CHIP)
                        || com.chigusa.jsncraft.casino.Money.pay(p, amount);
                if (ok) {
                    bank.set(p.getUUID(), bank.balance(p.getUUID()) + amount);
                    o.addProperty("msg", String.format("%,d 枚に両替したよ", amount));
                } else o.addProperty("error", "お金が足りないよ");
            }
            case "sell" -> {  // スマホのチップ → 口座（口座がなければ財布）
                if (amount <= 0 || amount > bank.balance(p.getUUID())) {
                    o.addProperty("error", "スマホの中のチップが足りないよ");
                    break;
                }
                bank.set(p.getUUID(), bank.balance(p.getUUID()) - amount);
                if (!com.chigusa.jsncraft.casino.Money.bankGive(p, amount * com.chigusa.jsncraft.casino.Money.COPPER_PER_CHIP))
                    com.chigusa.jsncraft.casino.Money.give(p, amount);
                o.addProperty("msg", String.format("%,d 枚をお金に戻したよ", amount));
            }
            default -> {}
        }
        o.addProperty("bank", bank.balance(p.getUUID()));
        o.addProperty("items", Chips.itemCount(p));
        o.addProperty("auto", bank.auto(p.getUUID()));
        long bc = com.chigusa.jsncraft.casino.Money.bankCopper(p);
        o.addProperty("money", bc < 0 ? -1 : bc / com.chigusa.jsncraft.casino.Money.COPPER_PER_CHIP);
        o.addProperty("wallet", com.chigusa.jsncraft.casino.Money.walletInChips(p));
        p.containerMenu.broadcastChanges();
        return o.toString();
    }

    // ---------------- スマホのアプリに渡す情報（JSONの文字） ----------------
    /** 「？？？」と「なし」以外が1つでもあれば true */
    private static boolean known(String list) {
        for (String x : list.split("・")) if (!x.isEmpty() && !x.equals("？？？") && !x.equals("なし")) return true;
        return false;
    }

    public static String info(ServerPlayer p) {
        JsonObject o = new JsonObject();
        PlayerJobData data = JobService.data(p);
        o.addProperty("title", data.getTitle());
        for (JobType type : new JobType[]{JobType.COMBAT, JobType.LIFE}) {
            ResourceLocation id = data.getJob(type);
            JobDefinition def = id == null ? null : JobManager.INSTANCE.get(id);
            JsonObject j = new JsonObject();
            if (def != null) {
                var prog = data.progress(id);
                j.addProperty("name", def.name().getString());
                j.addProperty("level", prog.level);
                j.addProperty("max", def.maxLevel());
                j.addProperty("xp", prog.xp);
                j.addProperty("next", prog.level >= def.maxLevel() ? 0 : JobService.xpForNextLevel(def, prog.level));
            }
            o.add(type == JobType.COMBAT ? "combat" : "life", j);
        }
        // これまで就いた職業
        JsonArray jobs = new JsonArray();
        for (Map.Entry<ResourceLocation, JobDefinition> e : JobManager.INSTANCE.all().entrySet()) {
            int lv = data.level(e.getKey());
            if (lv <= 0) continue;
            JsonObject j = new JsonObject();
            j.addProperty("name", e.getValue().name().getString());
            j.addProperty("type", e.getValue().type() == JobType.COMBAT ? "combat" : "life");
            j.addProperty("level", lv);
            j.addProperty("max", e.getValue().maxLevel());
            jobs.add(j);
        }
        o.add("jobs", jobs);
        // 弱点の図鑑（倒したか、相性を1つでも見つけた敵だけ。見つけていない相性は「？？？」）
        JsonArray dex = new JsonArray();
        var md = com.chigusa.jsncraft.dex.MonsterDex.data(p);
        for (String id : com.chigusa.jsncraft.combat.Affinity.ids()) {
            String[] t = com.chigusa.jsncraft.combat.Affinity.dexParts(p, id);
            int kills = md.kills(id);
            if (t == null || (kills == 0 && !known(t[0]) && !known(t[1]))) continue;
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id));
            JsonObject m = new JsonObject();
            m.addProperty("name", type.getDescription().getString());
            m.addProperty("kills", kills);
            m.addProperty("weak", t[0]);
            m.addProperty("resist", t[1]);
            dex.add(m);
        }
        o.add("dex", dex);
        // セットしているスキル
        JsonArray skills = new JsonArray();
        for (String s : SkillService.data(p).slots) {
            if (s == null || s.isEmpty()) continue;
            ResourceLocation id = ResourceLocation.tryParse(s);
            SkillDefinition def = id == null ? null : SkillManager.INSTANCE.get(id);
            if (def != null) skills.add(def.name().getString());
        }
        o.add("skills", skills);
        // ステータス
        JsonObject st = new JsonObject();
        st.addProperty("hp", Math.round(p.getHealth()));
        st.addProperty("maxHp", Math.round(p.getMaxHealth()));
        var r = ResourceService.get(p);
        st.addProperty("mana", Math.round(Math.max(0, r.mana)));
        st.addProperty("maxMana", Math.round(ResourceService.maxMana(p)));
        st.addProperty("stamina", Math.round(Math.max(0, r.stamina)));
        st.addProperty("maxStamina", Math.round(ResourceService.maxStamina(p)));
        st.addProperty("luck", Math.round(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.LUCK) * 10) / 10.0);
        o.add("stats", st);
        // カジノ
        CompoundTag t = casino(p);
        JsonObject c = new JsonObject();
        c.addProperty("chips", Chips.count(p));
        c.addProperty("plays", t.getLong("plays"));
        c.addProperty("bet", t.getLong("bet"));
        c.addProperty("won", t.getLong("won"));
        c.addProperty("best", t.getLong("best"));
        c.addProperty("jackpots", t.getLong("jackpots"));
        o.add("casino", c);
        return o.toString();
    }

    // ---------------- スマホの「武器の図鑑」（分岐ツリー） ----------------

    /** 武器ごとのツリー。自分が作ったことのない武器は名前を「？？？」で送る（ほかの人が作っても見えない） */
    public static String evo(ServerPlayer p) {
        JsonObject o = new JsonObject();
        JsonArray ws = new JsonArray();
        for (var w : com.chigusa.jsncraft.weapon.evo.EvoTree.W.values()) {
            if (!com.chigusa.jsncraft.weapon.evo.EvoTree.allowed(p, w)) continue;   // 大鎌は解放した人だけ
            JsonObject wo = new JsonObject();
            wo.addProperty("label", w.label);
            JsonArray nodes = new JsonArray();
            int found = 0, total = 0;
            for (var n : com.chigusa.jsncraft.weapon.evo.EvoTree.NODES.values()) {
                if (n.w() != w) continue;
                boolean start = n.kind() == com.chigusa.jsncraft.weapon.evo.EvoTree.Kind.START;
                boolean known = start || com.chigusa.jsncraft.weapon.evo.EvoTable.known(p, n.id());
                if (!start) {
                    total++;
                    if (known) found++;
                }
                JsonObject no = new JsonObject();
                no.addProperty("id", n.id());
                no.addProperty("parent", n.parent() == null ? "" : n.parent());
                no.addProperty("tier", n.tier());
                no.addProperty("known", known);
                no.addProperty("name", known ? n.name() : "？？？");
                String kind = switch (n.kind()) {
                    case MU -> "無";
                    case KIWAMI -> w.magic() ? "極・星" : "極";
                    case ELEM -> com.chigusa.jsncraft.combat.Affinity.name(n.elem());
                    default -> "";
                };
                no.addProperty("tag", n.style() + (kind.isEmpty() ? "" : (n.style().isEmpty() ? "" : "・") + kind));
                no.addProperty("elem", n.kind() == com.chigusa.jsncraft.weapon.evo.EvoTree.Kind.KIWAMI ? "kiwami" : n.elem().name().toLowerCase(java.util.Locale.ROOT));
                nodes.add(no);
            }
            wo.addProperty("found", found);
            wo.addProperty("total", total);
            wo.add("nodes", nodes);
            ws.add(wo);
        }
        o.add("weapons", ws);
        return o.toString();
    }

    // ---------------- スマホの「ビンゴ」アプリ ----------------
    /** action: get / reroll（cell 番目のマスを引き直す） */
    public static String bingo(ServerPlayer p, String action, long cell) {
        String err = null;
        if (action.equals("reroll")) err = com.chigusa.jsncraft.bingo.Bingo.reroll(p, (int) cell);
        com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(com.chigusa.jsncraft.bingo.Bingo.json(p)).getAsJsonObject();
        if (err != null) o.addProperty("error", err);
        else if (action.equals("reroll")) o.addProperty("msg", "お題を引き直したよ");
        return o.toString();
    }

    /** スマホでつぶやいた・メッセージを送った・写真を撮った（post / message / photo） */
    public static void bingoEvent(ServerPlayer p, String key) {
        com.chigusa.jsncraft.bingo.Bingo.external(p, key);
    }

    private PhoneBridge() {}
}
