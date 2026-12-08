package com.chigusa.jsncraft.stat;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * プレイヤーの防御のしくみ（バニラの防御力・エンチャント・耐性の計算を置きかえる）。
 * <pre>
 * 受けるダメージ ＝ 元 ×（1 − 防御の軽減）×（1 − 装備の割合軽減）×（1 − スキルの割合軽減）×（1 − 耐性）
 *   防御の軽減       ＝ 防御力 ÷（防御力 ＋ 100）      … 防御力の上限 30 はなし
 *   装備の割合軽減   ＝ 被ダメージ軽減%（スキル以外）＋ ダメージ軽減系エンチャント（1点＝1%）  最大 40%
 *   スキルの割合軽減 ＝ スキルで一時的に付いた被ダメージ軽減%                               最大 50%
 *   耐性             ＝ 耐性のポーション 1レベル 10%
 * ボスの攻撃は防御力の 4割を無視する（防具強度 1 につき 1% ずつ減らせる。40 で無効）。
 * ボスの奥義・青い炎など「軽減しない」一撃はそのまま。
 * </pre>
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class DefenseSystem {
    public static final double K = 100, EQUIP_CAP = 0.40, SKILL_CAP = 0.50, RESIST_PER_LEVEL = 0.10, BOSS_PIERCE = 0.40;
    private static final String TRUE_HIT_KEY = "jsn_true_hit", PIERCE_KEY = "jsn_boss_pierce";
    private static final String SKILL_PREFIX = "skill_buff/";

    /** 上限で切らない値（バニラの防御力は 30 で止まるので、自分で足し直す） */
    public static double uncapped(AttributeInstance inst) {
        if (inst == null) return 0;
        double base = inst.getBaseValue();
        for (AttributeModifier m : inst.getModifiers()) if (m.operation() == AttributeModifier.Operation.ADD_VALUE) base += m.amount();
        double v = base;
        for (AttributeModifier m : inst.getModifiers()) if (m.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) v += base * m.amount();
        for (AttributeModifier m : inst.getModifiers()) if (m.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) v *= 1 + m.amount();
        return Math.max(0, v);
    }

    public static double defense(Player p) {
        return uncapped(p.getAttribute(Attributes.ARMOR));
    }

    public static double toughness(Player p) {
        return uncapped(p.getAttribute(Attributes.ARMOR_TOUGHNESS));
    }

    public static double defenseReduction(double def) {
        return def <= 0 ? 0 : def / (def + K);
    }

    /** 被ダメージ軽減%を、スキルの分とそれ以外に分ける {装備, スキル} */
    public static double[] ratio(Player p) {
        AttributeInstance inst = p.getAttribute(ModAttributes.DAMAGE_REDUCTION);
        double equip = 0, skill = 0;
        if (inst != null) {
            equip = inst.getBaseValue();
            for (AttributeModifier m : inst.getModifiers()) {
                if (m.operation() != AttributeModifier.Operation.ADD_VALUE) continue;
                if (m.id().getPath().startsWith(SKILL_PREFIX)) skill += m.amount();
                else equip += m.amount();
            }
        }
        return new double[]{equip, skill};
    }


    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        DamageSource src = e.getSource();
        // バニラの防御力・エンチャント・耐性の計算は使わない（ここで全部やる）
        e.addReductionModifier(DamageContainer.Reduction.ARMOR, (c, red) -> 0);
        e.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (c, red) -> 0);
        e.addReductionModifier(DamageContainer.Reduction.MOB_EFFECTS, (c, red) -> 0);

        long now = p.level().getGameTime();
        var tag = p.getPersistentData();
        boolean trueHit = tag.contains(TRUE_HIT_KEY) && tag.getLong(TRUE_HIT_KEY) == now;
        boolean pierced = tag.contains(PIERCE_KEY) && tag.getLong(PIERCE_KEY) == now;
        tag.remove(TRUE_HIT_KEY);
        tag.remove(PIERCE_KEY);
        if (trueHit) return;   // ボスの奥義：軽減しない
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        double mult = 1;
        // 防御力
        if (!src.is(DamageTypeTags.BYPASSES_ARMOR)) {
            double def = defense(p);
            if (pierced) {
                double pierce = Math.max(0, BOSS_PIERCE - toughness(p) * 0.01);
                def *= 1 - pierce;
            }
            mult *= 1 - defenseReduction(def);
        }
        // 装備の割合（被ダメージ軽減% ＋ ダメージ軽減エンチャント）
        double[] r = ratio(p);
        double equip = r[0];
        if (!src.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) && p.level() instanceof ServerLevel sl) {
            equip += EnchantmentHelper.getDamageProtection(sl, p, src) * 0.01;
        }
        mult *= 1 - Math.min(EQUIP_CAP, Math.max(0, equip));
        // スキル・耐性
        if (!src.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            mult *= 1 - Math.min(SKILL_CAP, Math.max(0, r[1]));
            if (!src.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
                MobEffectInstance res = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
                if (res != null) mult *= 1 - Math.min(1, RESIST_PER_LEVEL * (res.getAmplifier() + 1));
            }
        }
        e.setAmount((float) (e.getAmount() * mult));
    }

    private DefenseSystem() {}
}
