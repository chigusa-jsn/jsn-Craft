package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.DaggerItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの短剣（暗殺者）。剛は分厚い山刀、迅は忍者の苦無 */
public class EvoDaggerItem extends DaggerItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoDaggerItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float dmg = new float[]{0, 4F, 5F, 6F, 7F, 7.75F, 8.5F, 10F}[t];
        float speed = new float[]{0, 2.2F, 2.2F, 2.3F, 2.3F, 2.35F, 2.4F, 2.5F}[t];
        if (n.gou()) { dmg += 1F; speed -= 0.15F; } else speed += 0.2F;
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 0.5F;
        if (n.kind() == EvoTree.Kind.KIWAMI) dmg += 1F;
        return new Spec(t, n.id(), n.name(), n.uses(), dmg, speed, n.skill(), n.rarity(), t >= 4);
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public Elem element(ItemStack stack) {
        return node.elem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(EvoItem.head("暗殺者の短剣", node));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(node.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("両手に持つと二刀流：左右交互に切りつけ、左の短剣の力も乗る").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
