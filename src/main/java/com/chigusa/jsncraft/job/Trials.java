package com.chigusa.jsncraft.job;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.data.JobProgress;
import com.chigusa.jsncraft.data.PlayerJobData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 上級職の「昇格の試練」。data/jsn_craft/jsn_trials/&lt;職業&gt;.json に書く。
 * Lv20・40・60…の壁に着いたら、試練（モンスターを倒す／作業をする）と納品が終わるまで次のレベルに上がらない。
 * 経験値はためておけて、納品したらまとめてレベルに入る。今すでに壁を越えている人はそのまま。
 *
 * <pre>
 * { "walls": [ { "level": 20,
 *     "task": { "action": "monster", "count": 100, "label": "モンスターを倒す" },   // action は "monster" か、職業の経験値の行動（"cook" など）。target も書ける
 *     "items": [ { "any": ["jsn_craft:iron_job_sword"], "count": 1, "label": "鉄の騎士剣" } ],   // "#タグ"・"@dish"・"@fish" も使える
 *     "chips": 0 } ] }
 * </pre>
 */
public final class Trials extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    public static final Trials INSTANCE = new Trials();

    public record ItemReq(List<String> any, int count, String label) {
        public boolean matches(ItemStack s) {
            if (s.isEmpty()) return false;
            for (String a : any) {
                if (a.equals("@dish") && s.getItem() instanceof com.chigusa.jsncraft.cooking.DishItem) return true;
                if (a.equals("@fish") && s.getItem() instanceof com.chigusa.jsncraft.fishing.FishItems.FishItem) return true;
                if (a.startsWith("#")) {
                    ResourceLocation t = ResourceLocation.tryParse(a.substring(1));
                    if (t != null && s.is(TagKey.create(Registries.ITEM, t))) return true;
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(a);
                    if (id != null && id.equals(BuiltInRegistries.ITEM.getKey(s.getItem()))) return true;
                }
            }
            return false;
        }
    }

    public record Wall(int level, String action, String target, int count, String label, List<ItemReq> items, long chips) {}

    private Map<ResourceLocation, List<Wall>> walls = Map.of();

    private Trials() {
        super(GSON, "jsn_trials");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        Map<ResourceLocation, List<Wall>> out = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                List<Wall> list = new ArrayList<>();
                for (JsonElement we : json.getAsJsonObject().getAsJsonArray("walls")) {
                    JsonObject w = we.getAsJsonObject();
                    String action = "", target = "*", label = "";
                    int count = 0;
                    if (w.has("task")) {
                        JsonObject t = w.getAsJsonObject("task");
                        action = t.get("action").getAsString();
                        if (t.has("target")) target = t.get("target").getAsString();
                        count = t.get("count").getAsInt();
                        label = t.has("label") ? t.get("label").getAsString() : action;
                    }
                    List<ItemReq> items = new ArrayList<>();
                    if (w.has("items")) for (JsonElement ie : w.getAsJsonArray("items")) {
                        JsonObject i = ie.getAsJsonObject();
                        List<String> any = new ArrayList<>();
                        JsonArray a = i.getAsJsonArray("any");
                        for (JsonElement x : a) any.add(x.getAsString());
                        items.add(new ItemReq(any, i.get("count").getAsInt(), i.has("label") ? i.get("label").getAsString() : any.get(0)));
                    }
                    list.add(new Wall(w.get("level").getAsInt(), action, target, count, label, items, w.has("chips") ? w.get("chips").getAsLong() : 0));
                }
                list.sort(java.util.Comparator.comparingInt(Wall::level));
                out.put(id, list);
            } catch (Exception e) {
                JsnCraft.LOGGER.error("昇格の試練 {} が読めません: {}", id, e.toString());
            }
        });
        walls = out;
        JsnCraft.LOGGER.info("[jsn-Craft] 昇格の試練 {} 職ぶん", walls.size());
    }

    /** 今の壁（まだ終わっていない試練）。なければ null */
    public static Wall pending(ResourceLocation jobId, JobProgress prog) {
        List<Wall> list = INSTANCE.walls.get(jobId);
        if (list == null) return null;
        for (Wall w : list) if (w.level() == prog.level && !prog.trials.contains(w.level())) return w;
        return null;
    }

    /** 壁にいて、次のレベルに上がれない */
    public static boolean blocked(ResourceLocation jobId, JobProgress prog) {
        return pending(jobId, prog) != null;
    }

    // ---------------- 数える ----------------

    private static void bump(ServerPlayer p, ResourceLocation jobId, JobProgress prog, Wall w) {
        if (prog.trialCount >= w.count()) return;
        prog.trialCount++;
        if (prog.trialCount == w.count()) {
            p.sendSystemMessage(Component.literal("★ 昇格の試練：「" + w.label() + "」を達成！ 職業メニューのステータスから納品しよう").withStyle(ChatFormatting.GOLD));
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
            SkillBoardService.sendSnapshot(p, false);
        } else if (prog.trialCount % 10 == 0) {
            p.displayClientMessage(Component.literal("昇格の試練：" + w.label() + " " + prog.trialCount + "/" + w.count()).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /** モンスターを倒した */
    public static void onKill(ServerPlayer p, LivingEntity victim) {
        if (!(victim instanceof Enemy)) return;
        each(p, (jobId, prog, w) -> {
            if (w.action().equals("monster")) bump(p, jobId, prog, w);
        });
    }

    /** 職業の経験値の行動をした（JobService.onAction から） */
    public static void onAction(ServerPlayer p, Predicate<JobDefinition.XpRule> matcher) {
        each(p, (jobId, prog, w) -> {
            if (!w.action().isEmpty() && !w.action().equals("monster") && matcher.test(new JobDefinition.XpRule(w.action(), w.target(), 1)))
                bump(p, jobId, prog, w);
        });
    }

    private interface Each {
        void run(ResourceLocation jobId, JobProgress prog, Wall w);
    }

    private static void each(ServerPlayer p, Each f) {
        PlayerJobData data = JobService.data(p);
        for (JobType type : JobType.values()) {
            ResourceLocation jobId = data.getJob(type);
            if (jobId == null) continue;
            JobProgress prog = data.progress(jobId);
            Wall w = pending(jobId, prog);
            if (w != null && w.count() > 0) f.run(jobId, prog, w);
        }
    }

    // ---------------- 表示と納品 ----------------

    private static int have(ServerPlayer p, ItemReq r) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (r.matches(s)) n += s.getCount();
        return n;
    }

    /** ステータス画面に出す文（壁にいなければ ""） */
    public static String summary(ServerPlayer p, ResourceLocation jobId, JobProgress prog) {
        Wall w = pending(jobId, prog);
        if (w == null) return "";
        StringBuilder sb = new StringBuilder("§6昇格の試練 Lv" + w.level() + "：§f");
        List<String> parts = new ArrayList<>();
        if (w.count() > 0) parts.add((prog.trialCount >= w.count() ? "§a" : "§e") + w.label() + " " + Math.min(prog.trialCount, w.count()) + "/" + w.count());
        for (ItemReq r : w.items()) {
            int h = have(p, r);
            parts.add((h >= r.count() ? "§a" : "§e") + r.label() + "×" + r.count() + "§7(" + h + ")");
        }
        if (w.chips() > 0) {
            long c = com.chigusa.jsncraft.casino.Chips.count(p);
            parts.add((c >= w.chips() ? "§a" : "§e") + "チップ" + String.format("%,d", w.chips()) + "§7(" + String.format("%,d", c) + ")");
        }
        sb.append(String.join(" §7/ ", parts));
        return sb.toString();
    }

    public static boolean ready(ServerPlayer p, ResourceLocation jobId, JobProgress prog) {
        Wall w = pending(jobId, prog);
        if (w == null) return false;
        if (prog.trialCount < w.count()) return false;
        for (ItemReq r : w.items()) if (have(p, r) < r.count()) return false;
        return w.chips() <= 0 || com.chigusa.jsncraft.casino.Chips.count(p) >= w.chips();
    }

    /** 納品する。終わったらためていた経験値でレベルを上げる */
    public static void deliver(ServerPlayer p, ResourceLocation jobId) {
        PlayerJobData data = JobService.data(p);
        if (jobId == null || (!jobId.equals(data.getJob(JobType.COMBAT)) && !jobId.equals(data.getJob(JobType.LIFE)))) return;
        JobProgress prog = data.progress(jobId);
        Wall w = pending(jobId, prog);
        if (w == null) return;
        if (!ready(p, jobId, prog)) {
            p.displayClientMessage(Component.literal("§cまだ試練が終わっていないか、納品する物が足りないよ"), true);
            return;
        }
        if (w.chips() > 0 && !com.chigusa.jsncraft.casino.Chips.take(p, w.chips())) return;
        for (ItemReq r : w.items()) {
            int left = r.count();
            for (ItemStack s : p.getInventory().items) {
                if (left <= 0) break;
                if (!r.matches(s)) continue;
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
        prog.trials.add(w.level());
        prog.trialCount = 0;
        JobDefinition def = JobManager.INSTANCE.get(jobId);
        p.sendSystemMessage(Component.literal("★ 昇格の試練 Lv" + w.level() + " を乗り越えた！ ").withStyle(ChatFormatting.GOLD)
                .append(def != null ? def.name().copy() : Component.empty()).append(Component.literal(" はさらに上を目指せる").withStyle(ChatFormatting.GOLD)));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        JobService.addXp(p, jobId, 0);   // ためていた経験値でレベルアップ
        JobService.sync(p);
        SkillBoardService.sendSnapshot(p, false);
    }
}
