package com.chigusa.jsncraft.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * スキルバー（5枠×最大3ページ）にセットしたスキルと、待ち時間。
 * slots は "jsn_craft:sword/sweep" のようなスキルID（空文字は空き枠）。
 * 待ち時間は保存しない（ログインし直すとリセット）。
 */
public class PlayerSkillData {
    /** 1ページの枠の数 */
    public static final int PAGE = 5;
    /** 保存しておく枠の数（3ページぶん。魔導士だけ2・3ページ目も使える） */
    public static final int SLOTS = PAGE * 3;

    public static final Codec<PlayerSkillData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(d -> d.slots)
    ).apply(i, PlayerSkillData::new));

    public final List<String> slots = new ArrayList<>();
    /** スキルID → 使えるようになるゲーム時間（tick） */
    public final transient Map<String, Long> readyAt = new HashMap<>();
    /** 踏み込みなどで「次の一撃が強くなる」状態：倍率と期限 */
    public transient double empowered = 0;
    public transient long empoweredUntil = 0;
    /** ため中のスキル（なければ null）と、出る時間 */
    public transient String casting = null;
    public transient long castEnd = 0;
    /** ため中の魔法のねらい（ため始めに固定）と、止められたときに返すコスト */
    public transient com.chigusa.jsncraft.magic.MageSpells.Aim castAim;
    public transient float castMana, castStamina;
    /** 受け流しのかまえ：期限と反撃の強さ */
    public transient long parryUntil = 0;
    public transient double parryPower = 0;
    /** 連撃：近接攻撃を当てた回数 */
    public transient int comboCount = 0;
    /** 不屈：次に使えるようになるゲーム時間 */
    public transient long endureReadyAt = 0;
    /** 年輪：続けて原木を切った回数と、最後に切った時間 */
    public transient int streak = 0;
    public transient long lastStreakTick = 0;

    public PlayerSkillData() {
        while (slots.size() < SLOTS) slots.add("");
    }

    private PlayerSkillData(List<String> saved) {
        slots.addAll(saved);
        while (slots.size() < SLOTS) slots.add("");
        while (slots.size() > SLOTS) slots.remove(slots.size() - 1);
    }
}
