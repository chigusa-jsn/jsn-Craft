package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.JobSpearItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの槍（槍兵）。剛は穂先の大きい十文字槍、迅は軽い短槍 */
public class EvoSpearItem extends JobSpearItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoSpearItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float dmg = new float[]{0, 6.5F, 7.5F, 8.5F, 9.5F, 10.25F, 11F, 13F}[t];
        float speed = new float[]{0, 1.1F, 1.1F, 1.15F, 1.15F, 1.18F, 1.2F, 1.25F}[t];
        if (n.gou()) { dmg += 1F; speed -= 0.1F; } else { dmg -= 0.5F; speed += 0.25F; }
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 0.75F;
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
        lines.add(EvoItem.head("槍兵の槍", node));
        lines.add(Component.literal("リーチ +" + REACH + "ブロック・持つとスキルのダメージ +" + Math.round(node.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
