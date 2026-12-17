package com.chigusa.jsncraft.buff;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.stat.ModAttributes;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * スキルの強化（守り・攻撃・速さ…）を、ふつうのエフェクトのように画面に出すための「見せる用」エフェクト。
 * 効果そのものはスキルの側で付く。これは残り時間を見せるだけ（アイコンと秒数）。
 */
public final class BuffEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, JsnCraft.MODID);

    public static class Display extends MobEffect {
        public Display(int color) {
            super(MobEffectCategory.BENEFICIAL, color);
        }
    }

    public static final DeferredHolder<MobEffect, Display> GUARD = EFFECTS.register("buff_guard", () -> new Display(0x7FB8FF));
    public static final DeferredHolder<MobEffect, Display> ARMOR = EFFECTS.register("buff_armor", () -> new Display(0xA0A0B0));
    public static final DeferredHolder<MobEffect, Display> ATTACK = EFFECTS.register("buff_attack", () -> new Display(0xFF6040));
    public static final DeferredHolder<MobEffect, Display> SPEED = EFFECTS.register("buff_speed", () -> new Display(0x80FFB0));
    public static final DeferredHolder<MobEffect, Display> MAGIC = EFFECTS.register("buff_magic", () -> new Display(0xC080FF));
    public static final DeferredHolder<MobEffect, Display> LUCK = EFFECTS.register("buff_luck", () -> new Display(0xFFE060));
    public static final DeferredHolder<MobEffect, Display> OTHER = EFFECTS.register("buff_other", () -> new Display(0xFFFFFF));

    public static Holder<MobEffect> forAttribute(Holder<Attribute> a) {
        if (a.is(ModAttributes.DAMAGE_REDUCTION) || a.is(Attributes.MAX_ABSORPTION)) return GUARD;
        if (a.is(Attributes.ARMOR) || a.is(Attributes.ARMOR_TOUGHNESS) || a.is(Attributes.KNOCKBACK_RESISTANCE)) return ARMOR;
        if (a.is(Attributes.ATTACK_DAMAGE) || a.is(Attributes.ATTACK_SPEED) || a.is(ModAttributes.CRIT_CHANCE) || a.is(ModAttributes.LIFESTEAL)) return ATTACK;
        if (a.is(Attributes.MOVEMENT_SPEED) || a.is(Attributes.WATER_MOVEMENT_EFFICIENCY)) return SPEED;
        if (a.is(ModAttributes.MAGIC_POWER) || a.is(ModAttributes.HEALING_POWER)) return MAGIC;
        if (a.is(Attributes.LUCK)) return LUCK;
        return OTHER;
    }

    public static void register(IEventBus bus) {
        com.chigusa.jsncraft.stat.HazardWard.init();   // 火炎耐性・爆発耐性（I〜III）
        EFFECTS.register(bus);
    }

    private BuffEffects() {}
}
