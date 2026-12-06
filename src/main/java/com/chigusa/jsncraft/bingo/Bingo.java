package com.chigusa.jsncraft.bingo;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.data.PlayerJobData;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.job.JobType;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 週替わりビンゴ。毎週月曜の朝5時（ログインボーナスと同じ）に新しいカード。
 * 5×5（真ん中はフリー）。24マスのうち12個は全員共通（今週のお題）、12個は人ごとにランダム。並びも人ごとにバラバラ。
 * どのカードも「かんたん10・ふつう10・むずかしい4」。週に1回だけ、1マスのお題を引き直せる。
 * 1列そろうごとにチップ50枚＋今の職業の経験値、全部そろうと肩書《ビンゴマスター》とチップ500枚。
 * 職業に関係なく誰でもできるお題だけ。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Bingo {

    public record Task(String id, String label, String cat, int diff, boolean common, String key, int count) {}

    public static final Map<String, Task> TASKS = new LinkedHashMap<>();

    private static void t(String id, String label, String cat, int diff, boolean common, String key, int count) {
        TASKS.put(id, new Task(id, label, cat, diff, common, key, count));
    }

    static {
        // ⚔ 戦闘
        t("zombie20", "ゾンビを20体倒す", "戦闘", 0, true, "kill:minecraft:zombie", 20);
        t("skel15", "スケルトンを15体倒す", "戦闘", 0, false, "kill:minecraft:skeleton", 15);
        t("spider15", "クモを15体倒す", "戦闘", 0, false, "kill:minecraft:spider", 15);
        t("skill30", "スキルを30回使う", "戦闘", 0, true, "skill", 30);
        t("monster100", "モンスターを100体倒す", "戦闘", 1, true, "kill:@monster", 100);
        t("creeper10", "クリーパーを10体倒す", "戦闘", 1, false, "kill:minecraft:creeper", 10);
        t("enderman10", "エンダーマンを10体倒す", "戦闘", 1, false, "kill:minecraft:enderman", 10);
        t("ghast3", "ガストを3体倒す", "戦闘", 1, false, "kill:minecraft:ghast", 3);
        t("dungeon1", "ダンジョンを1回クリア", "戦闘", 1, true, "dungeon", 1);
        t("boss1", "ボスを1体倒す", "戦闘", 2, true, "boss", 1);
        t("witherskel5", "ウィザースケルトンを5体倒す", "戦闘", 2, false, "kill:minecraft:wither_skeleton", 5);
        t("blaze15", "ブレイズを15体倒す", "戦闘", 2, true, "kill:minecraft:blaze", 15);
        t("dungeonhard", "ダンジョンをハード以上でクリア", "戦闘", 2, true, "dungeon_hard", 1);
        t("dungeon3", "ダンジョンを3回クリア", "戦闘", 2, false, "dungeon", 3);
        t("shulker3", "シュルカーを3体倒す", "戦闘", 2, false, "kill:minecraft:shulker", 3);
        // 🔨 生活（誰でもできる作業）
        t("stone128", "石を128個掘る", "生活", 0, true, "break:#minecraft:base_stone_overworld", 128);
        t("log64", "原木を64個切る", "生活", 0, true, "break:#minecraft:logs", 64);
        t("dirt128", "土を128個掘る", "生活", 0, false, "break:#minecraft:dirt", 128);
        t("fish10", "釣りを10回", "生活", 0, true, "fish", 10);
        t("harvest32", "作物を32個収穫する", "生活", 0, false, "harvest", 32);
        t("smelt64", "かまどで64個焼く", "生活", 0, false, "smelt", 64);
        t("eat10", "何か食べ物を10回食べる", "生活", 0, false, "eat", 10);
        t("joblv1", "職業レベルを1上げる（どの職業でも）", "生活", 0, true, "joblevel", 1);
        t("ore50", "鉱石を50個掘る", "生活", 1, true, "break:#c:ores", 50);
        t("log256", "原木を256個切る", "生活", 1, false, "break:#minecraft:logs", 256);
        t("sand128", "砂を128個掘る", "生活", 1, false, "break:#minecraft:sand", 128);
        t("fish30", "釣りを30回", "生活", 1, false, "fish", 30);
        t("harvest200", "作物を200個収穫する", "生活", 1, false, "harvest", 200);
        t("breed10", "動物を10回繁殖させる", "生活", 1, false, "breed", 10);
        t("joblv3", "職業レベルを3上げる", "生活", 1, false, "joblevel", 3);
        t("diamond10", "ダイヤ鉱石を10個掘る", "生活", 2, true, "break:#c:ores/diamond", 10);
        t("quartz32", "ネザークォーツ鉱石を32個掘る", "生活", 2, false, "break:minecraft:nether_quartz_ore", 32);
        t("obsidian32", "黒曜石を32個掘る", "生活", 2, false, "break:minecraft:obsidian", 32);
        t("treasure1", "釣りで宝物を釣る（エンチャント本など）", "生活", 2, false, "fish_treasure", 1);
        // 🧭 探検
        t("nether", "ネザーに行く", "探検", 0, true, "nether", 1);
        t("deep", "洞窟でY0より下に行く", "探検", 0, false, "deep", 1);
        t("airship", "飛空艇に乗る", "探検", 0, false, "airship", 1);
        t("warp", "ワープを使う", "探検", 0, false, "warp", 1);
        t("end", "エンドに行く", "探検", 1, true, "end", 1);
        t("biome5", "バイオームを5種類まわる", "探検", 1, true, "biome", 5);
        t("quest3", "依頼を3つ達成する", "探検", 1, true, "quest", 3);
        t("deep2", "深い所（Y-50より下）へ行く", "探検", 2, false, "deep2", 1);
        t("biome10", "バイオームを10種類まわる", "探検", 2, false, "biome", 10);
        // 🎰 カジノ・遊び
        t("slot10", "スロットを10回まわす", "カジノ", 0, true, "slot_spin", 10);
        t("omikuji", "おみくじを引く", "カジノ", 0, true, "omikuji", 1);
        t("cardpack", "カードパックを1つ開ける", "カジノ", 0, false, "cardpack", 1);
        t("loginbonus", "ログインボーナスを受け取る", "カジノ", 0, false, "loginbonus", 1);
        t("slot3", "スロットで3つそろえる", "カジノ", 1, false, "slot_triple", 1);
        t("bj3", "ブラックジャックで3回勝つ", "カジノ", 1, false, "bj_win", 3);
        t("gacha5", "ガチャを5回引く", "カジノ", 1, false, "gacha", 5);
        t("poker2", "ポーカーでツーペア以上", "カジノ", 1, false, "poker_two", 1);
        t("pachislot", "パチスロでボーナスを引く", "カジノ", 2, false, "pachislot_bonus", 1);
        t("pachinko", "パチンコで大当たり", "カジノ", 2, false, "pachinko_hit", 1);
        t("cardsr", "SR以上のカードを引く", "カジノ", 2, false, "card_rare", 1);
        // 💬 交流
        t("post", "スマホでつぶやく", "交流", 0, true, "post", 1);
        t("message", "スマホでメッセージを送る", "交流", 0, false, "message", 1);
        t("photo", "スマホで写真を撮る", "交流", 0, false, "photo", 1);
        t("bulletin1", "掲示板の依頼を1つ達成", "交流", 1, true, "bulletin", 1);
        t("party10", "パーティーを組んで10分遊ぶ", "交流", 1, false, "party_min", 10);
        t("bulletin3", "掲示板の依頼を3つ達成", "交流", 2, false, "bulletin", 3);
    }

    /** 共通・ひとりずつのそれぞれの数（かんたん・ふつう・むずかしい） */
    private static final int[] COMMON_N = {5, 5, 2}, PERSONAL_N = {5, 5, 2};
    public static final int CENTER = 12;
    private static final int[][] LINES = {
            {0, 1, 2, 3, 4}, {5, 6, 7, 8, 9}, {10, 11, 12, 13, 14}, {15, 16, 17, 18, 19}, {20, 21, 22, 23, 24},
            {0, 5, 10, 15, 20}, {1, 6, 11, 16, 21}, {2, 7, 12, 17, 22}, {3, 8, 13, 18, 23}, {4, 9, 14, 19, 24},
            {0, 6, 12, 18, 24}, {4, 8, 12, 16, 20}};
    public static final int LINE_CHIPS = 50, LINE_XP = 150, FULL_CHIPS = 500;
    public static final String FULL_TITLE = "ビンゴマスター";
    private static final String KEY = "jsn_bingo";
    /** 今週いちばんにそろえた人（サーバーが動いている間だけ） */
    private static long firstWeek = -1;

    /** 週の番号（月曜の朝5時で切り替わる） */
    public static long week() {
        long day = com.chigusa.jsncraft.loginbonus.LoginBonus.today();
        return Math.floorDiv(day + 3, 7);   // 1970-01-01 は木曜
    }

    // ---------------- カードを作る ----------------

    private static List<Task> pick(Random r, List<Task> from, int diff, int n, Set<String> used) {
        List<Task> c = new ArrayList<>();
        for (Task t : from) if (t.diff() == diff && !used.contains(t.id())) c.add(t);
        Collections.shuffle(c, r);
        List<Task> out = new ArrayList<>(c.subList(0, Math.min(n, c.size())));
        for (Task t : out) used.add(t.id());
        return out;
    }

    /** 今週の共通のお題 */
    public static List<Task> commonTasks(long week) {
        Random r = new Random(week * 7919L + 17);
        List<Task> commons = new ArrayList<>();
        for (Task t : TASKS.values()) if (t.common()) commons.add(t);
        Set<String> used = new HashSet<>();
        List<Task> out = new ArrayList<>();
        for (int d = 0; d < 3; d++) out.addAll(pick(r, commons, d, COMMON_N[d], used));
        return out;
    }

    private static CompoundTag newCard(ServerPlayer p, long week) {
        Set<String> used = new HashSet<>();
        List<Task> cells = new ArrayList<>(commonTasks(week));
        Set<String> commonIds = new HashSet<>();
        for (Task t : cells) {
            used.add(t.id());
            commonIds.add(t.id());
        }
        Random r = new Random(week * 31L + p.getUUID().getMostSignificantBits() ^ p.getUUID().getLeastSignificantBits());
        List<Task> all = new ArrayList<>(TASKS.values());
        for (int d = 0; d < 3; d++) cells.addAll(pick(r, all, d, PERSONAL_N[d], used));
        Collections.shuffle(cells, r);
        cells.add(CENTER, null);   // 真ん中はフリー
        CompoundTag c = new CompoundTag();
        c.putLong("week", week);
        ListTag ids = new ListTag();
        for (Task t : cells) ids.add(StringTag.valueOf(t == null ? "" : t.id()));
        c.put("cells", ids);
        int[] prog = new int[25];
        c.putIntArray("prog", prog);
        c.putInt("done", 1 << CENTER);
        c.putInt("lines", 0);
        c.putBoolean("full", false);
        c.putBoolean("reroll", false);
        ListTag common = new ListTag();
        for (String id : commonIds) common.add(StringTag.valueOf(id));
        c.put("common", common);
        c.put("biomes", new ListTag());
        c.putInt("partyTicks", 0);
        return c;
    }

    /** このプレイヤーの今週のカード（なければ作る） */
    public static CompoundTag card(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        long w = week();
        CompoundTag c = root.getCompound(KEY);
        if (!c.contains("week") || c.getLong("week") != w) {
            c = newCard(p, w);
            root.put(KEY, c);
        }
        return c;
    }

    private static Task taskAt(CompoundTag c, int i) {
        String id = c.getList("cells", Tag.TAG_STRING).getString(i);
        return id.isEmpty() ? null : TASKS.get(id);
    }

    // ---------------- 進める ----------------

    /** key のお題を n 進める（target はマッチを見る関数） */
    private static void bump(ServerPlayer p, java.util.function.Predicate<String> keyMatch, int n) {
        if (p == null || n <= 0) return;
        CompoundTag c = card(p);
        int[] prog = c.getIntArray("prog");
        int done = c.getInt("done");
        boolean changed = false;
        for (int i = 0; i < 25; i++) {
            if ((done & (1 << i)) != 0) continue;
            Task t = taskAt(c, i);
            if (t == null || !keyMatch.test(t.key())) continue;
            prog[i] = Math.min(t.count(), prog[i] + n);
            changed = true;
            if (prog[i] >= t.count()) {
                done |= 1 << i;
                p.sendSystemMessage(Component.literal("🎯 ビンゴ：「" + t.label() + "」のマスが開いた！").withStyle(ChatFormatting.AQUA));
                p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.6F);
            }
        }
        if (!changed) return;
        c.putIntArray("prog", prog);
        c.putInt("done", done);
        checkLines(p, c);
    }

    public static void event(ServerPlayer p, String key, int n) {
        bump(p, k -> k.equals(key), n);
    }

    public static void event(ServerPlayer p, String key) {
        event(p, key, 1);
    }

    /** ほかの MOD（スマホ）から：post / message / photo */
    public static void external(ServerPlayer p, String key) {
        if (key.equals("post") || key.equals("message") || key.equals("photo")) event(p, key);
    }

    private static void checkLines(ServerPlayer p, CompoundTag c) {
        int done = c.getInt("done"), lines = c.getInt("lines");
        int newLines = 0;
        for (int l = 0; l < LINES.length; l++) {
            if ((lines & (1 << l)) != 0) continue;
            boolean all = true;
            for (int i : LINES[l]) if ((done & (1 << i)) == 0) all = false;
            if (all) {
                lines |= 1 << l;
                newLines++;
            }
        }
        c.putInt("lines", lines);
        for (int k = 0; k < newLines; k++) {
            com.chigusa.jsncraft.casino.Chips.give(p, LINE_CHIPS);
            PlayerJobData jobs = JobService.data(p);
            for (JobType type : JobType.values()) {
                ResourceLocation j = jobs.getJob(type);
                if (j != null) JobService.addXp(p, j, LINE_XP);
            }
            p.sendSystemMessage(Component.literal("★ ビンゴ！ 1列そろった！ チップ " + LINE_CHIPS + " 枚と職業の経験値をもらった").withStyle(ChatFormatting.GOLD));
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
        if (!c.getBoolean("full") && done == (1 << 25) - 1) {
            c.putBoolean("full", true);
            com.chigusa.jsncraft.casino.Chips.give(p, FULL_CHIPS);
            var q = com.chigusa.jsncraft.quest.QuestService.data(p);
            q.titles.add(FULL_TITLE);
            p.sendSystemMessage(Component.literal("★★ パーフェクトビンゴ！ 肩書《" + FULL_TITLE + "》とチップ " + FULL_CHIPS + " 枚をもらった！").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
            boolean first = firstWeek != c.getLong("week");
            firstWeek = c.getLong("week");
            com.chigusa.jsncraft.compat.PhoneBridge.news(p, p.getName().getString() + (first ? " が今週いちばんにビンゴを全部そろえた！" : " がビンゴを全部そろえた！"), "level");
        }
    }

    /** 週に1回だけ、まだ開いていない1マスのお題を引き直す（同じ難しさで、カードにないもの） */
    public static String reroll(ServerPlayer p, int i) {
        CompoundTag c = card(p);
        if (c.getBoolean("reroll")) return "引き直しは今週もう使ったよ";
        if (i < 0 || i >= 25 || i == CENTER || (c.getInt("done") & (1 << i)) != 0) return "そのマスは引き直せないよ";
        Task old = taskAt(c, i);
        if (old == null) return "そのマスは引き直せないよ";
        Set<String> inCard = new HashSet<>();
        for (int k = 0; k < 25; k++) {
            Task t = taskAt(c, k);
            if (t != null) inCard.add(t.id());
        }
        List<Task> cand = new ArrayList<>();
        for (Task t : TASKS.values()) if (t.diff() == old.diff() && !inCard.contains(t.id())) cand.add(t);
        if (cand.isEmpty()) return "ほかのお題がないよ";
        Task nt = cand.get(p.getRandom().nextInt(cand.size()));
        ListTag cells = c.getList("cells", Tag.TAG_STRING);
        cells.set(i, StringTag.valueOf(nt.id()));
        int[] prog = c.getIntArray("prog");
        prog[i] = 0;
        c.putIntArray("prog", prog);
        c.putBoolean("reroll", true);
        return null;
    }

    // ---------------- スマホに見せる ----------------

    public static String json(ServerPlayer p) {
        CompoundTag c = card(p);
        JsonObject o = new JsonObject();
        int[] prog = c.getIntArray("prog");
        int done = c.getInt("done");
        Set<String> common = new HashSet<>();
        for (Tag t : c.getList("common", Tag.TAG_STRING)) common.add(t.getAsString());
        JsonArray cells = new JsonArray();
        for (int i = 0; i < 25; i++) {
            JsonObject cell = new JsonObject();
            Task t = taskAt(c, i);
            if (t == null) {
                cell.addProperty("free", true);
            } else {
                cell.addProperty("label", t.label());
                cell.addProperty("cat", t.cat());
                cell.addProperty("diff", t.diff());
                cell.addProperty("cur", Math.min(prog[i], t.count()));
                cell.addProperty("need", t.count());
                cell.addProperty("common", common.contains(t.id()));
            }
            cell.addProperty("done", (done & (1 << i)) != 0);
            cells.add(cell);
        }
        o.add("cells", cells);
        o.addProperty("lines", Integer.bitCount(c.getInt("lines")));
        o.addProperty("full", c.getBoolean("full"));
        o.addProperty("reroll", !c.getBoolean("reroll"));
        o.addProperty("lineChips", LINE_CHIPS);
        o.addProperty("fullChips", FULL_CHIPS);
        o.addProperty("title", FULL_TITLE);
        return o.toString();
    }

    // ---------------- 行動を拾う ----------------

    private static boolean matchesBlock(String target, BlockState s) {
        if (target.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
            return tag != null && s.is(TagKey.create(Registries.BLOCK, tag));
        }
        ResourceLocation id = ResourceLocation.tryParse(target);
        return id != null && id.equals(BuiltInRegistries.BLOCK.getKey(s.getBlock()));
    }

    private static boolean matchesEntity(String target, Entity e) {
        if (target.equals("@monster")) return e instanceof Enemy;
        ResourceLocation id = ResourceLocation.tryParse(target);
        return id != null && id.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()));
    }

    public static void onBreak(ServerPlayer p, BlockState s) {
        bump(p, k -> k.startsWith("break:") && matchesBlock(k.substring(6), s), 1);
        if (s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s)) event(p, "harvest");
    }

    public static void onKill(ServerPlayer p, Entity victim) {
        bump(p, k -> k.startsWith("kill:") && matchesEntity(k.substring(5), victim), 1);
        // ボス：オリジナルボス（強いもの）とバニラのボス
        boolean boss = victim instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || victim instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                || (BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).getNamespace().equals("jsnboss")
                && victim instanceof LivingEntity le && le.getMaxHealth() >= 150);
        if (boss) event(p, "boss");
    }

    public static void onDungeon(ServerPlayer p, int rank, int hardRank) {
        event(p, "dungeon");
        if (rank >= hardRank) event(p, "dungeon_hard");
    }

    @SubscribeEvent
    public static void onFish(ItemFishedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        event(p, "fish");
        for (ItemStack s : e.getDrops()) {
            if (s.is(Items.ENCHANTED_BOOK) || s.is(Items.NAME_TAG) || s.is(Items.SADDLE) || s.is(Items.NAUTILUS_SHELL)
                    || ((s.is(Items.BOW) || s.is(Items.FISHING_ROD)) && s.isEnchanted())) {
                event(p, "fish_treasure");
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onSmelt(PlayerEvent.ItemSmeltedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) event(p, "smelt", e.getSmelting().getCount());
    }

    @SubscribeEvent
    public static void onBreed(BabyEntitySpawnEvent e) {
        if (e.getCausedByPlayer() instanceof ServerPlayer p) event(p, "breed");
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getItem().has(net.minecraft.core.component.DataComponents.FOOD)) event(p, "eat");
    }

    @SubscribeEvent
    public static void onDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (e.getTo() == Level.NETHER) event(p, "nether");
        if (e.getTo() == Level.END) event(p, "end");
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0 || p.isSpectator()) return;
        if (p.level().dimension() == Level.OVERWORLD) {
            if (p.getY() < 0) event(p, "deep");
            if (p.getY() < -50) event(p, "deep2");
        }
        // バイオーム（今週まわった種類）
        CompoundTag c = card(p);
        String b = p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("");
        if (!b.isEmpty()) {
            ListTag list = c.getList("biomes", Tag.TAG_STRING);
            boolean has = false;
            for (Tag t : list) if (t.getAsString().equals(b)) has = true;
            if (!has) {
                list.add(StringTag.valueOf(b));
                c.put("biomes", list);
                event(p, "biome");
            }
        }
        // パーティーで遊んだ時間
        if (partySize(p) >= 2) {
            int t = c.getInt("partyTicks") + 40;
            if (t >= 1200) {
                t -= 1200;
                event(p, "party_min");
            }
            c.putInt("partyTicks", t);
        }
    }

    private static int partySize(ServerPlayer p) {
        var party = com.chigusa.jsncraft.party.PartyManager.partyOf(p);
        return party == null ? 0 : party.members.size();
    }

    /** 死んでもカードは残す */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag from = e.getOriginal().getPersistentData();
        if (from.contains(KEY)) e.getEntity().getPersistentData().put(KEY, from.getCompound(KEY).copy());
    }

    private Bingo() {}
}
