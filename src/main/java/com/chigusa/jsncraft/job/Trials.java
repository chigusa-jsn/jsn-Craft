package com.chigusa.jsncraft.job;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.data.JobProgress;
import com.chigusa.jsncraft.data.PlayerJobData;
import com.chigusa.jsncraft.quest.QuestDefinition;
import com.chigusa.jsncraft.quest.QuestManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * 上級職の「昇格の試練」と「解放の試練」。中身は依頼（data/jsn_craft/jsn_quests/trial/）。
 *  ・trial/&lt;上級職&gt;_lv20 など：上級職が Lv20・40・60・80 に着いたら受けられる。達成するまで次のレベルに上がらない（経験値はためておける）
 *  ・trial/&lt;上級職&gt;_unlock：下の職業が転職できるレベルになったら受けられる。達成しないと上級職に転職できない
 * 今すでに壁を越えている人・上級職になったことがある人はそのまま。
 */
public final class Trials {
    /** 下の職業で「上級職の解放の試練を終えた」しるし */
    public static final int UNLOCK_MARK = 0;

    public static ResourceLocation wallQuest(ResourceLocation jobId, int level) {
        return JsnCraft.id("trial/" + jobId.getPath() + "_lv" + level);
    }

    public static ResourceLocation unlockQuest(ResourceLocation upper) {
        return JsnCraft.id("trial/" + upper.getPath() + "_unlock");
    }

    /** 壁にいて、次のレベルに上がれない */
    public static boolean blocked(ResourceLocation jobId, JobProgress prog) {
        return QuestManager.INSTANCE.get(wallQuest(jobId, prog.level)) != null && !prog.trials.contains(prog.level);
    }

    /** 下の職業から上がれる上級職で、まだ解放の試練が終わっていないもの */
    public record Up(ResourceLocation upper, JobDefinition def, int reqLevel) {}

    public static Up unlockPending(PlayerJobData data, ResourceLocation baseJob, JobProgress baseProg) {
        if (baseProg.trials.contains(UNLOCK_MARK)) return null;
        for (var e : JobManager.INSTANCE.all().entrySet()) {
            if (QuestManager.INSTANCE.get(unlockQuest(e.getKey())) == null || data.level(e.getKey()) > 0) continue;
            for (JobDefinition.Requirement r : e.getValue().requires()) {
                if (r.job().equals(baseJob)) return new Up(e.getKey(), e.getValue(), r.level());
            }
        }
        return null;
    }

    /** 試練の依頼を一覧に出さない理由（出すなら null） */
    public static Component hiddenReason(ServerPlayer p, ResourceLocation questId) {
        if (!questId.getNamespace().equals(JsnCraft.MODID) || !questId.getPath().startsWith("trial/")) return null;
        String key = questId.getPath().substring("trial/".length());
        PlayerJobData data = JobService.data(p);
        if (key.endsWith("_unlock")) {
            ResourceLocation upper = JsnCraft.id(key.substring(0, key.length() - "_unlock".length()));
            JobDefinition ud = JobManager.INSTANCE.get(upper);
            if (ud == null || data.level(upper) > 0) return Component.literal("もう上級職になったことがあります");
            for (JobDefinition.Requirement r : ud.requires()) {
                JobProgress bp = data.peek(r.job());
                if (bp != null && bp.trials.contains(UNLOCK_MARK)) return Component.literal("達成済みです");
            }
            return null;
        }
        int at = key.lastIndexOf("_lv");
        if (at < 0) return null;
        int level;
        try {
            level = Integer.parseInt(key.substring(at + 3));
        } catch (NumberFormatException e) {
            return null;
        }
        JobProgress prog = data.peek(JsnCraft.id(key.substring(0, at)));   // 見るだけ（その職のデータを作らない）
        if (prog == null || prog.trials.contains(level) || prog.level != level) return Component.literal("今は受けられません");
        return null;
    }

    public static boolean isTrial(ResourceLocation questId) {
        return questId.getNamespace().equals(JsnCraft.MODID) && questId.getPath().startsWith("trial/");
    }

