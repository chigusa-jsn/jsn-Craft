package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 魔紋を何個も重ねたときの上限。装備の魔紋の合計が上限をこえたら、こえた分を打ち消す。
 * （1つの装備の数字はそのまま。合計だけおさえる）
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class AffixCaps {
    /** 反射の上限（Legends で使う） */
    public static final double THORNS = 0.40;

    /** 魔紋の id、上限（落下・炎上はマイナスの上限） */
    private record Cap(String id, double cap) {}

    private static final Cap[] CAPS = {
            new Cap("fall", -0.75),      // 落下ダメージ −75% まで
            new Cap("durable", 0.50),    // 壊れにくい 50% まで
            new Cap("step", 1.0),        // 段差のぼり ＋1 まで
            new Cap("burn", -0.60),      // 炎上時間 −60% まで
            new Cap("luck", 4.0),        // 幸運 ＋4 まで
    };

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 3) return;
        for (Cap c : CAPS) {
            Affixes.Affix a = Affixes.AFFIXES.get(c.id());
            if (a == null) continue;
            var holder = a.holder();
            if (holder.isEmpty()) continue;
            AttributeInstance inst = p.getAttribute((Holder<Attribute>) holder.get());
            if (inst == null) continue;
            double sum = Affixes.sum(p, c.id());
            double over = c.cap() < 0 ? Math.min(0, sum - c.cap()) : Math.max(0, sum - c.cap());   // こえた分
            ResourceLocation id = JsnCraft.id("affix_cap/" + c.id());
            AttributeModifier cur = inst.getModifier(id);
            double want = -over;
            if (cur != null && Math.abs(cur.amount() - want) < 1e-6) continue;
            inst.removeModifier(id);
            if (Math.abs(want) > 1e-6) inst.addTransientModifier(new AttributeModifier(id, want, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private AffixCaps() {}
}