    /** 依頼を報告した：試練が終わったしるしを付ける */
    public static void onQuestDone(ServerPlayer p, ResourceLocation questId) {
        if (!isTrial(questId)) return;
        String key = questId.getPath().substring("trial/".length());
        PlayerJobData data = JobService.data(p);
        if (key.endsWith("_unlock")) {
            ResourceLocation upper = JsnCraft.id(key.substring(0, key.length() - "_unlock".length()));
            JobDefinition ud = JobManager.INSTANCE.get(upper);
            if (ud == null) return;
            for (JobDefinition.Requirement r : ud.requires()) data.progress(r.job()).trials.add(UNLOCK_MARK);
            p.sendSystemMessage(Component.literal("★ 上級職「").withStyle(ChatFormatting.LIGHT_PURPLE).append(ud.name().copy())
                    .append(Component.literal("」が解放された！ 転職の神官で転職できる").withStyle(ChatFormatting.LIGHT_PURPLE)));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
            return;
        }
        int at = key.lastIndexOf("_lv");
        if (at < 0) return;
        ResourceLocation job = JsnCraft.id(key.substring(0, at));
        int level = Integer.parseInt(key.substring(at + 3));
        data.progress(job).trials.add(level);
        JobDefinition def = JobManager.INSTANCE.get(job);
        p.sendSystemMessage(Component.literal("★ 昇格の試練 Lv" + level + " を乗り越えた！ ").withStyle(ChatFormatting.GOLD)
                .append(def != null ? def.name().copy() : Component.empty()).append(Component.literal(" はさらに上を目指せる").withStyle(ChatFormatting.GOLD)));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        JobService.addXp(p, job, 0);   // ためていた経験値でレベルアップ
        JobService.sync(p);
        SkillBoardService.sendSnapshot(p, false);
    }

    /** 転職のとき：解放の試練が終わっていなければ理由を返す */
    public static Component checkUnlock(ServerPlayer p, PlayerJobData data, ResourceLocation upper, JobDefinition def) {
        QuestDefinition q = QuestManager.INSTANCE.get(unlockQuest(upper));
        if (q == null || data.level(upper) > 0) return null;
        for (JobDefinition.Requirement r : def.requires()) {
            JobProgress bp = data.peek(r.job());
            if (bp == null || !bp.trials.contains(UNLOCK_MARK))
                return Component.literal("先に受付嬢で依頼「").append(q.title().copy()).append("」を達成してね");
        }
        return null;
    }

    /** レベルが上がったとき：解放の依頼が受けられるようになったらお知らせ */
    public static void onLevel(ServerPlayer p, ResourceLocation jobId, int oldLevel, int newLevel) {
        PlayerJobData data = JobService.data(p);
        Up up = unlockPending(data, jobId, data.progress(jobId));
        if (up != null && oldLevel < up.reqLevel() && newLevel >= up.reqLevel()) {
            QuestDefinition q = QuestManager.INSTANCE.get(unlockQuest(up.upper()));
            p.sendSystemMessage(Component.literal("★ 上級職「").withStyle(ChatFormatting.LIGHT_PURPLE).append(up.def().name().copy())
                    .append(Component.literal("」の解放の依頼が受けられるようになった！ 受付嬢へ（「").withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(q != null ? q.title().copy() : Component.empty()).append(Component.literal("」）").withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
    }

    /** 壁に着いたとき */
    public static void onBlocked(ServerPlayer p, ResourceLocation jobId, JobProgress prog, JobDefinition def) {
        QuestDefinition q = QuestManager.INSTANCE.get(wallQuest(jobId, prog.level));
        p.sendSystemMessage(Component.literal("⚠ ").withStyle(ChatFormatting.GOLD).append(def.name().copy())
                .append(Component.literal(" は Lv" + prog.level + " の壁！ 受付嬢で依頼「").withStyle(ChatFormatting.GOLD))
                .append(q != null ? q.title().copy() : Component.empty())
                .append(Component.literal("」を達成するまで次に上がれない（経験値はためておける）").withStyle(ChatFormatting.GOLD)));
    }

    /** ステータス画面に出す一言（なければ ""） */
    public static String summary(ServerPlayer p, ResourceLocation jobId, JobProgress prog) {
        if (blocked(jobId, prog)) {
            QuestDefinition q = QuestManager.INSTANCE.get(wallQuest(jobId, prog.level));
            return "§6⚠ Lv" + prog.level + " の壁：受付嬢で依頼「" + (q != null ? q.title().getString() : "") + "」を達成しよう";
        }
        Up up = unlockPending(JobService.data(p), jobId, prog);
        if (up != null && prog.level >= up.reqLevel()) {
            QuestDefinition q = QuestManager.INSTANCE.get(unlockQuest(up.upper()));
            return "§d上級職「" + up.def().name().getString() + "」：受付嬢で依頼「" + (q != null ? q.title().getString() : "") + "」を達成すると転職できる";
        }
        return "";
    }

    private Trials() {}
}
